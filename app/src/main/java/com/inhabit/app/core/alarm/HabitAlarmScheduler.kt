package com.inhabit.app.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.inhabit.app.InhabitApplication
import com.inhabit.app.MainActivity
import com.inhabit.app.core.permissions.InhabitPermissions
import com.inhabit.app.data.local.InhabitDao
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.StrictnessTier
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Abstraction over system alarm scheduling so unit tests can exercise [HabitAlarmScheduler]
 * deterministically without mocking Android framework statics.
 */
interface AlarmDispatchTarget {
    fun canScheduleExactAlarms(): Boolean
    fun scheduleAlarmClock(
        habitId: Long,
        triggerAtMillis: Long,
        isTestTrigger: Boolean,
        isSnooze: Boolean,
    )
    fun scheduleExactIdle(
        habitId: Long,
        triggerAtMillis: Long,
        isTestTrigger: Boolean,
        isSnooze: Boolean,
    )
    fun scheduleFallbackIdle(
        habitId: Long,
        triggerAtMillis: Long,
        isTestTrigger: Boolean,
        isSnooze: Boolean,
    )
    fun cancelTrigger(
        habitId: Long,
        isTestTrigger: Boolean,
        isSnooze: Boolean,
    )

    fun scheduleLinkedTrigger(
        habitId: Long,
        strictness: StrictnessTier,
        triggerAtMillis: Long,
        parentTitle: String = "",
    ) {
        if (canScheduleExactAlarms()) {
            when (strictness) {
                StrictnessTier.ALARM, StrictnessTier.LOCKDOWN ->
                    scheduleAlarmClock(habitId, triggerAtMillis, isTestTrigger = false, isSnooze = false)
                StrictnessTier.GENTLE ->
                    scheduleExactIdle(habitId, triggerAtMillis, isTestTrigger = false, isSnooze = false)
            }
        } else {
            scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger = false, isSnooze = false)
        }
    }

    fun cancelLinkedTrigger(habitId: Long) = Unit

    fun scheduleTestTriggerWithStrictness(
        habitId: Long,
        strictness: StrictnessTier,
        triggerAtMillis: Long,
        canExact: Boolean,
        title: String = "Inhabit Reminder",
        subtitle: String = "",
        colorTone: String = HabitColorTone.PLUM.name,
        frequencyType: String = FrequencyType.DAILY.name,
    ) {
        if (canExact) {
            when (strictness) {
                StrictnessTier.ALARM, StrictnessTier.LOCKDOWN ->
                    scheduleAlarmClock(habitId, triggerAtMillis, isTestTrigger = true, isSnooze = false)
                StrictnessTier.GENTLE ->
                    scheduleExactIdle(habitId, triggerAtMillis, isTestTrigger = true, isSnooze = false)
            }
        } else {
            scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger = true, isSnooze = false)
        }
    }
}

/**
 * Exact/resilient alarm scheduling engine for INTERVAL, DAILY, and WEEKLY habits.
 * Dispatches [AlarmManager.setAlarmClock] for ALARM/LOCKDOWN tiers,
 * [AlarmManager.setExactAndAllowWhileIdle] for GENTLE reminders, and degrades gracefully
 * to [AlarmManager.setAndAllowWhileIdle] when exact alarm permission is not yet granted.
 */
class HabitAlarmScheduler internal constructor(
    private val dao: InhabitDao,
    private val dispatchTarget: AlarmDispatchTarget,
    private val clockMillis: () -> Long = System::currentTimeMillis,
    private val zoneIdProvider: () -> ZoneId = ZoneId::systemDefault,
) {

    constructor(context: Context, dao: InhabitDao) : this(
        dao = dao,
        dispatchTarget = AndroidAlarmDispatchTarget(context.applicationContext),
    )

    private val scheduleMutex = Mutex()

    suspend fun scheduleHabit(
        habit: HabitEntity,
        minLeadMs: Long = 0L,
        anchorEpochMs: Long? = null,
    ) {
        if (habit.id <= 0L) return
        if (!habit.isActive) {
            cancelHabit(habit.id)
            dao.updateNextScheduledEpochMs(habit.id, 0L)
            return
        }
        if (habit.resolvedFrequency() == FrequencyType.INTERVAL && anchorEpochMs != null) {
            scheduleRollingIntervalFromAnchor(habit = habit, anchorEpochMs = anchorEpochMs)
            return
        }
        val zoneId = zoneIdProvider()
        val nowMillis = clockMillis()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val todayLog = dao.getLogForHabitDate(habit.id, today.toString())
        val isCompletedToday = isHabitCompletedForDay(habit, todayLog)
        if (isCompletedToday) {
            dispatchTarget.cancelTrigger(habitId = habit.id, isTestTrigger = false, isSnooze = true)
            dispatchTarget.cancelLinkedTrigger(habit.id)
        }
        val triggerAt = computeNextTriggerMillis(
            habit = habit,
            todayLog = todayLog,
            nowMillis = nowMillis,
            minLeadMs = minLeadMs,
            zoneId = zoneId,
        ) ?: run {
            cancelRegularTrigger(habit.id)
            dao.updateNextScheduledEpochMs(habit.id, 0L)
            return
        }
        scheduleExactOrFallback(
            habitId = habit.id,
            strictness = habit.resolvedStrictness(),
            triggerAtMillis = triggerAt,
            isTestTrigger = false,
            isSnooze = false,
        )
        dao.updateNextScheduledEpochMs(habit.id, triggerAt)
    }

    suspend fun scheduleRollingIntervalFromAnchor(
        habit: HabitEntity,
        anchorEpochMs: Long = clockMillis(),
    ): Long? {
        if (habit.id <= 0L) return null
        if (!habit.isActive) {
            cancelHabit(habit.id)
            dao.updateNextScheduledEpochMs(habit.id, 0L)
            return null
        }
        // Always clear stale regular/snooze/linked alarms so a snoozed completion never double-fires
        cancelRegularTrigger(habit.id)
        dispatchTarget.cancelTrigger(habitId = habit.id, isTestTrigger = false, isSnooze = true)
        dispatchTarget.cancelLinkedTrigger(habit.id)

        val zoneId = zoneIdProvider()
        val today = Instant.ofEpochMilli(anchorEpochMs).atZone(zoneId).toLocalDate()
        val todayLog = dao.getLogForHabitDate(habit.id, today.toString())
        val triggerAt = computeRollingIntervalTriggerMillis(
            habit = habit,
            todayLog = todayLog,
            anchorEpochMs = anchorEpochMs,
            zoneId = zoneId,
        ) ?: run {
            dao.updateNextScheduledEpochMs(habit.id, 0L)
            return null
        }

        scheduleExactOrFallback(
            habitId = habit.id,
            strictness = habit.resolvedStrictness(),
            triggerAtMillis = triggerAt,
            isTestTrigger = false,
            isSnooze = false,
        )
        dao.updateNextScheduledEpochMs(habit.id, triggerAt)
        return triggerAt
    }

    suspend fun scheduleLinkedChildTrigger(
        child: HabitEntity,
        triggerAtMillis: Long,
        parentTitle: String = "",
    ) {
        if (child.id <= 0L || !child.isActive) return
        cancelRegularTrigger(child.id)
        dispatchTarget.cancelTrigger(habitId = child.id, isTestTrigger = false, isSnooze = true)
        dispatchTarget.scheduleLinkedTrigger(
            habitId = child.id,
            strictness = child.resolvedStrictness(),
            triggerAtMillis = triggerAtMillis,
            parentTitle = parentTitle,
        )
        dao.updateNextScheduledEpochMs(child.id, triggerAtMillis)
    }

    fun cancelHabit(habitId: Long) {
        if (habitId <= 0L) return
        cancelRegularTrigger(habitId)
        dispatchTarget.cancelTrigger(habitId = habitId, isTestTrigger = false, isSnooze = true)
        dispatchTarget.cancelLinkedTrigger(habitId)
    }

    fun cancelPendingSnooze(habitId: Long) {
        if (habitId <= 0L) return
        dispatchTarget.cancelTrigger(habitId = habitId, isTestTrigger = false, isSnooze = true)
    }

    fun cancelLinkedTrigger(habitId: Long) {
        if (habitId <= 0L) return
        dispatchTarget.cancelLinkedTrigger(habitId)
    }

    suspend fun scheduleSnooze(
        habitId: Long,
        delayMinutes: Int = 15,
        isTestTrigger: Boolean = false,
    ) {
        if (TestTriggerConstants.isTest(habitId, isTestTrigger)) return
        val habit = dao.getHabitById(habitId) ?: return
        // Cancel stale regular/linked interval triggers so snooze never races with an old fixed slot
        if (habit.resolvedFrequency() == FrequencyType.INTERVAL) {
            cancelRegularTrigger(habit.id)
            dispatchTarget.cancelLinkedTrigger(habit.id)
        }
        val triggerAt = clockMillis() + (delayMinutes.coerceAtLeast(1) * 60_000L)
        scheduleExactOrFallback(
            habitId = habit.id,
            strictness = habit.resolvedStrictness(),
            triggerAtMillis = triggerAt,
            isTestTrigger = false,
            isSnooze = true,
        )
        dao.updateNextScheduledEpochMs(habit.id, triggerAt)
    }

    suspend fun scheduleTestTrigger(
        habitId: Long = TestTriggerConstants.TEST_HABIT_ID,
        delaySeconds: Int = 5,
        overrideStrictness: StrictnessTier? = null,
        fallbackHabit: HabitEntity? = null,
    ) {
        val isSyntheticOnly = habitId <= 0L
        val loadedHabit = if (!isSyntheticOnly && fallbackHabit == null) {
            dao.getHabitById(habitId)
        } else {
            null
        }
        val effectiveStrictness = overrideStrictness
            ?: fallbackHabit?.resolvedStrictness()
            ?: loadedHabit?.resolvedStrictness()
            ?: StrictnessTier.GENTLE
        val habit = fallbackHabit
            ?: loadedHabit
            ?: TestTriggerConstants.syntheticHabit(effectiveStrictness)
        val resolvedHabitId = if (isSyntheticOnly) {
            TestTriggerConstants.TEST_HABIT_ID
        } else {
            habit.id
        }
        val triggerAt = clockMillis() + (delaySeconds.coerceAtLeast(1) * 1_000L)
        if (overrideStrictness != null || fallbackHabit != null || isSyntheticOnly) {
            dispatchTarget.scheduleTestTriggerWithStrictness(
                habitId = resolvedHabitId,
                strictness = effectiveStrictness,
                triggerAtMillis = triggerAt,
                canExact = dispatchTarget.canScheduleExactAlarms(),
                title = habit.title,
                subtitle = habit.subtitle,
                colorTone = habit.colorTone,
                frequencyType = habit.frequencyType,
            )
        } else {
            scheduleExactOrFallback(
                habitId = resolvedHabitId,
                strictness = effectiveStrictness,
                triggerAtMillis = triggerAt,
                isTestTrigger = true,
                isSnooze = false,
            )
        }
    }

    suspend fun rescheduleAllActiveHabits() {
        scheduleMutex.withLock {
            val zoneId = zoneIdProvider()
            val nowMillis = clockMillis()
            val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            val allHabits = dao.getAllHabitsOnce()
            val logsByHabitId = dao.getLogsForDateOnce(today.toString()).associateBy { it.habitId }

            for (habit in allHabits) {
                if (habit.id <= 0L) continue
                if (!habit.isActive) {
                    cancelHabit(habit.id)
                    if (habit.nextScheduledEpochMs != 0L) {
                        dao.updateNextScheduledEpochMs(habit.id, 0L)
                    }
                    continue
                }

                val todayLog = logsByHabitId[habit.id]
                val isCompletedToday = isHabitCompletedForDay(habit, todayLog)
                val existingNext = habit.nextScheduledEpochMs
                val startMin = habit.startTimeMinutes.coerceIn(0, 23 * 60 + 59)
                val endMin = habit.endTimeMinutes.coerceIn(startMin, 24 * 60)
                val endOfTodayMillis = today.atStartOfDay(zoneId)
                    .plusMinutes(endMin.toLong())
                    .toInstant()
                    .toEpochMilli()
                val tomorrowStartMillis = today.plusDays(1)
                    .atStartOfDay(zoneId)
                    .plusMinutes(startMin.toLong())
                    .toInstant()
                    .toEpochMilli()

                if (isCompletedToday) {
                    dispatchTarget.cancelTrigger(habit.id, isTestTrigger = false, isSnooze = true)
                    dispatchTarget.cancelLinkedTrigger(habit.id)
                    val nextTrigger = computeNextTriggerMillis(
                        habit = habit,
                        todayLog = todayLog,
                        nowMillis = nowMillis,
                        minLeadMs = 0L,
                        zoneId = zoneId,
                    )
                    if (nextTrigger == null) {
                        cancelRegularTrigger(habit.id)
                        dao.updateNextScheduledEpochMs(habit.id, 0L)
                    } else {
                        scheduleExactOrFallback(
                            habitId = habit.id,
                            strictness = habit.resolvedStrictness(),
                            triggerAtMillis = nextTrigger,
                            isTestTrigger = false,
                            isSnooze = false,
                        )
                        dao.updateNextScheduledEpochMs(habit.id, nextTrigger)
                    }
                    continue
                }

                // Preserve valid future rolling/snoozed interval slots across cold starts and reboots
                if (
                    habit.resolvedFrequency() == FrequencyType.INTERVAL &&
                    existingNext > nowMillis + RECONCILE_FUTURE_GUARD_MS &&
                    existingNext <= endOfTodayMillis
                ) {
                    scheduleExactOrFallback(
                        habitId = habit.id,
                        strictness = habit.resolvedStrictness(),
                        triggerAtMillis = existingNext,
                        isTestTrigger = false,
                        isSnooze = false,
                    )
                    continue
                }

                // Preserve armed linked triggers when fallback start time is disabled
                if (habit.isLinkedToParent() && !habit.linkedFallbackToStartTime) {
                    if (existingNext > nowMillis + RECONCILE_FUTURE_GUARD_MS) {
                        dispatchTarget.scheduleLinkedTrigger(
                            habitId = habit.id,
                            strictness = habit.resolvedStrictness(),
                            triggerAtMillis = existingNext,
                            parentTitle = "",
                        )
                    } else {
                        cancelRegularTrigger(habit.id)
                        dao.updateNextScheduledEpochMs(habit.id, 0L)
                    }
                    continue
                }

                // Preserve earlier armed linked triggers when fallback is enabled
                if (
                    habit.isLinkedToParent() &&
                    existingNext > nowMillis + RECONCILE_FUTURE_GUARD_MS &&
                    existingNext <= tomorrowStartMillis
                ) {
                    val fallback = computeNextTriggerMillis(
                        habit = habit,
                        todayLog = todayLog,
                        nowMillis = nowMillis,
                        minLeadMs = 0L,
                        zoneId = zoneId,
                    )
                    if (fallback == null || existingNext < fallback) {
                        dispatchTarget.scheduleLinkedTrigger(
                            habitId = habit.id,
                            strictness = habit.resolvedStrictness(),
                            triggerAtMillis = existingNext,
                            parentTitle = "",
                        )
                        continue
                    }
                }

                val triggerAt = computeNextTriggerMillis(
                    habit = habit,
                    todayLog = todayLog,
                    nowMillis = nowMillis,
                    minLeadMs = 0L,
                    zoneId = zoneId,
                )
                if (triggerAt == null) {
                    cancelRegularTrigger(habit.id)
                    dao.updateNextScheduledEpochMs(habit.id, 0L)
                } else {
                    scheduleExactOrFallback(
                        habitId = habit.id,
                        strictness = habit.resolvedStrictness(),
                        triggerAtMillis = triggerAt,
                        isTestTrigger = false,
                        isSnooze = false,
                    )
                    dao.updateNextScheduledEpochMs(habit.id, triggerAt)
                }
            }
        }
    }

    fun computeRollingIntervalTriggerMillis(
        habit: HabitEntity,
        todayLog: HabitLogEntity?,
        anchorEpochMs: Long = clockMillis(),
        zoneId: ZoneId = zoneIdProvider(),
    ): Long? {
        if (!habit.isActive) return null
        val start = habit.startTimeMinutes.coerceIn(0, 23 * 60 + 59)
        val end = habit.endTimeMinutes.coerceIn(start, 24 * 60)
        val stepMs = habit.intervalMinutes.coerceAtLeast(1) * 60_000L
        val today = Instant.ofEpochMilli(anchorEpochMs).atZone(zoneId).toLocalDate()
        val endEpochMs = today.atStartOfDay(zoneId)
            .plusMinutes(end.toLong())
            .toInstant()
            .toEpochMilli()
        val todayDone = isHabitCompletedForDay(habit, todayLog)

        if (!todayDone) {
            val candidate = anchorEpochMs + stepMs
            if (candidate <= endEpochMs) {
                return candidate
            }
        }

        if (habit.isLinkedToParent() && !habit.linkedFallbackToStartTime) {
            return null
        }

        return today.plusDays(1)
            .atStartOfDay(zoneId)
            .plusMinutes(start.toLong())
            .toInstant()
            .toEpochMilli()
    }

    fun computeNextTriggerMillis(
        habit: HabitEntity,
        todayLog: HabitLogEntity?,
        nowMillis: Long = clockMillis(),
        minLeadMs: Long = 0L,
        zoneId: ZoneId = zoneIdProvider(),
    ): Long? {
        if (!habit.isActive) return null
        if (habit.isLinkedToParent() && !habit.linkedFallbackToStartTime) return null
        val thresholdMillis = nowMillis + minLeadMs
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()

        return when (habit.resolvedFrequency()) {
            FrequencyType.INTERVAL -> {
                val start = habit.startTimeMinutes.coerceIn(0, 23 * 60 + 59)
                val end = habit.endTimeMinutes.coerceIn(start, 24 * 60)
                val step = habit.intervalMinutes.coerceAtLeast(1)
                val todayDone = isHabitCompletedForDay(habit, todayLog)

                if (!todayDone) {
                    var slot = start
                    while (slot <= end) {
                        val candidateMillis = today.atStartOfDay(zoneId)
                            .plusMinutes(slot.toLong())
                            .toInstant()
                            .toEpochMilli()
                        if (candidateMillis > thresholdMillis) {
                            return candidateMillis
                        }
                        slot += step
                    }
                }

                today.plusDays(1)
                    .atStartOfDay(zoneId)
                    .plusMinutes(start.toLong())
                    .toInstant()
                    .toEpochMilli()
            }

            FrequencyType.DAILY -> {
                val minute = habit.scheduledTimeMinutes.coerceIn(0, 23 * 60 + 59)
                val todayDone = todayLog?.isCompleted == true
                if (!todayDone) {
                    val todayMillis = today.atStartOfDay(zoneId)
                        .plusMinutes(minute.toLong())
                        .toInstant()
                        .toEpochMilli()
                    if (todayMillis > thresholdMillis) {
                        return todayMillis
                    }
                }
                today.plusDays(1)
                    .atStartOfDay(zoneId)
                    .plusMinutes(minute.toLong())
                    .toInstant()
                    .toEpochMilli()
            }

            FrequencyType.WEEKLY -> {
                val mask = habit.daysOfWeekMask
                if (mask == 0) return null
                val minute = habit.scheduledTimeMinutes.coerceIn(0, 23 * 60 + 59)
                val todayDone = todayLog?.isCompleted == true

                for (offset in 0..7) {
                    if (offset == 0 && todayDone) continue
                    val candidateDate = today.plusDays(offset.toLong())
                    val dayBit = HabitEntity.dayBit(candidateDate.dayOfWeek)
                    if ((mask and dayBit) == 0) continue

                    val candidateMillis = candidateDate.atStartOfDay(zoneId)
                        .plusMinutes(minute.toLong())
                        .toInstant()
                        .toEpochMilli()
                    if (candidateMillis > thresholdMillis) {
                        return candidateMillis
                    }
                }
                null
            }
        }
    }

    private fun scheduleExactOrFallback(
        habitId: Long,
        strictness: StrictnessTier,
        triggerAtMillis: Long,
        isTestTrigger: Boolean,
        isSnooze: Boolean,
    ) {
        if (dispatchTarget.canScheduleExactAlarms()) {
            try {
                when (strictness) {
                    StrictnessTier.ALARM, StrictnessTier.LOCKDOWN ->
                        dispatchTarget.scheduleAlarmClock(habitId, triggerAtMillis, isTestTrigger, isSnooze)
                    StrictnessTier.GENTLE ->
                        dispatchTarget.scheduleExactIdle(habitId, triggerAtMillis, isTestTrigger, isSnooze)
                }
            } catch (_: SecurityException) {
                dispatchTarget.scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger, isSnooze)
            }
        } else {
            dispatchTarget.scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger, isSnooze)
        }
    }

    private fun cancelRegularTrigger(habitId: Long) {
        dispatchTarget.cancelTrigger(habitId = habitId, isTestTrigger = false, isSnooze = false)
    }

    private class AndroidAlarmDispatchTarget(
        private val appContext: Context,
    ) : AlarmDispatchTarget {

        private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

        override fun canScheduleExactAlarms(): Boolean =
            InhabitPermissions.hasExactAlarmPermission(appContext)

        override fun scheduleAlarmClock(
            habitId: Long,
            triggerAtMillis: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) {
            val manager = alarmManager ?: return
            val pi = buildTriggerPendingIntent(habitId, isTestTrigger, isSnooze)
            val showRequestCode = if (TestTriggerConstants.isTest(habitId, isTestTrigger)) {
                TestTriggerConstants.TEST_REQUEST_CODE_BASE + 50
            } else {
                (habitId and 0x0001FFFFL).toInt()
            }
            val showIntent = PendingIntent.getActivity(
                appContext,
                showRequestCode,
                Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            try {
                manager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pi,
                )
            } catch (_: SecurityException) {
                scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger, isSnooze)
            } catch (_: Throwable) {
                scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger, isSnooze)
            }
        }

        override fun scheduleExactIdle(
            habitId: Long,
            triggerAtMillis: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) {
            val manager = alarmManager ?: return
            val pi = buildTriggerPendingIntent(habitId, isTestTrigger, isSnooze)
            try {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pi,
                )
            } catch (_: SecurityException) {
                scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger, isSnooze)
            } catch (_: Throwable) {
                scheduleFallbackIdle(habitId, triggerAtMillis, isTestTrigger, isSnooze)
            }
        }

        override fun scheduleFallbackIdle(
            habitId: Long,
            triggerAtMillis: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) {
            val manager = alarmManager ?: return
            val pi = buildTriggerPendingIntent(habitId, isTestTrigger, isSnooze)
            runCatching {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pi,
                )
            }
        }

        override fun cancelTrigger(
            habitId: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) {
            val pi = buildTriggerPendingIntent(habitId, isTestTrigger, isSnooze)
            runCatching {
                alarmManager?.cancel(pi)
                pi.cancel()
            }
        }

        override fun scheduleLinkedTrigger(
            habitId: Long,
            strictness: StrictnessTier,
            triggerAtMillis: Long,
            parentTitle: String,
        ) {
            val manager = alarmManager ?: return
            val pi = buildTriggerPendingIntent(
                habitId = habitId,
                isTestTrigger = false,
                isSnooze = false,
                isLinkedTrigger = true,
                subtitle = if (parentTitle.isNotBlank()) "After $parentTitle" else null,
            )
            if (canScheduleExactAlarms()) {
                try {
                    when (strictness) {
                        StrictnessTier.ALARM, StrictnessTier.LOCKDOWN -> {
                            val showIntent = PendingIntent.getActivity(
                                appContext,
                                (habitId and 0x0001FFFFL).toInt(),
                                Intent(appContext, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                },
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                            )
                            manager.setAlarmClock(
                                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                                pi,
                            )
                        }

                        StrictnessTier.GENTLE -> {
                            manager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                triggerAtMillis,
                                pi,
                            )
                        }
                    }
                } catch (_: Throwable) {
                    runCatching {
                        manager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pi,
                        )
                    }
                }
            } else {
                runCatching {
                    manager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pi,
                    )
                }
            }
        }

        override fun cancelLinkedTrigger(habitId: Long) {
            val pi = buildTriggerPendingIntent(
                habitId = habitId,
                isTestTrigger = false,
                isSnooze = false,
                isLinkedTrigger = true,
            )
            runCatching {
                alarmManager?.cancel(pi)
                pi.cancel()
            }
        }

        override fun scheduleTestTriggerWithStrictness(
            habitId: Long,
            strictness: StrictnessTier,
            triggerAtMillis: Long,
            canExact: Boolean,
            title: String,
            subtitle: String,
            colorTone: String,
            frequencyType: String,
        ) {
            val manager = alarmManager ?: return
            val pi = buildTriggerPendingIntent(
                habitId = habitId,
                isTestTrigger = true,
                isSnooze = false,
                overrideStrictness = strictness,
                title = title,
                subtitle = subtitle,
                colorTone = colorTone,
                frequencyType = frequencyType,
            )
            if (canExact) {
                try {
                    when (strictness) {
                        StrictnessTier.ALARM, StrictnessTier.LOCKDOWN -> {
                            val showRequestCode = if (TestTriggerConstants.isTest(habitId, isTestTrigger = true)) {
                                TestTriggerConstants.TEST_REQUEST_CODE_BASE + 50
                            } else {
                                (habitId and 0x0001FFFFL).toInt()
                            }
                            val showIntent = PendingIntent.getActivity(
                                appContext,
                                showRequestCode,
                                Intent(appContext, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                },
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                            )
                            manager.setAlarmClock(
                                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                                pi,
                            )
                        }

                        StrictnessTier.GENTLE -> {
                            manager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                triggerAtMillis,
                                pi,
                            )
                        }
                    }
                } catch (_: Throwable) {
                    runCatching {
                        manager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pi,
                        )
                    }
                }
            } else {
                runCatching {
                    manager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pi,
                    )
                }
            }
        }

        private fun buildTriggerPendingIntent(
            habitId: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
            isLinkedTrigger: Boolean = false,
            overrideStrictness: StrictnessTier? = null,
            title: String? = null,
            subtitle: String? = null,
            colorTone: String? = null,
            frequencyType: String? = null,
        ): PendingIntent {
            val isTest = TestTriggerConstants.isTest(habitId, isTestTrigger)
            val action = when {
                isTest -> ACTION_TRIGGER_TEST
                isLinkedTrigger -> ACTION_TRIGGER_LINKED
                isSnooze -> ACTION_TRIGGER_SNOOZE
                else -> ACTION_TRIGGER_HABIT
            }
            val requestCode = computeTriggerRequestCode(
                habitId = habitId,
                isTestTrigger = isTest,
                isSnooze = isSnooze,
                isLinkedTrigger = isLinkedTrigger,
                overrideStrictness = overrideStrictness,
            )
            val intent = Intent(appContext, AlarmTriggerReceiver::class.java).apply {
                this.action = action
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_IS_TEST_TRIGGER, isTest)
                putExtra(EXTRA_IS_SNOOZE, if (isTest || isLinkedTrigger) false else isSnooze)
                putExtra(EXTRA_IS_LINKED_TRIGGER, !isTest && isLinkedTrigger)
                if (overrideStrictness != null) {
                    putExtra(EXTRA_OVERRIDE_STRICTNESS, overrideStrictness.name)
                    putExtra(EXTRA_STRICTNESS, overrideStrictness.name)
                }
                if (!title.isNullOrBlank()) {
                    putExtra(EXTRA_TITLE, title)
                }
                if (subtitle != null) {
                    putExtra(EXTRA_SUBTITLE, subtitle)
                }
                if (!colorTone.isNullOrBlank()) {
                    putExtra(EXTRA_COLOR_TONE, colorTone)
                }
                if (!frequencyType.isNullOrBlank()) {
                    putExtra(EXTRA_FREQUENCY_TYPE, frequencyType)
                }
            }
            return PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }

    companion object {
        const val ACTION_TRIGGER_HABIT = "com.inhabit.app.ACTION_TRIGGER_HABIT"
        const val ACTION_TRIGGER_SNOOZE = "com.inhabit.app.ACTION_TRIGGER_SNOOZE"
        const val ACTION_TRIGGER_LINKED = "com.inhabit.app.ACTION_TRIGGER_LINKED"
        const val ACTION_TRIGGER_TEST = "com.inhabit.app.ACTION_TRIGGER_TEST"

        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_IS_TEST_TRIGGER = TestTriggerConstants.EXTRA_IS_TEST_TRIGGER
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_IS_LINKED_TRIGGER = "extra_is_linked_trigger"
        const val EXTRA_OVERRIDE_STRICTNESS = "extra_override_strictness"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_COLOR_TONE = "extra_color_tone"
        const val EXTRA_STRICTNESS = "extra_strictness"
        const val EXTRA_FREQUENCY_TYPE = "extra_frequency_type"

        private const val RECONCILE_FUTURE_GUARD_MS = 5_000L
        private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        private val DAY_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.US)

        fun isHabitCompletedForDay(habit: HabitEntity, todayLog: HabitLogEntity?): Boolean {
            if (todayLog == null) return false
            return if (habit.resolvedFrequency() == FrequencyType.INTERVAL) {
                todayLog.isCompleted || todayLog.completedCount >= habit.targetCount.coerceAtLeast(1)
            } else {
                todayLog.isCompleted
            }
        }

        suspend fun reconcileAllAlarms(context: Context) {
            val app = context.applicationContext as? InhabitApplication ?: return
            app.container.habitAlarmScheduler.rescheduleAllActiveHabits()
        }

        fun formatNextTriggerLabel(
            nextEpochMs: Long,
            nowEpochMs: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): String? {
            if (nextEpochMs <= 0L) return null
            val targetZdt = Instant.ofEpochMilli(nextEpochMs).atZone(zoneId)
            val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
            return when (targetZdt.toLocalDate()) {
                today -> "Next: ${targetZdt.format(TIME_FMT)}"
                today.plusDays(1) -> "Next: Tomorrow ${targetZdt.format(TIME_FMT)}"
                else -> "Next: ${targetZdt.format(DAY_TIME_FMT)}"
            }
        }

        fun computeTriggerRequestCode(
            habitId: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
            isLinkedTrigger: Boolean = false,
            overrideStrictness: StrictnessTier? = null,
        ): Int {
            if (TestTriggerConstants.isTest(habitId, isTestTrigger)) {
                return TestTriggerConstants.requestCodeForStrictness(
                    overrideStrictness ?: StrictnessTier.GENTLE,
                )
            }
            val safeIdPart = (habitId and 0x0001FFFFL).toInt()
            val kindOffset = when {
                isLinkedTrigger -> 2
                isSnooze -> 1
                else -> 0
            }
            return (safeIdPart * 4) + kindOffset
        }
    }
}
