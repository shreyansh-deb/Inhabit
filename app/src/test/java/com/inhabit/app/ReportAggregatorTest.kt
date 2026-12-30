package com.inhabit.app

import com.inhabit.app.core.reports.DemoReportsFactory
import com.inhabit.app.core.reports.MatrixCellState
import com.inhabit.app.core.reports.ReportAggregator
import com.inhabit.app.core.reports.ReportPeriod
import com.inhabit.app.core.reports.RhythmTier
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.HydrationEventEntity
import com.inhabit.app.data.local.RoutineRole
import com.inhabit.app.data.local.SnoozeEventEntity
import com.inhabit.app.data.repository.InhabitRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class ReportAggregatorTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun signedDriftHandlesStandardAndMidnightRollovers() {
        assertEquals(18, ReportAggregator.computeSignedDriftMinutes(7 * 60, 7 * 60 + 18))
        assertEquals(-12, ReportAggregator.computeSignedDriftMinutes(7 * 60, 6 * 60 + 48))
        assertEquals(0, ReportAggregator.computeSignedDriftMinutes(23 * 60 + 30, 23 * 60 + 30))
        // Scheduled 23:30 (1410), actual 00:15 (15) -> +45m
        assertEquals(45, ReportAggregator.computeSignedDriftMinutes(23 * 60 + 30, 15))
        // Scheduled 00:10 (10), actual 23:50 (1430) -> -20m
        assertEquals(-20, ReportAggregator.computeSignedDriftMinutes(10, 23 * 60 + 50))
        // Circular average of 23:45 and 00:15 is 00:00 (0)
        assertEquals(0, ReportAggregator.circularAverageMinutes(listOf(23 * 60 + 45, 15)))
    }

    @Test
    fun overnightSleepDurationComputesFromPreviousNightEpoch() {
        val dec27 = LocalDate.of(2026, 12, 27)
        val dec28 = LocalDate.of(2026, 12, 28)
        val sleepEpoch = dec27.atTime(23, 45).atZone(utc).toInstant().toEpochMilli()
        val wakeEpoch = dec28.atTime(7, 18).atZone(utc).toInstant().toEpochMilli()

        val durationEpoch = ReportAggregator.computeOvernightSleepDurationMinutes(
            sleepEpochMs = sleepEpoch,
            wakeEpochMs = wakeEpoch,
            sleepMinuteOfDay = 23 * 60 + 45,
            wakeMinuteOfDay = 7 * 60 + 18,
        )
        assertEquals(7 * 60 + 33, durationEpoch)

        val durationFallback = ReportAggregator.computeOvernightSleepDurationMinutes(
            sleepEpochMs = 0L,
            wakeEpochMs = 0L,
            sleepMinuteOfDay = 23 * 60 + 30,
            wakeMinuteOfDay = 7 * 60,
        )
        assertEquals(7 * 60 + 30, durationFallback)
    }

    @Test
    fun hydrationIntervalsAndBucketsSplitCleanly() {
        val day = LocalDate.of(2026, 12, 28)
        val epochs = listOf(
            day.atTime(8, 0).atZone(utc).toInstant().toEpochMilli(),
            day.atTime(9, 30).atZone(utc).toInstant().toEpochMilli(),
            day.atTime(12, 30).atZone(utc).toInstant().toEpochMilli(),
            day.atTime(15, 0).atZone(utc).toInstant().toEpochMilli(),
            day.atTime(18, 30).atZone(utc).toInstant().toEpochMilli(),
            day.atTime(21, 0).atZone(utc).toInstant().toEpochMilli(),
        )
        // Gaps: 90, 180, 150, 210, 150 -> avg = 156m
        assertEquals(156, ReportAggregator.computeAverageIntervalMinutes(epochs))

        val minutes = listOf(8 * 60, 9 * 60 + 30, 12 * 60 + 30, 15 * 60, 18 * 60 + 30, 21 * 60)
        val buckets = ReportAggregator.computeHydrationBuckets(minutes)
        assertEquals(2, buckets.morning)
        assertEquals(2, buckets.afternoon)
        assertEquals(2, buckets.evening)
        assertEquals(6, buckets.total)

        val spreadScore = ReportAggregator.computePacingScore(8, 8, buckets)
        val crammedScore = ReportAggregator.computePacingScore(8, 8, buckets.copy(morning = 0, afternoon = 0, evening = 8))
        assertTrue("Spread pacing should beat evening cramming", spreadScore > crammedScore)
    }

    @Test
    fun rhythmScoreReweightsCleanlyWhenSleepOrHydrationAbsent() {
        // Neither sleep/wake nor hydration configured -> 100% task completion = 100
        assertEquals(
            100,
            ReportAggregator.computeRhythmScore(
                completedTasks = 4,
                scheduledTasks = 4,
                hasSleepOrWakeConfigured = false,
                sleepWakeDriftValues = emptyList(),
                sleepWakeSnoozeTotal = 0,
                hasHydrationConfigured = false,
                hydrationScore = 0,
            ),
        )
        // Only hydration + tasks configured -> task 50/75 (2/3), hydration 25/75 (1/3)
        // Task=100, Hydration=70 -> (50*100 + 25*70)/75 = 90
        assertEquals(
            90,
            ReportAggregator.computeRhythmScore(
                completedTasks = 3,
                scheduledTasks = 3,
                hasSleepOrWakeConfigured = false,
                sleepWakeDriftValues = emptyList(),
                sleepWakeSnoozeTotal = 0,
                hasHydrationConfigured = true,
                hydrationScore = 70,
            ),
        )
        assertEquals(RhythmTier.LOCKED_IN, RhythmTier.fromScore(90))
        assertEquals(RhythmTier.STEADY, RhythmTier.fromScore(82))
        assertEquals(RhythmTier.BUILDING, RhythmTier.fromScore(60))
        assertEquals(RhythmTier.RESETTING, RhythmTier.fromScore(40))
    }

    @Test
    fun dailyWeeklyMonthlyBoundariesAndAggregationsMatchCalendar() {
        val sunday = LocalDate.of(2026, 12, 27)
        val (dStart, dEnd) = ReportAggregator.dateRangeFor(ReportPeriod.DAILY, sunday)
        assertEquals(sunday, dStart)
        assertEquals(sunday, dEnd)

        val (wStart, wEnd) = ReportAggregator.dateRangeFor(ReportPeriod.WEEKLY, sunday)
        assertEquals(DayOfWeek.MONDAY, wStart.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, wEnd.dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 21), wStart)
        assertEquals(LocalDate.of(2026, 12, 27), wEnd)

        val (mStart, mEnd) = ReportAggregator.dateRangeFor(ReportPeriod.MONTHLY, sunday)
        assertEquals(LocalDate.of(2026, 12, 1), mStart)
        assertEquals(LocalDate.of(2026, 12, 31), mEnd)
        assertFalse(ReportAggregator.canStepForward(ReportPeriod.DAILY, sunday, sunday))
        assertTrue(ReportAggregator.canStepForward(ReportPeriod.DAILY, sunday.minusDays(1), sunday))

        val wake = HabitEntity(
            id = 1L,
            title = "Wake Up",
            frequencyType = FrequencyType.DAILY.name,
            scheduledTimeMinutes = 7 * 60,
            routineRole = RoutineRole.WAKE_UP.name,
        )
        val sleep = HabitEntity(
            id = 2L,
            title = "Sleep",
            frequencyType = FrequencyType.DAILY.name,
            scheduledTimeMinutes = 23 * 60 + 30,
            routineRole = RoutineRole.SLEEP.name,
        )
        val water = HabitEntity(
            id = 3L,
            title = "Hydration",
            iconKey = HabitIconKey.WATER.name,
            frequencyType = FrequencyType.INTERVAL.name,
            startTimeMinutes = 8 * 60,
            endTimeMinutes = 22 * 60,
            targetCount = 4,
            routineRole = RoutineRole.HYDRATION.name,
        )
        val sat = LocalDate.of(2026, 12, 26)
        val logs = listOf(
            HabitLogEntity(
                habitId = 2L,
                dateKey = sat.toString(),
                completedCount = 1,
                isCompleted = true,
                actualCompletedEpochMs = sunday.atTime(0, 15).atZone(utc).toInstant().toEpochMilli(),
                scheduledMinuteOfDay = 23 * 60 + 30,
                driftMinutes = 45,
                snoozeCount = 1,
            ),
            HabitLogEntity(
                habitId = 1L,
                dateKey = sunday.toString(),
                completedCount = 1,
                isCompleted = true,
                actualCompletedEpochMs = sunday.atTime(7, 18).atZone(utc).toInstant().toEpochMilli(),
                scheduledMinuteOfDay = 7 * 60,
                driftMinutes = 18,
                snoozeCount = 1,
            ),
            HabitLogEntity(
                habitId = 3L,
                dateKey = sunday.toString(),
                completedCount = 4,
                isCompleted = true,
            ),
        )
        val hEvents = listOf(
            HydrationEventEntity(1L, 3L, sunday.toString(), sunday.atTime(8, 0).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(2L, 3L, sunday.toString(), sunday.atTime(10, 0).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(3L, 3L, sunday.toString(), sunday.atTime(14, 0).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(4L, 3L, sunday.toString(), sunday.atTime(19, 0).atZone(utc).toInstant().toEpochMilli()),
        )
        val snoozes = listOf(
            SnoozeEventEntity(1L, 1L, sunday.toString(), count = 1, lastSnoozedEpochMs = 1000L),
        )

        val daily = ReportAggregator.buildReport(
            period = ReportPeriod.DAILY,
            anchorDate = sunday,
            today = sunday,
            habits = listOf(wake, sleep, water),
            logs = logs,
            hydrationEvents = hEvents,
            snoozeEvents = snoozes,
            currentStreakDays = 5,
            zoneId = utc,
        )
        assertEquals(18, daily.wakeDriftAvgMin)
        assertEquals(1, daily.wakeSnoozes)
        assertEquals(7 * 60 + 3, daily.avgSleepDurationMin)
        assertEquals(4, daily.hydrationLogged)
        assertEquals(4, daily.hydrationTarget)
        assertNotNull(daily.hydrationAvgGapMin)

        val weekly = ReportAggregator.buildReport(
            period = ReportPeriod.WEEKLY,
            anchorDate = sunday,
            today = sunday,
            habits = listOf(wake, sleep, water),
            logs = logs,
            hydrationEvents = hEvents,
            snoozeEvents = snoozes,
            zoneId = utc,
        )
        assertEquals(7, weekly.sleepWakePoints.size)
        val wakeRow = weekly.habitMatrix.first { it.habitId == 1L }
        assertEquals(MatrixCellState.COMPLETED_SNOOZED, wakeRow.cells.last())

        val monthly = ReportAggregator.buildReport(
            period = ReportPeriod.MONTHLY,
            anchorDate = sunday,
            today = sunday,
            habits = listOf(wake, sleep, water),
            logs = logs,
            hydrationEvents = hEvents,
            snoozeEvents = snoozes,
            zoneId = utc,
        )
        assertEquals(31, monthly.heatmapCells.size)
        assertTrue(monthly.heatmapCells.last().isFuture)
    }

    @Test
    fun repositoryRecordsSnoozeAttachesOnCompleteAndResetsOnUndo() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(
            dao = dao,
            shieldDao = InMemoryShieldRuleDao(),
            frozenDao = InMemoryFrozenReminderDao(),
            quietWindowDao = InMemoryQuietWindowDao(),
        )
        val wakeId = repo.saveHabit(
            HabitEntity(
                title = "Wake Up",
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 7 * 60,
                routineRole = RoutineRole.WAKE_UP.name,
            ),
        )
        val wake = repo.getHabitById(wakeId)!!
        val today = LocalDate.of(2026, 12, 28)

        assertEquals(1, repo.recordHabitSnooze(wakeId, date = today, snoozedEpochMs = 1_000L))
        assertEquals(2, repo.recordHabitSnooze(wakeId, date = today, snoozedEpochMs = 2_000L))

        val completedMs = today.atTime(7, 25).atZone(utc).toInstant().toEpochMilli()
        repo.markHabitCompletedForToday(wake, date = today, completionEpochMs = completedMs, zoneId = utc)
        val saved = repo.getTodayLog(wakeId, today)!!
        assertEquals(2, saved.snoozeCount)
        assertEquals(25, saved.driftMinutes)
        assertEquals(completedMs, saved.actualCompletedEpochMs)

        repo.setHabitLogState(
            habitId = wakeId,
            completedCount = 0,
            isCompleted = false,
            date = today,
            resetTelemetryOnUncomplete = true,
        )
        val undone = repo.getTodayLog(wakeId, today)!!
        assertEquals(0, undone.snoozeCount)
        assertEquals(null, undone.driftMinutes)
        assertEquals(0L, undone.actualCompletedEpochMs)
        assertEquals(null, dao.getSnoozeEventForHabitDate(wakeId, today.toString()))
    }

    @Test
    fun demoReportsFactoryProducesAllThreePeriods() {
        ReportPeriod.entries.forEach { period ->
            val r = DemoReportsFactory.buildDemoReport(period = period, anchorDate = LocalDate.of(2026, 12, 28), zoneId = utc)
            assertTrue(r.isDemo)
            assertTrue(r.rhythmScore in 1..100)
            assertNotNull(r.avgSleepDurationMin)
            assertTrue(r.hydrationLogged > 0)
        }
    }

    @Test
    fun weeklyAndMonthlyHydrationBucketsAggregateEntireWindowIncludingLegacyHabitIds() {
        val anchor = LocalDate.of(2026, 12, 28) // Monday of week Dec 28..Jan 3; inside Dec 2026
        val dec10 = LocalDate.of(2026, 12, 10)
        val dec18 = LocalDate.of(2026, 12, 18)
        val dec21 = LocalDate.of(2026, 12, 21) // Monday of prev week
        val dec25 = LocalDate.of(2026, 12, 25) // Friday of prev week

        val water = HabitEntity(
            id = 10L,
            title = "Hydration",
            iconKey = HabitIconKey.WATER.name,
            frequencyType = FrequencyType.INTERVAL.name,
            startTimeMinutes = 8 * 60,
            endTimeMinutes = 22 * 60,
            targetCount = 6,
            routineRole = RoutineRole.HYDRATION.name,
        )

        val events = listOf(
            // Earlier in Dec (outside Dec 21-27 week, inside Dec month): 1 morning, 1 afternoon
            HydrationEventEntity(1L, 10L, dec10.toString(), dec10.atTime(8, 30).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(2L, 999L, dec18.toString(), dec18.atTime(14, 0).atZone(utc).toInstant().toEpochMilli()),
            // Week Dec 21-27: 2 morning, 2 afternoon, 1 evening (one under legacy habitId=999L)
            HydrationEventEntity(3L, 10L, dec21.toString(), dec21.atTime(7, 45).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(4L, 10L, dec21.toString(), dec21.atTime(13, 15).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(5L, 999L, dec25.toString(), dec25.atTime(9, 20).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(6L, 10L, dec25.toString(), dec25.atTime(15, 45).atZone(utc).toInstant().toEpochMilli()),
            HydrationEventEntity(7L, 10L, dec25.toString(), dec25.atTime(19, 10).atZone(utc).toInstant().toEpochMilli()),
            // Anchor day Dec 28 (outside Dec 21-27 week, inside Dec month): 1 evening
            HydrationEventEntity(8L, 10L, anchor.toString(), anchor.atTime(20, 0).atZone(utc).toInstant().toEpochMilli()),
        )

        // Logs include extra historical count without per-glass timestamps
        val logs = listOf(
            HabitLogEntity(habitId = 10L, dateKey = dec10.toString(), completedCount = 5, isCompleted = false),
            HabitLogEntity(habitId = 10L, dateKey = dec25.toString(), completedCount = 4, isCompleted = false),
        )

        val weekly = ReportAggregator.buildReport(
            period = ReportPeriod.WEEKLY,
            anchorDate = dec25,
            today = anchor,
            habits = listOf(water),
            logs = logs,
            hydrationEvents = events,
            zoneId = utc,
        )
        assertEquals(2, weekly.hydrationBuckets.morning)
        assertEquals(2, weekly.hydrationBuckets.afternoon)
        assertEquals(1, weekly.hydrationBuckets.evening)
        assertEquals(5, weekly.hydrationBuckets.total)

        val monthly = ReportAggregator.buildReport(
            period = ReportPeriod.MONTHLY,
            anchorDate = anchor,
            today = anchor,
            habits = listOf(water),
            logs = logs,
            hydrationEvents = events,
            zoneId = utc,
        )
        assertEquals(3, monthly.hydrationBuckets.morning)
        assertEquals(3, monthly.hydrationBuckets.afternoon)
        assertEquals(2, monthly.hydrationBuckets.evening)
        assertEquals(8, monthly.hydrationBuckets.total)

        val dec25Cell = monthly.heatmapCells.first { it.date == dec25 }
        assertEquals(4, dec25Cell.hydrationLogged)
        assertEquals(6, dec25Cell.hydrationTarget)
        assertEquals(1, dec25Cell.scheduledTasks)
    }
}
