package com.inhabit.app.core.alarm

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.inhabit.app.InhabitApplication
import com.inhabit.app.core.permissions.InhabitPermissions
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.local.entity.FrozenReminderEntity
import com.inhabit.app.feature.lockdown.LockdownActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Receives scheduled habit, snooze, and test triggers:
 * - Reschedules the next regular future occurrence unconditionally for real habits.
 * - Freezes reminders into Room `frozen_reminders` (deduplicated by `habitId`) + starts
 *   [ReminderFreezeWatcherService] whenever `respectRingerMode == true` and device is Silent/Vibrate.
 * - Otherwise dispatches Gentle notifications, persistent Alarms, or hardened Lockdown takeovers.
 */
class AlarmTriggerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val rawHabitId = intent.getLongExtra(HabitAlarmScheduler.EXTRA_HABIT_ID, -1L)
        val isTestTrigger = TestTriggerConstants.isTest(
            habitId = rawHabitId,
            isTestTrigger = intent.getBooleanExtra(TestTriggerConstants.EXTRA_IS_TEST_TRIGGER, false),
        )
        val habitId = if (isTestTrigger && rawHabitId <= 0L) {
            TestTriggerConstants.TEST_HABIT_ID
        } else {
            rawHabitId
        }
        if (!isTestTrigger && habitId <= 0L) return

        val isSnooze = !isTestTrigger && intent.getBooleanExtra(HabitAlarmScheduler.EXTRA_IS_SNOOZE, false)
        val isLinkedTrigger = !isTestTrigger && intent.getBooleanExtra(HabitAlarmScheduler.EXTRA_IS_LINKED_TRIGGER, false)
        val overrideStrictnessName = intent.getStringExtra(HabitAlarmScheduler.EXTRA_OVERRIDE_STRICTNESS)
            ?: intent.getStringExtra(HabitAlarmScheduler.EXTRA_STRICTNESS)
        val overrideStrictness = overrideStrictnessName?.let { raw ->
            runCatching { StrictnessTier.valueOf(raw) }.getOrNull()
        }
        val extraTitle = intent.getStringExtra(HabitAlarmScheduler.EXTRA_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: if (isTestTrigger) TestTriggerConstants.TEST_TITLE else "Inhabit Reminder"
        val extraSubtitle = intent.getStringExtra(HabitAlarmScheduler.EXTRA_SUBTITLE)
            ?: if (isTestTrigger) TestTriggerConstants.TEST_SUBTITLE else ""
        val extraTone = intent.getStringExtra(HabitAlarmScheduler.EXTRA_COLOR_TONE)
            ?.takeIf { it.isNotBlank() } ?: HabitColorTone.PLUM.name
        val extraFreq = intent.getStringExtra(HabitAlarmScheduler.EXTRA_FREQUENCY_TYPE)
            ?.takeIf { it.isNotBlank() } ?: FrequencyType.DAILY.name

        val app = context.applicationContext as? InhabitApplication ?: return
        val container = app.container
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Strictly bypass Room lookups & alarm rescheduling during test triggers
                val loadedHabit = if (!isTestTrigger && habitId > 0L) {
                    container.inhabitRepository.getHabitById(habitId)
                } else {
                    null
                }
                if (!isTestTrigger && loadedHabit == null) return@launch

                val effectiveStrictness = overrideStrictness
                    ?: loadedHabit?.resolvedStrictness()
                    ?: StrictnessTier.GENTLE

                val habit = (loadedHabit ?: HabitEntity(
                    id = habitId,
                    title = extraTitle,
                    subtitle = extraSubtitle.ifBlank { TestTriggerConstants.TEST_SUBTITLE },
                    colorTone = extraTone,
                    frequencyType = extraFreq,
                    strictness = effectiveStrictness.name,
                )).let { base ->
                    if (overrideStrictness != null) {
                        base.copy(strictness = effectiveStrictness.name)
                    } else {
                        base
                    }
                }

                if (!isTestTrigger && loadedHabit != null) {
                    if (!loadedHabit.isActive) {
                        container.habitAlarmScheduler.cancelHabit(loadedHabit.id)
                        return@launch
                    }

                    val nowMillis = System.currentTimeMillis()
                    val isInterval = loadedHabit.resolvedFrequency() == FrequencyType.INTERVAL

                    // Plant a rolling fallback slot for interval habits so unanswered Gentle alerts never stop the day.
                    if (isInterval && (effectiveStrictness == StrictnessTier.GENTLE || (!isSnooze && !isLinkedTrigger))) {
                        container.habitAlarmScheduler.scheduleRollingIntervalFromAnchor(
                            habit = loadedHabit,
                            anchorEpochMs = nowMillis,
                        )
                    } else if (!isInterval && !isSnooze && !isLinkedTrigger) {
                        container.habitAlarmScheduler.scheduleHabit(loadedHabit, minLeadMs = 15_000L)
                    } else if (!isInterval && isLinkedTrigger && loadedHabit.linkedFallbackToStartTime) {
                        container.habitAlarmScheduler.scheduleHabit(loadedHabit, minLeadMs = 15_000L)
                    }

                    val today = LocalDate.now()
                    val todayLog = container.inhabitRepository.getTodayLog(loadedHabit.id, today)
                    val alreadyDoneToday = HabitAlarmScheduler.isHabitCompletedForDay(loadedHabit, todayLog)
                    if (alreadyDoneToday) return@launch
                    if (!isSnooze && !isLinkedTrigger && !loadedHabit.isScheduledForDate(today)) return@launch
                }

                // Quiet Windows and Manual Pause take precedence over all reminders and snoozes
                val prefs = runCatching { container.userPreferencesRepository.userPreferencesFlow.first() }.getOrNull()
                val quietState = QuietWindowEvaluator.evaluateCurrent(
                    context = context,
                    prefs = prefs,
                    quietWindowDao = container.database.quietWindowDao(),
                )
                val disposition = QuietWindowEvaluator.resolveTriggerDisposition(
                    quietState = quietState,
                    isTestTrigger = isTestTrigger,
                    forceBypassFreeze = prefs?.forceBypassFreeze == true,
                )
                when (disposition) {
                    QuietTriggerDisposition.DROP -> return@launch

                    QuietTriggerDisposition.HOLD_FOR_WINDOW_END -> {
                        val keyId = if (!isTestTrigger && habit.id > 0L) {
                            habit.id
                        } else {
                            TestTriggerConstants.frozenKeyForStrictness(effectiveStrictness)
                        }
                        container.inhabitRepository.enqueueFrozenReminder(
                            FrozenReminderEntity(
                                habitId = keyId,
                                title = habit.title,
                                subtitle = habit.subtitle.ifBlank { habit.scheduleSummary() },
                                colorTone = habit.colorTone,
                                strictness = effectiveStrictness.name,
                                frequencyType = habit.frequencyType,
                                queuedAtEpochMs = System.currentTimeMillis(),
                                dateKey = LocalDate.now().toString(),
                                isTestTrigger = isTestTrigger,
                            ),
                        )
                        if (quietState.endsAtEpochMs > 0L) {
                            QuietWindowEndReceiver.scheduleEndBoundary(context, quietState.endsAtEpochMs)
                        }
                        return@launch
                    }

                    QuietTriggerDisposition.FIRE_NORMALLY -> Unit
                }

                // Queue trigger into frozen_reminders while device is in Silent or Vibrate
                val respectRinger = prefs?.respectRingerMode ?: true
                val bypassFreeze = isTestTrigger && (prefs?.forceBypassFreeze == true)
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
                val isMuted = ringerMode == AudioManager.RINGER_MODE_SILENT ||
                    ringerMode == AudioManager.RINGER_MODE_VIBRATE

                if (respectRinger && isMuted && !bypassFreeze) {
                    val keyId = if (!isTestTrigger && habit.id > 0L) {
                        habit.id
                    } else {
                        TestTriggerConstants.frozenKeyForStrictness(effectiveStrictness)
                    }
                    container.inhabitRepository.enqueueFrozenReminder(
                        FrozenReminderEntity(
                            habitId = keyId,
                            title = habit.title,
                            subtitle = habit.subtitle.ifBlank { habit.scheduleSummary() },
                            colorTone = habit.colorTone,
                            strictness = effectiveStrictness.name,
                            frequencyType = habit.frequencyType,
                            queuedAtEpochMs = System.currentTimeMillis(),
                            dateKey = LocalDate.now().toString(),
                            isTestTrigger = isTestTrigger,
                        ),
                    )
                    runCatching {
                        ContextCompat.startForegroundService(
                            context,
                            ReminderFreezeWatcherService.startWatchIntent(context),
                        )
                    }
                    return@launch
                }

                when (effectiveStrictness) {
                    StrictnessTier.GENTLE -> {
                        AlarmNotificationHelper.showGentleNotification(
                            context = context,
                            habit = habit,
                            isTestTrigger = isTestTrigger,
                        )
                    }

                    StrictnessTier.ALARM -> {
                        val alarmStarted = runCatching {
                            ContextCompat.startForegroundService(
                                context,
                                InhabitAlarmService.startIntent(
                                    context = context,
                                    habit = habit,
                                    isLockdown = false,
                                    isTestTrigger = isTestTrigger,
                                ),
                            )
                        }.isSuccess
                        if (!alarmStarted) {
                            AlarmNotificationHelper.showUrgentNotificationFallback(
                                context = context,
                                habit = habit,
                                isLockdown = false,
                                isTestTrigger = isTestTrigger,
                            )
                        }
                    }

                    StrictnessTier.LOCKDOWN -> {
                        val lockdownServiceStarted = runCatching {
                            ContextCompat.startForegroundService(
                                context,
                                InhabitAlarmService.startIntent(
                                    context = context,
                                    habit = habit,
                                    isLockdown = true,
                                    isTestTrigger = isTestTrigger,
                                ),
                            )
                        }.isSuccess
                        if (!lockdownServiceStarted) {
                            AlarmNotificationHelper.showUrgentNotificationFallback(
                                context = context,
                                habit = habit,
                                isLockdown = true,
                                isTestTrigger = isTestTrigger,
                            )
                        }

                        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        val unlockedAndAwake = (powerManager?.isInteractive == true) &&
                            (keyguardManager?.isKeyguardLocked == false)

                        // If service failed or overlay is missing while unlocked, bring up LockdownActivity fallback
                        if (unlockedAndAwake && (!lockdownServiceStarted || !InhabitPermissions.hasOverlayPermission(context))) {
                            runCatching {
                                context.startActivity(
                                    LockdownActivity.createIntent(
                                        context = context,
                                        habitId = habit.id,
                                        isTestTrigger = isTestTrigger,
                                        title = habit.title,
                                        subtitle = habit.subtitle,
                                        colorTone = habit.colorTone,
                                        strictness = effectiveStrictness.name,
                                        frequencyType = habit.frequencyType,
                                    ),
                                )
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
