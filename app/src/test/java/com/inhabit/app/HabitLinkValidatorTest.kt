package com.inhabit.app

import com.inhabit.app.core.alarm.AlarmDispatchTarget
import com.inhabit.app.core.alarm.HabitAlarmScheduler
import com.inhabit.app.core.alarm.HabitLinkTriggerEngine
import com.inhabit.app.core.alarm.HabitLinkValidator
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.repository.InhabitRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HabitLinkValidatorTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    private data class RecordedCall(
        val method: String,
        val habitId: Long,
        val triggerAtMillis: Long,
    )

    private class FakeDispatchTarget : AlarmDispatchTarget {
        val scheduled = mutableListOf<RecordedCall>()
        val cancelledLinked = mutableListOf<Long>()
        val cancelledRegular = mutableListOf<Long>()

        override fun canScheduleExactAlarms(): Boolean = true

        override fun scheduleAlarmClock(habitId: Long, triggerAtMillis: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            scheduled += RecordedCall("ALARM_CLOCK", habitId, triggerAtMillis)
        }

        override fun scheduleExactIdle(habitId: Long, triggerAtMillis: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            scheduled += RecordedCall("EXACT_IDLE", habitId, triggerAtMillis)
        }

        override fun scheduleFallbackIdle(habitId: Long, triggerAtMillis: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            scheduled += RecordedCall("FALLBACK_IDLE", habitId, triggerAtMillis)
        }

        override fun cancelTrigger(habitId: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            if (!isSnooze && !isTestTrigger) cancelledRegular += habitId
        }

        override fun scheduleLinkedTrigger(
            habitId: Long,
            strictness: StrictnessTier,
            triggerAtMillis: Long,
            parentTitle: String,
        ) {
            scheduled += RecordedCall("LINKED_${strictness.name}", habitId, triggerAtMillis)
        }

        override fun cancelLinkedTrigger(habitId: Long) {
            cancelledLinked += habitId
        }
    }

    private fun ms(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun validator_preventsSelfLinksAndCircularChains() {
        val a = HabitEntity(id = 1L, title = "Wake Up", linkedParentHabitId = null)
        val b = HabitEntity(id = 2L, title = "Hydration", linkedParentHabitId = 1L)
        val c = HabitEntity(id = 3L, title = "Journal", linkedParentHabitId = 2L)
        val habits = listOf(a, b, c)

        // Self-link A -> A
        assertTrue(HabitLinkValidator.wouldCreateCycle(habitId = 1L, candidateParentId = 1L, allHabits = habits))
        assertFalse(HabitLinkValidator.isValidParentLink(habitId = 1L, candidateParentId = 1L, allHabits = habits))

        // 2-node cycle: A -> B -> A
        assertTrue(HabitLinkValidator.wouldCreateCycle(habitId = 1L, candidateParentId = 2L, allHabits = habits))

        // 3-node cycle: A -> B -> C -> A
        assertTrue(HabitLinkValidator.wouldCreateCycle(habitId = 1L, candidateParentId = 3L, allHabits = habits))
        assertTrue(HabitLinkValidator.wouldCreateCycle(habitId = 2L, candidateParentId = 3L, allHabits = habits))

        // Valid chain links
        assertFalse(HabitLinkValidator.wouldCreateCycle(habitId = 3L, candidateParentId = 1L, allHabits = habits))
        assertTrue(HabitLinkValidator.isValidParentLink(habitId = 3L, candidateParentId = 1L, allHabits = habits))
        assertTrue(HabitLinkValidator.isValidParentLink(habitId = 3L, candidateParentId = null, allHabits = habits))

        // Candidates for A must exclude A, B, and C
        assertTrue(HabitLinkValidator.validParentCandidates(habitId = 1L, allHabits = habits).isEmpty())
        // Candidates for C allow A and B
        assertEquals(
            listOf(1L, 2L),
            HabitLinkValidator.validParentCandidates(habitId = 3L, allHabits = habits).map { it.id },
        )
    }

    @Test
    fun repositorySaveHabit_sanitizesCyclesAndClampsDelay() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(dao, InMemoryShieldRuleDao())

        val wakeUpId = repo.saveHabit(HabitEntity(title = "Wake Up", isActive = true))
        val waterId = repo.saveHabit(
            HabitEntity(
                title = "Hydration",
                linkedParentHabitId = wakeUpId,
                linkedDelayMinutes = 999,
                isActive = true,
            ),
        )
        assertEquals(240, dao.getHabitById(waterId)?.linkedDelayMinutes)

        // Attempt to link Wake Up -> Hydration (would form cycle)
        val wakeUp = dao.getHabitById(wakeUpId)!!
        repo.saveHabit(wakeUp.copy(linkedParentHabitId = waterId, linkedDelayMinutes = 0))
        assertNull(dao.getHabitById(wakeUpId)?.linkedParentHabitId)
        assertEquals(1, dao.getHabitById(wakeUpId)?.linkedDelayMinutes)
    }

    @Test
    fun parentComplete_schedulesChildAtCompletionPlusDelay_andUndoRestoresFallback() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(dao, InMemoryShieldRuleDao())
        val target = FakeDispatchTarget()
        val today = LocalDate.of(2026, 12, 27)
        val completionTime = ms(2026, 12, 27, 7, 20)
        val scheduler = HabitAlarmScheduler(
            dao = dao,
            dispatchTarget = target,
            clockMillis = { completionTime },
            zoneIdProvider = { zone },
        )

        val wakeUpId = repo.saveHabit(
            HabitEntity(
                title = "Wake Up",
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 7 * 60,
                strictness = StrictnessTier.ALARM.name,
                isActive = true,
            ),
        )
        val childWithFallbackId = repo.saveHabit(
            HabitEntity(
                title = "Hydration",
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 9 * 60,
                strictness = StrictnessTier.LOCKDOWN.name,
                linkedParentHabitId = wakeUpId,
                linkedDelayMinutes = 10,
                linkedFallbackToStartTime = true,
                isActive = true,
            ),
        )
        val childNoFallbackId = repo.saveHabit(
            HabitEntity(
                title = "Quick Stretch",
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 9 * 60,
                strictness = StrictnessTier.GENTLE.name,
                linkedParentHabitId = wakeUpId,
                linkedDelayMinutes = 15,
                linkedFallbackToStartTime = false,
                isActive = true,
            ),
        )
        val wakeUp = dao.getHabitById(wakeUpId)!!

        val triggeredIds = HabitLinkTriggerEngine.triggerLinkedChildrenOnParentComplete(
            parentHabit = wakeUp,
            completionEpochMs = completionTime,
            today = today,
            inhabitRepository = repo,
            habitAlarmScheduler = scheduler,
            isTestTrigger = false,
        )

        assertEquals(listOf(childWithFallbackId, childNoFallbackId), triggeredIds)
        assertTrue(target.cancelledRegular.contains(childWithFallbackId))
        assertEquals(
            ms(2026, 12, 27, 7, 30),
            dao.getHabitById(childWithFallbackId)?.nextScheduledEpochMs,
        )
        assertEquals(
            ms(2026, 12, 27, 7, 35),
            dao.getHabitById(childNoFallbackId)?.nextScheduledEpochMs,
        )
        assertTrue(
            target.scheduled.any {
                it.method == "LINKED_LOCKDOWN" &&
                    it.habitId == childWithFallbackId &&
                    it.triggerAtMillis == ms(2026, 12, 27, 7, 30)
            },
        )
        assertTrue(
            target.scheduled.any {
                it.method == "LINKED_GENTLE" &&
                    it.habitId == childNoFallbackId &&
                    it.triggerAtMillis == ms(2026, 12, 27, 7, 35)
            },
        )

        // Undo parent -> cancels linked triggers, restores 09:00 fallback for childWithFallback, clears childNoFallback
        target.scheduled.clear()
        target.cancelledLinked.clear()
        HabitLinkTriggerEngine.cancelAndRestoreOnParentUndo(
            parentHabit = wakeUp,
            today = today,
            inhabitRepository = repo,
            habitAlarmScheduler = scheduler,
        )

        assertTrue(target.cancelledLinked.contains(childWithFallbackId))
        assertTrue(target.cancelledLinked.contains(childNoFallbackId))
        assertEquals(
            ms(2026, 12, 27, 9, 0),
            dao.getHabitById(childWithFallbackId)?.nextScheduledEpochMs,
        )
        assertEquals(0L, dao.getHabitById(childNoFallbackId)?.nextScheduledEpochMs)
    }

    @Test
    fun parentRemovedOrDisabled_detachesChildrenAndReschedulesThem() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(dao, InMemoryShieldRuleDao())
        val target = FakeDispatchTarget()
        val now = ms(2026, 12, 27, 7, 0)
        val scheduler = HabitAlarmScheduler(
            dao = dao,
            dispatchTarget = target,
            clockMillis = { now },
            zoneIdProvider = { zone },
        )

        val parentId = repo.saveHabit(HabitEntity(title = "Wake Up", isActive = true))
        val childId = repo.saveHabit(
            HabitEntity(
                title = "Hydration",
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 9 * 60,
                linkedParentHabitId = parentId,
                linkedFallbackToStartTime = false,
                isActive = true,
            ),
        )

        val freed = HabitLinkTriggerEngine.onParentRemovedOrDisabled(
            parentHabitId = parentId,
            inhabitRepository = repo,
            habitAlarmScheduler = scheduler,
        )
        assertEquals(1, freed.size)
        assertNull(dao.getHabitById(childId)?.linkedParentHabitId)
        assertEquals(ms(2026, 12, 27, 9, 0), dao.getHabitById(childId)?.nextScheduledEpochMs)
        assertTrue(target.cancelledLinked.contains(childId))
    }
}
