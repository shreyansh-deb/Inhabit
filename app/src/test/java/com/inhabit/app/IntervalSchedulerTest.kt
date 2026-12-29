package com.inhabit.app

import com.inhabit.app.core.alarm.AlarmDispatchTarget
import com.inhabit.app.core.alarm.HabitAlarmScheduler
import com.inhabit.app.core.alarm.HabitLinkTriggerEngine
import com.inhabit.app.core.alarm.ReminderResolutionCoordinator
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.repository.InhabitRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class IntervalSchedulerTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    private data class RecordedCall(
        val method: String,
        val habitId: Long,
        val triggerAtMillis: Long,
        val isTestTrigger: Boolean,
        val isSnooze: Boolean,
    )

    private data class CancelledCall(
        val method: String,
        val habitId: Long,
        val isTestTrigger: Boolean,
        val isSnooze: Boolean,
    )

    private class FakeDispatchTarget : AlarmDispatchTarget {
        val scheduled = mutableListOf<RecordedCall>()
        val cancelled = mutableListOf<CancelledCall>()

        override fun canScheduleExactAlarms(): Boolean = true

        override fun scheduleAlarmClock(habitId: Long, triggerAtMillis: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            scheduled += RecordedCall("ALARM_CLOCK", habitId, triggerAtMillis, isTestTrigger, isSnooze)
        }

        override fun scheduleExactIdle(habitId: Long, triggerAtMillis: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            scheduled += RecordedCall("EXACT_IDLE", habitId, triggerAtMillis, isTestTrigger, isSnooze)
        }

        override fun scheduleFallbackIdle(habitId: Long, triggerAtMillis: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            scheduled += RecordedCall("FALLBACK_IDLE", habitId, triggerAtMillis, isTestTrigger, isSnooze)
        }

        override fun cancelTrigger(habitId: Long, isTestTrigger: Boolean, isSnooze: Boolean) {
            cancelled += CancelledCall("TRIGGER", habitId, isTestTrigger, isSnooze)
        }

        override fun scheduleLinkedTrigger(
            habitId: Long,
            strictness: StrictnessTier,
            triggerAtMillis: Long,
            parentTitle: String,
        ) {
            scheduled += RecordedCall("LINKED_${strictness.name}", habitId, triggerAtMillis, isTestTrigger = false, isSnooze = false)
        }

        override fun cancelLinkedTrigger(habitId: Long) {
            cancelled += CancelledCall("LINKED", habitId, isTestTrigger = false, isSnooze = false)
        }
    }

    private fun ms(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun snoozeOnIntervalHabit_cancelsStaleRegularSlotAndCompletionAnchorsRolling1215() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(dao, InMemoryShieldRuleDao(), InMemoryFrozenReminderDao())
        val target = FakeDispatchTarget()
        var now = ms(2026, 12, 27, 10, 30)
        val scheduler = HabitAlarmScheduler(
            dao = dao,
            dispatchTarget = target,
            clockMillis = { now },
            zoneIdProvider = { zone },
        )

        val hydrationId = repo.saveHabit(
            HabitEntity(
                title = "Hydration",
                iconKey = HabitIconKey.WATER.name,
                frequencyType = FrequencyType.INTERVAL.name,
                startTimeMinutes = 8 * 60,
                endTimeMinutes = 23 * 60,
                intervalMinutes = 90,
                targetCount = 8,
                strictness = StrictnessTier.GENTLE.name,
                isActive = true,
            ),
        )
        val hydration = dao.getHabitById(hydrationId)!!

        // Schedule regular slot, then snooze 15m from 10:30 -> 10:45
        scheduler.scheduleHabit(hydration)
        target.cancelled.clear()
        target.scheduled.clear()

        scheduler.scheduleSnooze(hydrationId, delayMinutes = 15)

        // Regular interval alarm + linked trigger MUST be cancelled before scheduling snooze
        assertTrue(target.cancelled.any { it.method == "TRIGGER" && it.habitId == hydrationId && !it.isSnooze })
        val snoozeCall = target.scheduled.single()
        assertTrue(snoozeCall.isSnooze)
        assertEquals(ms(2026, 12, 27, 10, 45), snoozeCall.triggerAtMillis)
        assertEquals(ms(2026, 12, 27, 10, 45), dao.getHabitById(hydrationId)?.nextScheduledEpochMs)

        // User completes the glass at 10:45 -> next alarm MUST be 12:15 (NOT fixed-grid 12:00 / 12:30)
        now = ms(2026, 12, 27, 10, 45)
        target.cancelled.clear()
        target.scheduled.clear()

        ReminderResolutionCoordinator.resolveCompletion(
            habitId = hydrationId,
            isTestTrigger = false,
            inhabitRepository = repo,
            habitAlarmScheduler = scheduler,
            today = LocalDate.of(2026, 12, 27),
            completionEpochMs = now,
        )

        val expected1215 = ms(2026, 12, 27, 12, 15)
        assertTrue(target.cancelled.any { it.method == "TRIGGER" && it.habitId == hydrationId && it.isSnooze })
        assertTrue(target.scheduled.any { !it.isSnooze && it.triggerAtMillis == expected1215 })
        assertEquals(expected1215, dao.getHabitById(hydrationId)?.nextScheduledEpochMs)

        // Cold-start reconciliation at 11:00 MUST preserve the shifted 12:15 slot
        now = ms(2026, 12, 27, 11, 0)
        target.scheduled.clear()
        scheduler.rescheduleAllActiveHabits()
        assertEquals(expected1215, target.scheduled.single().triggerAtMillis)
        assertEquals(expected1215, dao.getHabitById(hydrationId)?.nextScheduledEpochMs)
    }

    @Test
    fun intervalPastEndTime_rollsOverToTomorrowOpeningSlot_unlessLinkedWithoutFallback() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(dao, InMemoryShieldRuleDao())
        val target = FakeDispatchTarget()
        val lateNow = ms(2026, 12, 27, 22, 10)
        val scheduler = HabitAlarmScheduler(
            dao = dao,
            dispatchTarget = target,
            clockMillis = { lateNow },
            zoneIdProvider = { zone },
        )

        val hydrationId = repo.saveHabit(
            HabitEntity(
                title = "Hydration",
                iconKey = HabitIconKey.WATER.name,
                frequencyType = FrequencyType.INTERVAL.name,
                startTimeMinutes = 8 * 60,
                endTimeMinutes = 23 * 60,
                intervalMinutes = 90,
                targetCount = 8,
                strictness = StrictnessTier.GENTLE.name,
                isActive = true,
            ),
        )
        val hydration = dao.getHabitById(hydrationId)!!

        // 22:10 + 90m = 23:40 > 23:00 end time -> must wrap to tomorrow 08:00
        val next = scheduler.scheduleRollingIntervalFromAnchor(hydration, anchorEpochMs = lateNow)
        assertEquals(ms(2026, 12, 28, 8, 0), next)
        assertEquals(ms(2026, 12, 28, 8, 0), dao.getHabitById(hydrationId)?.nextScheduledEpochMs)

        // Linked interval habit with fallback OFF returns null instead of scheduling tomorrow start
        val parentId = repo.saveHabit(HabitEntity(title = "Wake Up", isActive = true))
        val linkedId = repo.saveHabit(
            HabitEntity(
                title = "Morning Water",
                frequencyType = FrequencyType.INTERVAL.name,
                startTimeMinutes = 8 * 60,
                endTimeMinutes = 23 * 60,
                intervalMinutes = 90,
                targetCount = 6,
                linkedParentHabitId = parentId,
                linkedDelayMinutes = 10,
                linkedFallbackToStartTime = false,
                isActive = true,
            ),
        )
        val linked = dao.getHabitById(linkedId)!!
        val nextLinked = scheduler.scheduleRollingIntervalFromAnchor(linked, anchorEpochMs = lateNow)
        assertNull(nextLinked)
        assertEquals(0L, dao.getHabitById(linkedId)?.nextScheduledEpochMs)
    }

    @Test
    fun formatNextTriggerLabel_formatsTodayAndTomorrowCleanly() {
        val now = ms(2026, 12, 27, 10, 45)
        val sameDay = ms(2026, 12, 27, 12, 15)
        val tomorrow = ms(2026, 12, 28, 8, 0)

        assertEquals(
            "Next: 12:15",
            HabitAlarmScheduler.formatNextTriggerLabel(sameDay, nowEpochMs = now, zoneId = zone),
        )
        assertEquals(
            "Next: Tomorrow 08:00",
            HabitAlarmScheduler.formatNextTriggerLabel(tomorrow, nowEpochMs = now, zoneId = zone),
        )
        assertNull(HabitAlarmScheduler.formatNextTriggerLabel(0L, nowEpochMs = now, zoneId = zone))
    }

    @Test
    fun linkedTestChain_dispatchesSyntheticTestWithoutTouchingRealHabits() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(dao, InMemoryShieldRuleDao())
        val target = FakeDispatchTarget()
        val now = ms(2026, 12, 27, 9, 0)
        val scheduler = HabitAlarmScheduler(
            dao = dao,
            dispatchTarget = target,
            clockMillis = { now },
            zoneIdProvider = { zone },
        )

        val realId = repo.saveHabit(HabitEntity(title = "Wake Up", isActive = true))
        val triggered = HabitLinkTriggerEngine.triggerLinkedChildrenOnParentComplete(
            parentHabit = HabitEntity(id = -999L, title = "Fake Parent"),
            completionEpochMs = now,
            today = LocalDate.of(2026, 12, 27),
            inhabitRepository = repo,
            habitAlarmScheduler = scheduler,
            isTestTrigger = true,
        )
        assertTrue(triggered.isEmpty())
        assertTrue(target.scheduled.isEmpty())

        HabitLinkTriggerEngine.scheduleLinkedChainTest(scheduler, delaySeconds = 5)
        val call = target.scheduled.singleOrNull()
        assertNotNull(call)
        assertTrue(call!!.isTestTrigger)
        assertEquals(-999L, call.habitId)
        assertEquals(now + 5_000L, call.triggerAtMillis)
        assertEquals(0L, dao.getHabitById(realId)?.nextScheduledEpochMs)
    }
}
