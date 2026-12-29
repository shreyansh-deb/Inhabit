package com.inhabit.app.core.reports

import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.HydrationEventEntity
import com.inhabit.app.data.local.RoutineRole
import com.inhabit.app.data.local.SnoozeEventEntity
import com.inhabit.app.data.local.StrictnessTier
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/**
 * Deterministic 30-day realistic dataset powering Developer Lab Story previews
 * without reading or mutating any real Room tables.
 */
object DemoReportsFactory {

    fun buildDemoReport(
        period: ReportPeriod,
        anchorDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): InhabitReport {
        val habits = listOf(
            HabitEntity(
                id = 1L,
                title = "Wake Up",
                iconKey = HabitIconKey.FOCUS.name,
                colorTone = HabitColorTone.ROYAL_BLUE.name,
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 7 * 60,
                strictness = StrictnessTier.LOCKDOWN.name,
                sortOrder = 0,
                routineRole = RoutineRole.WAKE_UP.name,
            ),
            HabitEntity(
                id = 2L,
                title = "Hydration",
                iconKey = HabitIconKey.WATER.name,
                colorTone = HabitColorTone.PLUM.name,
                frequencyType = FrequencyType.INTERVAL.name,
                startTimeMinutes = 7 * 60 + 30,
                endTimeMinutes = 22 * 60 + 30,
                intervalMinutes = 90,
                targetCount = 8,
                strictness = StrictnessTier.GENTLE.name,
                sortOrder = 1,
                routineRole = RoutineRole.HYDRATION.name,
            ),
            HabitEntity(
                id = 3L,
                title = "Morning Mobility",
                iconKey = HabitIconKey.FITNESS.name,
                colorTone = HabitColorTone.TEAL.name,
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 7 * 60 + 45,
                strictness = StrictnessTier.GENTLE.name,
                sortOrder = 2,
                routineRole = RoutineRole.GENERAL.name,
            ),
            HabitEntity(
                id = 4L,
                title = "Evening Dry Fruits",
                iconKey = HabitIconKey.NUTRITION.name,
                colorTone = HabitColorTone.BRONZE.name,
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 19 * 60,
                strictness = StrictnessTier.ALARM.name,
                sortOrder = 3,
                routineRole = RoutineRole.GENERAL.name,
            ),
            HabitEntity(
                id = 5L,
                title = "Deep Reading",
                iconKey = HabitIconKey.READ.name,
                colorTone = HabitColorTone.ROSE.name,
                frequencyType = FrequencyType.WEEKLY.name,
                scheduledTimeMinutes = 21 * 60 + 15,
                daysOfWeekMask = HabitEntity.dayBit(DayOfWeek.MONDAY) or
                    HabitEntity.dayBit(DayOfWeek.WEDNESDAY) or
                    HabitEntity.dayBit(DayOfWeek.FRIDAY) or
                    HabitEntity.dayBit(DayOfWeek.SUNDAY),
                strictness = StrictnessTier.GENTLE.name,
                sortOrder = 4,
                routineRole = RoutineRole.GENERAL.name,
            ),
            HabitEntity(
                id = 6L,
                title = "Sleep Wind-Down",
                iconKey = HabitIconKey.SLEEP.name,
                colorTone = HabitColorTone.ROYAL_BLUE.name,
                frequencyType = FrequencyType.DAILY.name,
                scheduledTimeMinutes = 23 * 60 + 30,
                strictness = StrictnessTier.LOCKDOWN.name,
                sortOrder = 5,
                routineRole = RoutineRole.SLEEP.name,
            ),
        )

        val logs = ArrayList<HabitLogEntity>()
        val hydrationEvents = ArrayList<HydrationEventEntity>()
        val snoozeEvents = ArrayList<SnoozeEventEntity>()

        val wakeDriftPattern = listOf(0, 8, 12, 18, 4, 22, 6, 0, 14, 10, 5, 16, 0, 9)
        val wakeSnoozePattern = listOf(0, 0, 1, 1, 0, 2, 0, 0, 1, 0, 0, 1, 0, 0)
        val sleepDriftPattern = listOf(5, 18, 10, 25, -8, 35, 12, 0, 15, 42, -5, 14, 8, 20)
        val sleepSnoozePattern = listOf(0, 1, 0, 1, 0, 1, 0, 0, 0, 1, 0, 0, 0, 0)
        val glassCounts = listOf(8, 8, 7, 8, 6, 8, 8, 8, 7, 8, 8, 5, 8, 8)
        var logId = 1L
        var hEvId = 1L
        var sEvId = 1L

        val startDay = anchorDate.minusDays(34)
        var cursor = startDay
        var idx = 0
        while (!cursor.isAfter(anchorDate)) {
            val dk = cursor.toString()
            val wDrift = wakeDriftPattern[idx % wakeDriftPattern.size]
            val wSnooze = wakeSnoozePattern[idx % wakeSnoozePattern.size]
            val wActualMin = 7 * 60 + wDrift
            val wEpoch = epochAtMinute(cursor, wActualMin, zoneId)
            logs.add(
                HabitLogEntity(
                    id = logId++,
                    habitId = 1L,
                    dateKey = dk,
                    completedCount = 1,
                    isCompleted = true,
                    updatedAt = wEpoch,
                    scheduledMinuteOfDay = 7 * 60,
                    actualCompletedEpochMs = wEpoch,
                    snoozeCount = wSnooze,
                    driftMinutes = wDrift,
                ),
            )
            if (wSnooze > 0) {
                snoozeEvents.add(SnoozeEventEntity(sEvId++, 1L, dk, wSnooze, wEpoch - 600_000L))
            }

            // Hydration events evenly spaced from 07:35 with realistic variance
            val glasses = glassCounts[idx % glassCounts.size]
            val firstMin = 7 * 60 + 35 + (idx % 3) * 10
            val spacing = if (glasses > 1) (14 * 60 + 30) / (glasses - 1) else 90
            var lastEpoch = epochAtMinute(cursor, firstMin, zoneId)
            repeat(glasses) { g ->
                val jitter = ((g * 7 + idx * 3) % 19) - 9
                val evMin = (firstMin + g * spacing + jitter).coerceIn(420, 1410)
                val evEpoch = epochAtMinute(cursor, evMin, zoneId)
                lastEpoch = evEpoch
                hydrationEvents.add(
                    HydrationEventEntity(
                        id = hEvId++,
                        habitId = 2L,
                        dateKey = dk,
                        timestampEpochMs = evEpoch,
                        snoozeCount = 0,
                    ),
                )
            }
            logs.add(
                HabitLogEntity(
                    id = logId++,
                    habitId = 2L,
                    dateKey = dk,
                    completedCount = glasses,
                    isCompleted = glasses >= 8,
                    updatedAt = lastEpoch,
                    scheduledMinuteOfDay = 7 * 60 + 30,
                    actualCompletedEpochMs = lastEpoch,
                    snoozeCount = 0,
                    driftMinutes = null,
                ),
            )

            // Morning Mobility
            val mobilityDone = idx % 9 != 4
            if (mobilityDone) {
                val mEpoch = epochAtMinute(cursor, 7 * 60 + 50 + (idx % 12), zoneId)
                logs.add(
                    HabitLogEntity(
                        id = logId++,
                        habitId = 3L,
                        dateKey = dk,
                        completedCount = 1,
                        isCompleted = true,
                        updatedAt = mEpoch,
                        scheduledMinuteOfDay = 7 * 60 + 45,
                        actualCompletedEpochMs = mEpoch,
                        snoozeCount = 0,
                        driftMinutes = 5 + (idx % 12),
                    ),
                )
            }

            // Evening Dry Fruits
            val nutsDone = idx % 11 != 6
            if (nutsDone) {
                val nDrift = if (idx % 5 == 0) 20 else 4
                val nSnooze = if (idx % 5 == 0) 1 else 0
                val nEpoch = epochAtMinute(cursor, 19 * 60 + nDrift, zoneId)
                logs.add(
                    HabitLogEntity(
                        id = logId++,
                        habitId = 4L,
                        dateKey = dk,
                        completedCount = 1,
                        isCompleted = true,
                        updatedAt = nEpoch,
                        scheduledMinuteOfDay = 19 * 60,
                        actualCompletedEpochMs = nEpoch,
                        snoozeCount = nSnooze,
                        driftMinutes = nDrift,
                    ),
                )
                if (nSnooze > 0) {
                    snoozeEvents.add(SnoozeEventEntity(sEvId++, 4L, dk, nSnooze, nEpoch - 600_000L))
                }
            }

            // Deep Reading (scheduled Mon/Wed/Fri/Sun)
            val readingHabit = habits[4]
            if (readingHabit.isScheduledForDate(cursor) && idx % 6 != 3) {
                val rEpoch = epochAtMinute(cursor, 21 * 60 + 20 + (idx % 15), zoneId)
                logs.add(
                    HabitLogEntity(
                        id = logId++,
                        habitId = 5L,
                        dateKey = dk,
                        completedCount = 1,
                        isCompleted = true,
                        updatedAt = rEpoch,
                        scheduledMinuteOfDay = 21 * 60 + 15,
                        actualCompletedEpochMs = rEpoch,
                        snoozeCount = 0,
                        driftMinutes = 5 + (idx % 15),
                    ),
                )
            }

            // Sleep Wind-Down (supports post-midnight drift cleanly!)
            val sDrift = sleepDriftPattern[idx % sleepDriftPattern.size]
            val sSnooze = sleepSnoozePattern[idx % sleepSnoozePattern.size]
            val rawSleepMin = 23 * 60 + 30 + sDrift
            val sleepDate = if (rawSleepMin >= 1440) cursor.plusDays(1) else cursor
            val sleepMin = ReportAggregator.normalizeMinuteOfDay(rawSleepMin)
            val sEpoch = epochAtMinute(sleepDate, sleepMin, zoneId)
            logs.add(
                HabitLogEntity(
                    id = logId++,
                    habitId = 6L,
                    dateKey = dk,
                    completedCount = 1,
                    isCompleted = true,
                    updatedAt = sEpoch,
                    scheduledMinuteOfDay = 23 * 60 + 30,
                    actualCompletedEpochMs = sEpoch,
                    snoozeCount = sSnooze,
                    driftMinutes = sDrift,
                ),
            )
            if (sSnooze > 0) {
                snoozeEvents.add(SnoozeEventEntity(sEvId++, 6L, dk, sSnooze, sEpoch - 600_000L))
            }

            cursor = cursor.plusDays(1)
            idx++
        }

        return ReportAggregator.buildReport(
            period = period,
            anchorDate = anchorDate,
            today = anchorDate,
            habits = habits,
            logs = logs,
            hydrationEvents = hydrationEvents,
            snoozeEvents = snoozeEvents,
            currentStreakDays = 12,
            zoneId = zoneId,
        ).copy(isDemo = true)
    }

    private fun epochAtMinute(date: LocalDate, minuteOfDay: Int, zoneId: ZoneId): Long {
        val norm = ReportAggregator.normalizeMinuteOfDay(minuteOfDay)
        return date.atTime(norm / 60, norm % 60).atZone(zoneId).toInstant().toEpochMilli()
    }
}
