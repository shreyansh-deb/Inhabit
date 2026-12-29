package com.inhabit.app.core.alarm

import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.entity.ShieldRuleType
import com.inhabit.app.data.repository.InhabitRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class ReminderResolutionResult(
    val wasTestTrigger: Boolean,
    val resolvedHabit: HabitEntity?,
    val shouldRefreshHydrationWidget: Boolean,
    val earnedShieldKeeper: Boolean,
)

/**
 * Single authoritative completion/snooze gate shared by notifications, overlays, and LockdownActivity.
 * Enforces an unconditional write/schedule block whenever [isTestTrigger] is true or [habitId] <= 0.
 */
object ReminderResolutionCoordinator {

    suspend fun resolveCompletion(
        habitId: Long,
        isTestTrigger: Boolean,
        inhabitRepository: InhabitRepository,
        habitAlarmScheduler: HabitAlarmScheduler,
        fallbackHabit: HabitEntity? = null,
        today: LocalDate = LocalDate.now(),
        completionEpochMs: Long = System.currentTimeMillis(),
        onShieldKeeperEarned: suspend () -> Unit = {},
        onRefreshHydrationWidget: suspend () -> Unit = {},
    ): ReminderResolutionResult {
        if (TestTriggerConstants.isTest(habitId, isTestTrigger)) {
            return ReminderResolutionResult(
                wasTestTrigger = true,
                resolvedHabit = fallbackHabit,
                shouldRefreshHydrationWidget = false,
                earnedShieldKeeper = false,
            )
        }

        val habit = fallbackHabit?.takeIf { it.id == habitId }
            ?: inhabitRepository.getHabitById(habitId)
            ?: return ReminderResolutionResult(
                wasTestTrigger = false,
                resolvedHabit = null,
                shouldRefreshHydrationWidget = false,
                earnedShieldKeeper = false,
            )

        var refreshWidget = false
        val reachedGoal: Boolean
        if (habit.resolvedFrequency() == FrequencyType.INTERVAL) {
            val (_, newCount) = inhabitRepository.incrementIntervalHabit(
                habit = habit,
                delta = 1,
                date = today,
                eventEpochMs = completionEpochMs,
            )
            reachedGoal = newCount >= habit.targetCount.coerceAtLeast(1)
            habitAlarmScheduler.cancelPendingSnooze(habit.id)
            habitAlarmScheduler.scheduleRollingIntervalFromAnchor(
                habit = habit,
                anchorEpochMs = completionEpochMs,
            )
            if (habit.resolvedIconKey() == HabitIconKey.WATER) {
                refreshWidget = true
                onRefreshHydrationWidget()
            }
        } else {
            inhabitRepository.markHabitCompletedForToday(
                habit = habit,
                date = today,
                completionEpochMs = completionEpochMs,
            )
            reachedGoal = true
            habitAlarmScheduler.cancelPendingSnooze(habit.id)
            habitAlarmScheduler.cancelLinkedTrigger(habit.id)
            habitAlarmScheduler.scheduleHabit(habit, minLeadMs = 15_000L)
        }

        inhabitRepository.removeFrozenReminder(habit.id)
        if (reachedGoal) {
            HabitLinkTriggerEngine.triggerLinkedChildrenOnParentComplete(
                parentHabit = habit,
                completionEpochMs = completionEpochMs,
                today = today,
                inhabitRepository = inhabitRepository,
                habitAlarmScheduler = habitAlarmScheduler,
                isTestTrigger = false,
            )
        }

        val linkedShield = inhabitRepository.observeActiveShields().first()
            .any { it.ruleType == ShieldRuleType.HABIT_GATED && it.linkedHabitId == habit.id }
        if (linkedShield) {
            onShieldKeeperEarned()
        }

        return ReminderResolutionResult(
            wasTestTrigger = false,
            resolvedHabit = habit,
            shouldRefreshHydrationWidget = refreshWidget,
            earnedShieldKeeper = linkedShield,
        )
    }

    suspend fun resolveSnooze(
        habitId: Long,
        isTestTrigger: Boolean,
        delayMinutes: Int,
        inhabitRepository: InhabitRepository,
        habitAlarmScheduler: HabitAlarmScheduler,
        today: LocalDate = LocalDate.now(),
        onSnoozeRecorded: suspend (habitId: Long, dateKey: String) -> Unit = { _, _ -> },
    ): Boolean {
        if (TestTriggerConstants.isTest(habitId, isTestTrigger)) {
            return false
        }

        inhabitRepository.removeFrozenReminder(habitId)
        inhabitRepository.recordHabitSnooze(habitId = habitId, date = today)
        onSnoozeRecorded(habitId, today.toString())
        habitAlarmScheduler.scheduleSnooze(
            habitId = habitId,
            delayMinutes = delayMinutes,
            isTestTrigger = false,
        )
        return true
    }
}
