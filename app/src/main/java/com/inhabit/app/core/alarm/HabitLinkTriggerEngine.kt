package com.inhabit.app.core.alarm

import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.repository.InhabitRepository
import java.time.LocalDate

/**
 * Schedules and rolls back chained child habit reminders whenever a parent habit
 * is completed, undone, disabled, or deleted.
 */
object HabitLinkTriggerEngine {

    suspend fun triggerLinkedChildrenOnParentComplete(
        parentHabit: HabitEntity,
        completionEpochMs: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
        inhabitRepository: InhabitRepository,
        habitAlarmScheduler: HabitAlarmScheduler,
        isTestTrigger: Boolean = false,
    ): List<Long> {
        if (TestTriggerConstants.isTest(parentHabit.id, isTestTrigger)) return emptyList()

        val children = inhabitRepository.getChildrenLinkedTo(parentHabit.id)
        if (children.isEmpty()) return emptyList()

        val triggeredIds = mutableListOf<Long>()
        for (child in children) {
            if (child.id <= 0L || !child.isActive) continue
            if (!child.isScheduledForDate(today)) continue

            val childLog = inhabitRepository.getTodayLog(child.id, today)
            if (HabitAlarmScheduler.isHabitCompletedForDay(child, childLog)) continue

            val delayMs = HabitLinkValidator.normalizeDelayMinutes(child.linkedDelayMinutes) * 60_000L
            val triggerAt = completionEpochMs + delayMs
            habitAlarmScheduler.scheduleLinkedChildTrigger(
                child = child,
                triggerAtMillis = triggerAt,
                parentTitle = parentHabit.title,
            )
            triggeredIds += child.id
        }
        return triggeredIds
    }

    suspend fun cancelAndRestoreOnParentUndo(
        parentHabit: HabitEntity,
        today: LocalDate = LocalDate.now(),
        inhabitRepository: InhabitRepository,
        habitAlarmScheduler: HabitAlarmScheduler,
    ) {
        if (parentHabit.id <= 0L) return
        val children = inhabitRepository.getChildrenLinkedTo(parentHabit.id)
        for (child in children) {
            if (child.id <= 0L) continue
            habitAlarmScheduler.cancelLinkedTrigger(child.id)
            if (!child.isActive) {
                inhabitRepository.updateNextScheduledEpochMs(child.id, 0L)
                continue
            }
            val childLog = inhabitRepository.getTodayLog(child.id, today)
            if (HabitAlarmScheduler.isHabitCompletedForDay(child, childLog)) continue

            if (child.linkedFallbackToStartTime) {
                habitAlarmScheduler.scheduleHabit(child)
            } else {
                habitAlarmScheduler.cancelHabit(child.id)
                inhabitRepository.updateNextScheduledEpochMs(child.id, 0L)
            }
        }
    }

    suspend fun onParentRemovedOrDisabled(
        parentHabitId: Long,
        inhabitRepository: InhabitRepository,
        habitAlarmScheduler: HabitAlarmScheduler,
    ): List<HabitEntity> {
        if (parentHabitId <= 0L) return emptyList()
        val freedChildren = inhabitRepository.detachAndGetChildren(parentHabitId)
        for (child in freedChildren) {
            habitAlarmScheduler.cancelLinkedTrigger(child.id)
            if (child.isActive) {
                habitAlarmScheduler.scheduleHabit(child)
            }
        }
        return freedChildren
    }

    suspend fun scheduleLinkedChainTest(
        habitAlarmScheduler: HabitAlarmScheduler,
        delaySeconds: Int = 5,
    ) {
        val syntheticChild = HabitEntity(
            id = TestTriggerConstants.TEST_HABIT_ID,
            title = "Test Linked Child",
            subtitle = "After Test Parent — sandbox test, no real data changed",
            iconKey = HabitIconKey.WATER.name,
            colorTone = HabitColorTone.TEAL.name,
            frequencyType = FrequencyType.DAILY.name,
            strictness = StrictnessTier.GENTLE.name,
            isActive = true,
        )
        habitAlarmScheduler.scheduleTestTrigger(
            habitId = TestTriggerConstants.TEST_HABIT_ID,
            delaySeconds = delaySeconds.coerceAtLeast(1),
            overrideStrictness = StrictnessTier.GENTLE,
            fallbackHabit = syntheticChild,
        )
    }
}
