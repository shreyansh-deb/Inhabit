package com.inhabit.app.core.reports

import androidx.compose.runtime.Immutable
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.HydrationEventEntity
import com.inhabit.app.data.local.RoutineRole
import com.inhabit.app.data.local.SnoozeEventEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ReportPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
}

enum class RhythmTier(val label: String) {
    LOCKED_IN("Locked In"),
    STEADY("Steady"),
    BUILDING("Building"),
    RESETTING("Resetting");

    companion object {
        fun fromScore(score: Int): RhythmTier = when {
            score >= 90 -> LOCKED_IN
            score >= 75 -> STEADY
            score >= 55 -> BUILDING
            else -> RESETTING
        }
    }
}

enum class MatrixCellState {
    NOT_SCHEDULED,
    MISSED,
    COMPLETED,
    COMPLETED_SNOOZED,
    FUTURE,
}

@Immutable
data class SleepWakePoint(
    val date: LocalDate,
    val label: String,
    val scheduledSleepMin: Int?,
    val actualSleepMin: Int?,
    val scheduledWakeMin: Int?,
    val actualWakeMin: Int?,
    val sleepDriftMin: Int?,
    val wakeDriftMin: Int?,
    val sleepDurationMin: Int?,
    val sleepSnoozes: Int,
    val wakeSnoozes: Int,
)

@Immutable
data class HydrationBucketCounts(
    val morning: Int = 0,
    val afternoon: Int = 0,
    val evening: Int = 0,
) {
    val total: Int get() = morning + afternoon + evening
}

@Immutable
data class HydrationDayBar(
    val date: LocalDate,
    val label: String,
    val glasses: Int,
    val target: Int,
    val hitGoal: Boolean,
    val avgGapMin: Int?,
)

@Immutable
data class DailyTaskRow(
    val habitId: Long,
    val title: String,
    val role: RoutineRole,
    val isCompleted: Boolean,
    val completedCount: Int,
    val targetCount: Int,
    val scheduledMinuteOfDay: Int?,
    val actualCompletedMinuteOfDay: Int?,
    val driftMinutes: Int?,
    val snoozeCount: Int,
    val isInterval: Boolean,
)

@Immutable
data class HabitMatrixRow(
    val habitId: Long,
    val title: String,
    val role: RoutineRole,
    val cells: List<MatrixCellState>,
    val completedCount: Int,
    val scheduledCount: Int,
    val totalSnoozes: Int,
)

@Immutable
data class HeatmapDayCell(
    val date: LocalDate,
    val dayOfMonth: Int,
    val rhythmScore: Int?,
    val isFuture: Boolean,
    val completedTasks: Int = 0,
    val scheduledTasks: Int = 0,
    val hydrationLogged: Int = 0,
    val hydrationTarget: Int = 0,
)

@Immutable
data class HabitConsistencyStat(
    val habitId: Long,
    val title: String,
    val ratePercent: Int,
    val totalSnoozes: Int,
)

@Immutable
data class InhabitReport(
    val period: ReportPeriod,
    val anchorDate: LocalDate,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val headerLabel: String,
    val shortPeriodBadge: String,
    val rhythmScore: Int,
    val tier: RhythmTier,
    val currentStreakDays: Int,
    val completionRatePercent: Int,
    val completedTasks: Int,
    val scheduledTasks: Int,
    val snoozeFreeDays: Int,
    val totalSnoozes: Int,
    val hasSleepOrWakeConfigured: Boolean,
    val hasHydrationConfigured: Boolean,
    val wakeScheduledAvgMin: Int?,
    val wakeActualAvgMin: Int?,
    val wakeDriftAvgMin: Int?,
    val wakeSnoozes: Int,
    val sleepScheduledAvgMin: Int?,
    val sleepActualAvgMin: Int?,
    val sleepDriftAvgMin: Int?,
    val sleepSnoozes: Int,
    val avgSleepDurationMin: Int?,
    val sleepWakePoints: List<SleepWakePoint>,
    val hydrationLogged: Int,
    val hydrationTarget: Int,
    val hydrationAvgGapMin: Int?,
    val hydrationFirstMin: Int?,
    val hydrationLastMin: Int?,
    val hydrationBuckets: HydrationBucketCounts,
    val hydrationGoalHitDays: Int,
    val hydrationTotalDays: Int,
    val hydrationEventMinutesToday: List<Int>,
    val hydrationDayBars: List<HydrationDayBar>,
    val dailyTasks: List<DailyTaskRow>,
    val habitMatrix: List<HabitMatrixRow>,
    val heatmapCells: List<HeatmapDayCell>,
    val mostConsistentHabit: HabitConsistencyStat?,
    val mostSnoozedHabit: HabitConsistencyStat?,
    val isDemo: Boolean = false,
)

/**
 * Pure aggregation engine turning persisted habits, logs, hydration timestamps, and snooze events
 * into Daily, Weekly, and Monthly [InhabitReport] models.
 */
object ReportAggregator {

    private const val MINUTES_PER_DAY = 1440
    private val DATE_SHORT_FMT = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val WEEKDAY_SHORT_FMT = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
    private val DAY_LABEL_FMT = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
    private val MONTH_YEAR_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val BADGE_DATE_FMT = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

    fun normalizeMinuteOfDay(minuteOfDay: Int): Int =
        ((minuteOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY

    /**
     * Computes signed `actual - scheduled` drift in minutes wrapped cleanly to `[-720, +720]`.
     * Example: scheduled `23:30 (1410)`, actual `00:15 (15)` -> `+45`.
     * Example: scheduled `00:10 (10)`, actual `23:50 (1430)` -> `-20`.
     */
    fun computeSignedDriftMinutes(scheduledMinuteOfDay: Int, actualMinuteOfDay: Int): Int {
        val scheduled = normalizeMinuteOfDay(scheduledMinuteOfDay)
        val actual = normalizeMinuteOfDay(actualMinuteOfDay)
        var diff = actual - scheduled
        if (diff > 720) diff -= MINUTES_PER_DAY
        if (diff < -720) diff += MINUTES_PER_DAY
        return diff
    }

    /**
     * Computes overnight sleep duration between previous evening's sleep completion and today's wake up.
     */
    fun computeOvernightSleepDurationMinutes(
        sleepEpochMs: Long,
        wakeEpochMs: Long,
        sleepMinuteOfDay: Int?,
        wakeMinuteOfDay: Int?,
    ): Int? {
        if (sleepEpochMs > 0L && wakeEpochMs > sleepEpochMs) {
            val diffMin = ((wakeEpochMs - sleepEpochMs) / 60_000L).toInt()
            if (diffMin in 60..1080) return diffMin
        }
        if (sleepMinuteOfDay != null && wakeMinuteOfDay != null) {
            val s = normalizeMinuteOfDay(sleepMinuteOfDay)
            val w = normalizeMinuteOfDay(wakeMinuteOfDay)
            val wrapped = ((w - s) + MINUTES_PER_DAY) % MINUTES_PER_DAY
            if (wrapped in 60..1080) return wrapped
        }
        return null
    }

    fun circularAverageMinutes(minutes: List<Int>): Int? {
        if (minutes.isEmpty()) return null
        var sinSum = 0.0
        var cosSum = 0.0
        for (m in minutes) {
            val angle = (normalizeMinuteOfDay(m).toDouble() / MINUTES_PER_DAY.toDouble()) * 2.0 * PI
            sinSum += sin(angle)
            cosSum += cos(angle)
        }
        if (abs(sinSum) < 1e-9 && abs(cosSum) < 1e-9) {
            return minutes.firstOrNull()?.let { normalizeMinuteOfDay(it) }
        }
        var angle = atan2(sinSum, cosSum)
        if (!angle.isFinite()) {
            return minutes.firstOrNull()?.let { normalizeMinuteOfDay(it) }
        }
        if (angle < 0.0) angle += 2.0 * PI
        return normalizeMinuteOfDay(((angle / (2.0 * PI)) * MINUTES_PER_DAY.toDouble()).roundToInt())
    }

    fun computeHydrationBuckets(minutesOfDay: List<Int>): HydrationBucketCounts {
        var morning = 0
        var afternoon = 0
        var evening = 0
        for (raw in minutesOfDay) {
            val m = normalizeMinuteOfDay(raw)
            when (m) {
                in 240..719 -> morning++
                in 720..1019 -> afternoon++
                else -> evening++
            }
        }
        return HydrationBucketCounts(
            morning = morning,
            afternoon = afternoon,
            evening = evening,
        )
    }

    fun computeAverageIntervalMinutes(sortedEpochMs: List<Long>): Int? {
        if (sortedEpochMs.size < 2) return null
        val sorted = sortedEpochMs.sorted()
        val gaps = ArrayList<Long>(sorted.size - 1)
        for (i in 1 until sorted.size) {
            val gapMin = (sorted[i] - sorted[i - 1]) / 60_000L
            if (gapMin in 1L..960L) {
                gaps.add(gapMin)
            }
        }
        if (gaps.isEmpty()) return null
        val avg = gaps.average()
        return if (avg.isFinite()) avg.roundToInt() else null
    }

    fun computePacingScore(
        glassesLogged: Int,
        targetGlasses: Int,
        buckets: HydrationBucketCounts,
    ): Int {
        if (glassesLogged <= 0 || targetGlasses <= 0) return 0
        val goalRatio = (glassesLogged.toDouble() / targetGlasses.toDouble()).coerceIn(0.0, 1.0)
        val bucketCount = buckets.total
        val balanceScore = when {
            bucketCount <= 0 -> 78.0
            bucketCount < 4 -> 85.0
            else -> {
                val nonEmpty = listOf(buckets.morning, buckets.afternoon, buckets.evening).count { it > 0 }
                when (nonEmpty) {
                    3 -> 100.0
                    2 -> 75.0
                    else -> 38.0
                }
            }
        }
        return (goalRatio * 70.0 + (balanceScore / 100.0) * 30.0).roundToInt().coerceIn(0, 100)
    }

    fun computeRhythmScore(
        completedTasks: Int,
        scheduledTasks: Int,
        hasSleepOrWakeConfigured: Boolean,
        sleepWakeDriftValues: List<Int>,
        sleepWakeSnoozeTotal: Int,
        hasHydrationConfigured: Boolean,
        hydrationScore: Int,
    ): Int {
        val taskScore = if (scheduledTasks <= 0) {
            0.0
        } else {
            (completedTasks.toDouble() / scheduledTasks.toDouble()).coerceIn(0.0, 1.0) * 100.0
        }
        val sleepScore = if (!hasSleepOrWakeConfigured || sleepWakeDriftValues.isEmpty()) {
            0.0
        } else {
            val avgAbsDrift = sleepWakeDriftValues.map { abs(it) }.average()
            val driftScore = (100.0 - avgAbsDrift * 0.85).coerceIn(20.0, 100.0)
            val avgSnoozes = sleepWakeSnoozeTotal.toDouble() / sleepWakeDriftValues.size.toDouble()
            val snoozePenalty = (avgSnoozes * 4.5).coerceIn(0.0, 20.0)
            (driftScore - snoozePenalty).coerceIn(0.0, 100.0)
        }

        val wTask = 0.50
        val wSleep = if (hasSleepOrWakeConfigured) 0.25 else 0.0
        val wHydration = if (hasHydrationConfigured) 0.25 else 0.0
        val totalWeight = wTask + wSleep + wHydration
        if (totalWeight <= 0.0) return 0

        val weighted = (wTask * taskScore + wSleep * sleepScore + wHydration * hydrationScore) / totalWeight
        return if (weighted.isFinite()) weighted.roundToInt().coerceIn(0, 100) else 0
    }

    fun dateRangeFor(period: ReportPeriod, anchorDate: LocalDate): Pair<LocalDate, LocalDate> {
        return when (period) {
            ReportPeriod.DAILY -> anchorDate to anchorDate
            ReportPeriod.WEEKLY -> {
                val start = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                start to start.plusDays(6)
            }
            ReportPeriod.MONTHLY -> {
                val ym = YearMonth.from(anchorDate)
                ym.atDay(1) to ym.atEndOfMonth()
            }
        }
    }

    fun shiftAnchorDate(period: ReportPeriod, anchorDate: LocalDate, delta: Int): LocalDate {
        return when (period) {
            ReportPeriod.DAILY -> anchorDate.plusDays(delta.toLong())
            ReportPeriod.WEEKLY -> anchorDate.plusWeeks(delta.toLong())
            ReportPeriod.MONTHLY -> anchorDate.plusMonths(delta.toLong())
        }
    }

    fun canStepForward(period: ReportPeriod, anchorDate: LocalDate, today: LocalDate): Boolean {
        val next = shiftAnchorDate(period, anchorDate, +1)
        val (nextStart, _) = dateRangeFor(period, next)
        return !nextStart.isAfter(today)
    }

    fun buildReport(
        period: ReportPeriod,
        anchorDate: LocalDate,
        today: LocalDate,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        hydrationEvents: List<HydrationEventEntity>,
        snoozeEvents: List<SnoozeEventEntity> = emptyList(),
        currentStreakDays: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): InhabitReport {
        val (startDate, endDate) = dateRangeFor(period, anchorDate)
        val activeHabits = habits.filter { it.isActive }.sortedWith(compareBy<HabitEntity> { it.sortOrder }.thenBy { it.id })
        val allDates = generateDates(startDate, endDate)
        val elapsedDates = allDates.filter { !it.isAfter(today) }

        val logsByKey = logs.associateBy { it.habitId to it.dateKey }
        val snoozesByKey = snoozeEvents.associateBy { it.habitId to it.dateKey }
        val hydrationByDateHabit = hydrationEvents.groupBy { it.dateKey to it.habitId }
        val hydrationByDate = hydrationEvents.groupBy { it.dateKey }

        val wakeHabits = activeHabits.filter { it.effectiveRole() == RoutineRole.WAKE_UP }
        val sleepHabits = activeHabits.filter { it.effectiveRole() == RoutineRole.SLEEP }
        val hydrationHabits = activeHabits.filter {
            it.effectiveRole() == RoutineRole.HYDRATION || it.resolvedFrequency() == FrequencyType.INTERVAL
        }
        val hasSleepOrWakeConfigured = wakeHabits.isNotEmpty() || sleepHabits.isNotEmpty()
        val hasHydrationConfigured = hydrationHabits.isNotEmpty()

        // Sleep & Wake series
        val sleepWakePoints = ArrayList<SleepWakePoint>(allDates.size)
        val wakeScheduledList = ArrayList<Int>()
        val wakeActualList = ArrayList<Int>()
        val wakeDriftList = ArrayList<Int>()
        var wakeSnoozes = 0

        val sleepScheduledList = ArrayList<Int>()
        val sleepActualList = ArrayList<Int>()
        val sleepDriftList = ArrayList<Int>()
        var sleepSnoozes = 0
        val sleepDurations = ArrayList<Int>()

        for (date in allDates) {
            val dateKey = date.toString()
            val prevDateKey = date.minusDays(1).toString()
            val wakeHabit = wakeHabits.firstOrNull { it.isScheduledForDate(date) } ?: wakeHabits.firstOrNull()
            val sleepHabit = sleepHabits.firstOrNull { it.isScheduledForDate(date) } ?: sleepHabits.firstOrNull()
            val prevSleepHabit = sleepHabits.firstOrNull { it.isScheduledForDate(date.minusDays(1)) } ?: sleepHabits.firstOrNull()

            val wakeLog = wakeHabit?.let { logsByKey[it.id to dateKey] }
            val sleepLog = sleepHabit?.let { logsByKey[it.id to dateKey] }
            val prevSleepLog = prevSleepHabit?.let { logsByKey[it.id to prevDateKey] }

            val wSched = wakeLog?.scheduledMinuteOfDay ?: wakeHabit?.scheduledTimeMinutes
            val wAct = wakeLog?.takeIf { it.isCompleted }?.let { extractActualMinute(it, zoneId) }
            val wSnooze = wakeHabit?.let { maxOf(wakeLog?.snoozeCount ?: 0, snoozesByKey[it.id to dateKey]?.count ?: 0) } ?: 0
            val wDrift = if (wSched != null && wAct != null) {
                wakeLog?.driftMinutes ?: computeSignedDriftMinutes(wSched, wAct)
            } else null

            val sSched = sleepLog?.scheduledMinuteOfDay ?: sleepHabit?.scheduledTimeMinutes
            val sAct = sleepLog?.takeIf { it.isCompleted }?.let { extractActualMinute(it, zoneId) }
            val sSnooze = sleepHabit?.let { maxOf(sleepLog?.snoozeCount ?: 0, snoozesByKey[it.id to dateKey]?.count ?: 0) } ?: 0
            val sDrift = if (sSched != null && sAct != null) {
                sleepLog?.driftMinutes ?: computeSignedDriftMinutes(sSched, sAct)
            } else null

            val prevSleepAct = prevSleepLog?.takeIf { it.isCompleted }?.let { extractActualMinute(it, zoneId) }
            val sleepDur = if (wAct != null && prevSleepAct != null) {
                computeOvernightSleepDurationMinutes(
                    sleepEpochMs = prevSleepLog.actualCompletedEpochMs.takeIf { it > 0L } ?: prevSleepLog.updatedAt,
                    wakeEpochMs = wakeLog.actualCompletedEpochMs.takeIf { it > 0L } ?: wakeLog.updatedAt,
                    sleepMinuteOfDay = prevSleepAct,
                    wakeMinuteOfDay = wAct,
                )
            } else null

            val shortLabel = when (period) {
                ReportPeriod.DAILY -> date.format(DATE_SHORT_FMT)
                ReportPeriod.WEEKLY -> date.format(WEEKDAY_SHORT_FMT).take(1)
                ReportPeriod.MONTHLY -> date.dayOfMonth.toString()
            }

            sleepWakePoints.add(
                SleepWakePoint(
                    date = date,
                    label = shortLabel,
                    scheduledSleepMin = sSched,
                    actualSleepMin = sAct,
                    scheduledWakeMin = wSched,
                    actualWakeMin = wAct,
                    sleepDriftMin = sDrift,
                    wakeDriftMin = wDrift,
                    sleepDurationMin = sleepDur,
                    sleepSnoozes = sSnooze,
                    wakeSnoozes = wSnooze,
                ),
            )

            if (!date.isAfter(today)) {
                if (wSched != null && wAct != null) {
                    wakeScheduledList.add(wSched)
                    wakeActualList.add(wAct)
                    if (wDrift != null) wakeDriftList.add(wDrift)
                }
                wakeSnoozes += wSnooze

                if (sSched != null && sAct != null) {
                    sleepScheduledList.add(sSched)
                    sleepActualList.add(sAct)
                    if (sDrift != null) sleepDriftList.add(sDrift)
                }
                sleepSnoozes += sSnooze

                if (sleepDur != null) sleepDurations.add(sleepDur)
            }
        }

        // Hydration metrics
        var hydrationLoggedTotal = 0
        var hydrationTargetTotal = 0
        var hydrationGoalHitDays = 0
        var hydrationActiveDays = 0
        val allGapAverages = ArrayList<Int>()
        val allHydrationEventMinutes = ArrayList<Int>()
        val hydrationDayBars = ArrayList<HydrationDayBar>(allDates.size)
        var dailyHydrationEventMinutes: List<Int> = emptyList()
        var dailyHydrationFirstMin: Int? = null
        var dailyHydrationLastMin: Int? = null
        val pacingScores = ArrayList<Int>()

        for (date in allDates) {
            val dateKey = date.toString()
            val scheduledHydration = hydrationHabits.filter { it.isScheduledForDate(date) }
            val dayTarget = scheduledHydration.sumOf { it.targetCount.coerceAtLeast(1) }
            var dayLogged = 0
            val dayEventEpochs = ArrayList<Long>()
            val dayEventMinutes = ArrayList<Int>()
            val seenEventIds = HashSet<Long>()
            val seenEpochs = HashSet<Long>()

            fun recordHydrationEvent(ev: HydrationEventEntity) {
                val isNew = if (ev.id > 0L) seenEventIds.add(ev.id) else seenEpochs.add(ev.timestampEpochMs)
                if (isNew) {
                    dayEventEpochs.add(ev.timestampEpochMs)
                    dayEventMinutes.add(epochToMinuteOfDay(ev.timestampEpochMs, zoneId))
                }
            }

            for (habit in scheduledHydration) {
                val log = logsByKey[habit.id to dateKey]
                val events = hydrationByDateHabit[dateKey to habit.id].orEmpty()
                val loggedForHabit = maxOf(log?.completedCount ?: 0, events.size)
                dayLogged += loggedForHabit
                for (ev in events) {
                    recordHydrationEvent(ev)
                }
            }
            // Include any hydration events recorded on this date under legacy/renamed habit IDs
            for (ev in hydrationByDate[dateKey].orEmpty()) {
                recordHydrationEvent(ev)
            }

            val hitGoal = dayTarget > 0 && dayLogged >= dayTarget
            val dayAvgGap = computeAverageIntervalMinutes(dayEventEpochs)

            hydrationDayBars.add(
                HydrationDayBar(
                    date = date,
                    label = when (period) {
                        ReportPeriod.DAILY -> date.format(DATE_SHORT_FMT)
                        ReportPeriod.WEEKLY -> date.format(WEEKDAY_SHORT_FMT).take(1)
                        ReportPeriod.MONTHLY -> date.dayOfMonth.toString()
                    },
                    glasses = dayLogged,
                    target = dayTarget,
                    hitGoal = hitGoal,
                    avgGapMin = dayAvgGap,
                ),
            )

            if (!date.isAfter(today)) {
                allHydrationEventMinutes.addAll(dayEventMinutes)
                if (dayAvgGap != null) allGapAverages.add(dayAvgGap)
                if (dayTarget > 0) {
                    hydrationActiveDays++
                    hydrationLoggedTotal += dayLogged
                    hydrationTargetTotal += dayTarget
                    if (hitGoal) hydrationGoalHitDays++
                    val dayBuckets = computeHydrationBuckets(dayEventMinutes)
                    pacingScores.add(computePacingScore(dayLogged, dayTarget, dayBuckets))
                }
            }

            if (date == anchorDate) {
                val sortedEpochs = dayEventEpochs.sorted()
                dailyHydrationEventMinutes = sortedEpochs.map { epochToMinuteOfDay(it, zoneId) }
                dailyHydrationFirstMin = dailyHydrationEventMinutes.firstOrNull()
                dailyHydrationLastMin = dailyHydrationEventMinutes.lastOrNull()
            }
        }

        val hydrationBuckets = computeHydrationBuckets(allHydrationEventMinutes)
        val hydrationAvgGapMin = allGapAverages
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.takeIf { it.isFinite() }
            ?.roundToInt()
        val overallHydrationScore = pacingScores
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.takeIf { it.isFinite() }
            ?.roundToInt()
            ?: 0

        // Tasks, snooze-free days, matrix & consistency
        var completedTasksTotal = 0
        var scheduledTasksTotal = 0
        var totalSnoozes = 0
        var snoozeFreeDays = 0

        val dailyTasks = ArrayList<DailyTaskRow>()
        val habitMatrix = ArrayList<HabitMatrixRow>()
        val habitStats = ArrayList<HabitConsistencyStat>()

        for (date in elapsedDates) {
            val dateKey = date.toString()
            var daySnoozes = 0
            var dayScheduled = 0
            for (habit in activeHabits) {
                if (!habit.isScheduledForDate(date)) continue
                dayScheduled++
                scheduledTasksTotal++
                val log = logsByKey[habit.id to dateKey]
                val target = habit.targetCount.coerceAtLeast(1)
                val count = log?.completedCount ?: 0
                val done = log?.isCompleted ?: (count >= target)
                if (done) completedTasksTotal++
                val snoozes = maxOf(log?.snoozeCount ?: 0, snoozesByKey[habit.id to dateKey]?.count ?: 0)
                daySnoozes += snoozes
                totalSnoozes += snoozes
            }
            if (dayScheduled > 0 && daySnoozes == 0) snoozeFreeDays++
        }

        for (habit in activeHabits) {
            // Daily task row (for anchorDate)
            if (habit.isScheduledForDate(anchorDate)) {
                val dk = anchorDate.toString()
                val log = logsByKey[habit.id to dk]
                val isInterval = habit.resolvedFrequency() == FrequencyType.INTERVAL
                val target = habit.targetCount.coerceAtLeast(1)
                val count = log?.completedCount ?: 0
                val done = log?.isCompleted ?: (count >= target)
                val snoozes = maxOf(log?.snoozeCount ?: 0, snoozesByKey[habit.id to dk]?.count ?: 0)
                val schedMin = if (isInterval) habit.startTimeMinutes else (log?.scheduledMinuteOfDay ?: habit.scheduledTimeMinutes)
                val actMin = if (done) log?.let { extractActualMinute(it, zoneId) } else null
                val drift = if (!isInterval && done && actMin != null) {
                    log?.driftMinutes ?: computeSignedDriftMinutes(schedMin, actMin)
                } else null
                dailyTasks.add(
                    DailyTaskRow(
                        habitId = habit.id,
                        title = habit.title,
                        role = habit.effectiveRole(),
                        isCompleted = done,
                        completedCount = count,
                        targetCount = target,
                        scheduledMinuteOfDay = schedMin,
                        actualCompletedMinuteOfDay = actMin,
                        driftMinutes = drift,
                        snoozeCount = snoozes,
                        isInterval = isInterval,
                    ),
                )
            }

            // Matrix row (across allDates)
            var rowCompleted = 0
            var rowScheduled = 0
            var rowSnoozes = 0
            val cells = allDates.map { date ->
                when {
                    !habit.isScheduledForDate(date) -> MatrixCellState.NOT_SCHEDULED
                    date.isAfter(today) -> MatrixCellState.FUTURE
                    else -> {
                        rowScheduled++
                        val dk = date.toString()
                        val log = logsByKey[habit.id to dk]
                        val target = habit.targetCount.coerceAtLeast(1)
                        val count = log?.completedCount ?: 0
                        val done = log?.isCompleted ?: (count >= target)
                        val snoozes = maxOf(log?.snoozeCount ?: 0, snoozesByKey[habit.id to dk]?.count ?: 0)
                        rowSnoozes += snoozes
                        if (done) {
                            rowCompleted++
                            if (snoozes > 0) MatrixCellState.COMPLETED_SNOOZED else MatrixCellState.COMPLETED
                        } else {
                            MatrixCellState.MISSED
                        }
                    }
                }
            }
            if (rowScheduled > 0 || cells.any { it == MatrixCellState.FUTURE }) {
                habitMatrix.add(
                    HabitMatrixRow(
                        habitId = habit.id,
                        title = habit.title,
                        role = habit.effectiveRole(),
                        cells = cells,
                        completedCount = rowCompleted,
                        scheduledCount = rowScheduled,
                        totalSnoozes = rowSnoozes,
                    ),
                )
            }
            if (rowScheduled > 0) {
                habitStats.add(
                    HabitConsistencyStat(
                        habitId = habit.id,
                        title = habit.title,
                        ratePercent = ((rowCompleted.toDouble() / rowScheduled.toDouble()) * 100.0).roundToInt(),
                        totalSnoozes = rowSnoozes,
                    ),
                )
            }
        }

        val sortedDailyTasks = dailyTasks.sortedWith(
            compareBy<DailyTaskRow> { it.scheduledMinuteOfDay ?: Int.MAX_VALUE }
                .thenBy { it.title },
        )

        // Heatmap cells (for monthly/weekly daily score map)
        val heatmapCells = allDates.map { date ->
            if (date.isAfter(today)) {
                HeatmapDayCell(date = date, dayOfMonth = date.dayOfMonth, rhythmScore = null, isFuture = true)
            } else {
                val dk = date.toString()
                var dSched = 0
                var dDone = 0
                val dDrifts = ArrayList<Int>()
                var dSleepSnoozes = 0
                var dHydrationLogged = 0
                var dHydrationTarget = 0
                val dHydrationMinutes = ArrayList<Int>()

                for (habit in activeHabits) {
                    if (!habit.isScheduledForDate(date)) continue
                    dSched++
                    val log = logsByKey[habit.id to dk]
                    val target = habit.targetCount.coerceAtLeast(1)
                    val count = log?.completedCount ?: 0
                    val done = log?.isCompleted ?: (count >= target)
                    if (done) dDone++
                    val role = habit.effectiveRole()
                    if (role == RoutineRole.WAKE_UP || role == RoutineRole.SLEEP) {
                        val snoozes = maxOf(log?.snoozeCount ?: 0, snoozesByKey[habit.id to dk]?.count ?: 0)
                        dSleepSnoozes += snoozes
                        if (done && log != null) {
                            val act = extractActualMinute(log, zoneId)
                            if (act != null) {
                                val sched = log.scheduledMinuteOfDay ?: habit.scheduledTimeMinutes
                                dDrifts.add(log.driftMinutes ?: computeSignedDriftMinutes(sched, act))
                            }
                        }
                    }
                    if (role == RoutineRole.HYDRATION || habit.resolvedFrequency() == FrequencyType.INTERVAL) {
                        val evs = hydrationByDateHabit[dk to habit.id].orEmpty()
                        dHydrationLogged += maxOf(count, evs.size)
                        dHydrationTarget += target
                        evs.forEach { dHydrationMinutes.add(epochToMinuteOfDay(it.timestampEpochMs, zoneId)) }
                    }
                }
                val dHydrationScore = computePacingScore(
                    glassesLogged = dHydrationLogged,
                    targetGlasses = dHydrationTarget,
                    buckets = computeHydrationBuckets(dHydrationMinutes),
                )
                val dayScore = if (dSched == 0) {
                    null
                } else {
                    computeRhythmScore(
                        completedTasks = dDone,
                        scheduledTasks = dSched,
                        hasSleepOrWakeConfigured = hasSleepOrWakeConfigured,
                        sleepWakeDriftValues = dDrifts,
                        sleepWakeSnoozeTotal = dSleepSnoozes,
                        hasHydrationConfigured = hasHydrationConfigured && dHydrationTarget > 0,
                        hydrationScore = dHydrationScore,
                    )
                }
                HeatmapDayCell(
                    date = date,
                    dayOfMonth = date.dayOfMonth,
                    rhythmScore = dayScore,
                    isFuture = false,
                    completedTasks = dDone,
                    scheduledTasks = dSched,
                    hydrationLogged = dHydrationLogged,
                    hydrationTarget = dHydrationTarget,
                )
            }
        }

        val combinedDrifts = wakeDriftList + sleepDriftList
        val rhythmScore = computeRhythmScore(
            completedTasks = completedTasksTotal,
            scheduledTasks = scheduledTasksTotal,
            hasSleepOrWakeConfigured = hasSleepOrWakeConfigured,
            sleepWakeDriftValues = combinedDrifts,
            sleepWakeSnoozeTotal = wakeSnoozes + sleepSnoozes,
            hasHydrationConfigured = hasHydrationConfigured,
            hydrationScore = overallHydrationScore,
        )

        val completionRatePercent = if (scheduledTasksTotal > 0) {
            ((completedTasksTotal.toDouble() / scheduledTasksTotal.toDouble()) * 100.0).roundToInt()
        } else 0

        val mostConsistentHabit = habitStats.maxWithOrNull(
            compareBy<HabitConsistencyStat> { it.ratePercent }.thenBy { -it.totalSnoozes },
        )
        val mostSnoozedHabit = habitStats
            .filter { it.totalSnoozes > 0 }
            .maxWithOrNull(compareBy<HabitConsistencyStat> { it.totalSnoozes }.thenBy { it.ratePercent })

        val headerLabel = when (period) {
            ReportPeriod.DAILY -> when (anchorDate) {
                today -> "Today, ${anchorDate.format(DATE_SHORT_FMT)}"
                today.minusDays(1) -> "Yesterday, ${anchorDate.format(DATE_SHORT_FMT)}"
                else -> anchorDate.format(DAY_LABEL_FMT)
            }
            ReportPeriod.WEEKLY -> {
                if (startDate.month == endDate.month) {
                    "${startDate.format(DATE_SHORT_FMT)} - ${endDate.dayOfMonth}"
                } else {
                    "${startDate.format(DATE_SHORT_FMT)} - ${endDate.format(DATE_SHORT_FMT)}"
                }
            }
            ReportPeriod.MONTHLY -> anchorDate.format(MONTH_YEAR_FMT)
        }

        val shortBadge = when (period) {
            ReportPeriod.DAILY -> anchorDate.format(BADGE_DATE_FMT).uppercase(Locale.US)
            ReportPeriod.WEEKLY -> "WEEKLY RECAP"
            ReportPeriod.MONTHLY -> anchorDate.format(MONTH_YEAR_FMT).uppercase(Locale.US)
        }

        val firstAllMin = if (period == ReportPeriod.DAILY) {
            dailyHydrationFirstMin
        } else {
            allHydrationEventMinutes.minOrNull()
        }
        val lastAllMin = if (period == ReportPeriod.DAILY) {
            dailyHydrationLastMin
        } else {
            allHydrationEventMinutes.maxOrNull()
        }

        return InhabitReport(
            period = period,
            anchorDate = anchorDate,
            startDate = startDate,
            endDate = endDate,
            headerLabel = headerLabel,
            shortPeriodBadge = shortBadge,
            rhythmScore = rhythmScore,
            tier = RhythmTier.fromScore(rhythmScore),
            currentStreakDays = currentStreakDays,
            completionRatePercent = completionRatePercent,
            completedTasks = completedTasksTotal,
            scheduledTasks = scheduledTasksTotal,
            snoozeFreeDays = snoozeFreeDays,
            totalSnoozes = totalSnoozes,
            hasSleepOrWakeConfigured = hasSleepOrWakeConfigured,
            hasHydrationConfigured = hasHydrationConfigured,
            wakeScheduledAvgMin = circularAverageMinutes(wakeScheduledList),
            wakeActualAvgMin = circularAverageMinutes(wakeActualList),
            wakeDriftAvgMin = wakeDriftList.takeIf { it.isNotEmpty() }?.average()?.takeIf { it.isFinite() }?.roundToInt(),
            wakeSnoozes = wakeSnoozes,
            sleepScheduledAvgMin = circularAverageMinutes(sleepScheduledList),
            sleepActualAvgMin = circularAverageMinutes(sleepActualList),
            sleepDriftAvgMin = sleepDriftList.takeIf { it.isNotEmpty() }?.average()?.takeIf { it.isFinite() }?.roundToInt(),
            sleepSnoozes = sleepSnoozes,
            avgSleepDurationMin = sleepDurations.takeIf { it.isNotEmpty() }?.average()?.takeIf { it.isFinite() }?.roundToInt(),
            sleepWakePoints = sleepWakePoints,
            hydrationLogged = hydrationLoggedTotal,
            hydrationTarget = hydrationTargetTotal,
            hydrationAvgGapMin = hydrationAvgGapMin,
            hydrationFirstMin = firstAllMin,
            hydrationLastMin = lastAllMin,
            hydrationBuckets = hydrationBuckets,
            hydrationGoalHitDays = hydrationGoalHitDays,
            hydrationTotalDays = hydrationActiveDays,
            hydrationEventMinutesToday = dailyHydrationEventMinutes,
            hydrationDayBars = hydrationDayBars,
            dailyTasks = sortedDailyTasks,
            habitMatrix = habitMatrix,
            heatmapCells = heatmapCells,
            mostConsistentHabit = mostConsistentHabit,
            mostSnoozedHabit = mostSnoozedHabit,
            isDemo = false,
        )
    }

    private fun generateDates(start: LocalDate, end: LocalDate): List<LocalDate> {
        val result = ArrayList<LocalDate>()
        var cursor = start
        while (!cursor.isAfter(end)) {
            result.add(cursor)
            cursor = cursor.plusDays(1)
        }
        return result
    }

    private fun extractActualMinute(log: HabitLogEntity, zoneId: ZoneId): Int? {
        val epoch = if (log.actualCompletedEpochMs > 0L) log.actualCompletedEpochMs else log.updatedAt
        if (epoch <= 0L) return null
        return epochToMinuteOfDay(epoch, zoneId)
    }

    private fun epochToMinuteOfDay(epochMs: Long, zoneId: ZoneId): Int {
        val zdt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        return zdt.hour * 60 + zdt.minute
    }

    fun formatMinute(minutes: Int): String {
        val norm = normalizeMinuteOfDay(minutes)
        return String.format(Locale.US, "%02d:%02d", norm / 60, norm % 60)
    }

    fun formatDrift(driftMinutes: Int): String = when {
        driftMinutes == 0 -> "On time"
        driftMinutes > 0 -> "+${driftMinutes}m"
        else -> "${driftMinutes}m"
    }

    fun formatDuration(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h <= 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }
}
