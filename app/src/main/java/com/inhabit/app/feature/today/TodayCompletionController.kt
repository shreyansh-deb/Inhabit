package com.inhabit.app.feature.today

import com.inhabit.app.core.alarm.HabitAlarmScheduler
import com.inhabit.app.core.alarm.HabitLinkTriggerEngine
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.repository.InhabitRepository
import java.time.LocalDate

/**
 * Deterministic completion/unmark state transition shared between Today UI gestures and unit tests.
 */
object TodayCompletionController {

    suspend fun setHabitCompleted(
        habit: HabitEntity,
        completed: Boolean,
        date: LocalDate,
        inhabitRepository: InhabitRepository,
        habitAlarmScheduler: HabitAlarmScheduler,
        completionEpochMs: Long = System.currentTimeMillis(),
        cancelNotification: (Long) -> Unit = {},
        stopAlarmService: () -> Unit = {},
        stopWatcherIfEmpty: suspend () -> Unit = {},
    ): Boolean {
        if (habit.id <= 0L) return false
        cancelNotification(habit.id)
        stopAlarmService()

        if (completed) {
            inhabitRepository.markHabitCompletedForToday(
                habit = habit,
                date = date,
                completionEpochMs = completionEpochMs,
            )
            inhabitRepository.removeFrozenReminder(habit.id)
            stopWatcherIfEmpty()
            habitAlarmScheduler.cancelPendingSnooze(habit.id)
            habitAlarmScheduler.cancelLinkedTrigger(habit.id)
            habitAlarmScheduler.scheduleHabit(habit)
            HabitLinkTriggerEngine.triggerLinkedChildrenOnParentComplete(
                parentHabit = habit,
                completionEpochMs = completionEpochMs,
                today = date,
                inhabitRepository = inhabitRepository,
                habitAlarmScheduler = habitAlarmScheduler,
                isTestTrigger = false,
            )
        } else {
            inhabitRepository.setHabitLogState(
                habitId = habit.id,
                completedCount = 0,
                isCompleted = false,
                date = date,
                resetTelemetryOnUncomplete = true,
            )
            habitAlarmScheduler.scheduleHabit(habit)
            HabitLinkTriggerEngine.cancelAndRestoreOnParentUndo(
                parentHabit = habit,
                today = date,
                inhabitRepository = inhabitRepository,
                habitAlarmScheduler = habitAlarmScheduler,
            )
        }
        return completed
    }

    fun completionSnackbarMessage(habitTitle: String, easterEggBanner: String? = null): String {
        return easterEggBanner ?: "Completed $habitTitle"
    }
}
