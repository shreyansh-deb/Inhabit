package com.inhabit.app

import com.inhabit.app.core.alarm.AlarmDispatchTarget
import com.inhabit.app.core.alarm.HabitAlarmScheduler
import com.inhabit.app.core.alarm.QuietWindowEvaluator
import com.inhabit.app.core.crash.InhabitCrashHandler
import com.inhabit.app.core.designsystem.motion.MotionMath
import com.inhabit.app.core.easteregg.EasterEggEngine
import com.inhabit.app.core.easteregg.PresencePosture
import com.inhabit.app.core.reports.ReportAggregator
import com.inhabit.app.core.reports.ReportPeriod
import com.inhabit.app.core.update.ReleaseHighlightsRegistry
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.preferences.PerformanceMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class FreshInstallAndCrashHardeningTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    private class ThrowingExactAlarmDispatchTarget : AlarmDispatchTarget {
        val fallbackCalls = mutableListOf<Triple<Long, Long, Boolean>>()

        override fun canScheduleExactAlarms(): Boolean = true

        override fun scheduleAlarmClock(
            habitId: Long,
            triggerAtMillis: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) {
            throw SecurityException("Caller does not hold SCHEDULE_EXACT_ALARM")
        }

        override fun scheduleExactIdle(
            habitId: Long,
            triggerAtMillis: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) {
            throw SecurityException("Caller does not hold SCHEDULE_EXACT_ALARM")
        }

        override fun scheduleFallbackIdle(
            habitId: Long,
            triggerAtMillis: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) {
            fallbackCalls += Triple(habitId, triggerAtMillis, isSnooze)
        }

        override fun cancelTrigger(
            habitId: Long,
            isTestTrigger: Boolean,
            isSnooze: Boolean,
        ) = Unit
    }

    @Test
    fun emptyDatabaseReportsAreSafeAcrossAllPeriods() {
        val today = LocalDate.of(2026, 12, 31)
        for (period in ReportPeriod.entries) {
            val report = ReportAggregator.buildReport(
                period = period,
                anchorDate = today,
                today = today,
                habits = emptyList(),
                logs = emptyList(),
                hydrationEvents = emptyList(),
                snoozeEvents = emptyList(),
                currentStreakDays = 0,
                zoneId = zone,
            )
            assertEquals(0, report.rhythmScore)
            assertEquals(0, report.completionRatePercent)
            assertEquals(0, report.hydrationLogged)
            assertEquals(0, report.hydrationTarget)
            assertNull(report.wakeDriftAvgMin)
            assertNull(report.sleepDriftAvgMin)
            assertNull(report.hydrationAvgGapMin)
            assertNull(report.mostConsistentHabit)
            assertNull(report.mostSnoozedHabit)
            assertFalse(report.hasHydrationConfigured)
            assertFalse(report.hasSleepOrWakeConfigured)
        }
    }

    @Test
    fun reportMathHandlesEmptyAndDegenerateInputsWithoutNaN() {
        assertNull(ReportAggregator.circularAverageMinutes(emptyList()))
        assertNotNull(ReportAggregator.circularAverageMinutes(listOf(0, 720)))
        assertNull(ReportAggregator.computeAverageIntervalMinutes(emptyList()))
        assertNull(ReportAggregator.computeAverageIntervalMinutes(listOf(1_000L)))
        assertEquals(0, ReportAggregator.computePacingScore(0, 0, ReportAggregator.computeHydrationBuckets(emptyList())))
        assertEquals(
            0,
            ReportAggregator.computeRhythmScore(
                completedTasks = 0,
                scheduledTasks = 0,
                hasSleepOrWakeConfigured = false,
                sleepWakeDriftValues = emptyList(),
                sleepWakeSnoozeTotal = 0,
                hasHydrationConfigured = false,
                hydrationScore = 0,
            ),
        )
    }

    @Test
    fun freshInstallEmptyPresenceAndQuietWindowAndMotionAreSafe() {
        val engine = EasterEggEngine(clockMs = { 1_700_000_000_000L })
        assertNull(
            engine.onEvaluateCleanSweep(
                dateKey = "2026-12-31",
                completedScheduledCount = 0,
                totalScheduledCount = 0,
                hydrationLogged = 0,
                hydrationTarget = 0,
                totalSnoozesToday = 0,
            ),
        )
        assertNull(engine.onPresencePoked(PresencePosture.RESTING))

        val quiet = QuietWindowEvaluator.evaluate(
            windows = emptyList(),
            manualPauseEnabled = false,
            manualPauseUntilEpochMs = 0L,
            manualPausePolicy = "DROP",
            nowEpochMs = 1_700_000_000_000L,
            zoneId = zone,
        )
        assertFalse(quiet.isActive)
        assertFalse(MotionMath.isReducedMotion(false, PerformanceMode.AUTO, Float.NaN))
        assertEquals(0f, MotionMath.velocityToTiltDegrees(Float.NaN, false), 0.001f)
        assertEquals(1f, MotionMath.safeSwitchStretch(Float.NaN, false), 0.001f)
        assertEquals(1f, MotionMath.safeSwitchSquashY(Float.POSITIVE_INFINITY, false), 0.001f)
    }

    @Test
    fun schedulerFallsBackToInexactIdleWhenExactAlarmThrowsSecurityException() = runTest {
        val dao = InMemoryInhabitDao()
        val nowMs = LocalDateTime.of(2026, 12, 31, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val target = ThrowingExactAlarmDispatchTarget()
        val scheduler = HabitAlarmScheduler(
            dao = dao,
            dispatchTarget = target,
            clockMillis = { nowMs },
            zoneIdProvider = { zone },
        )

        val gentleHabit = HabitEntity(
            id = 1L,
            title = "Hydration",
            frequencyType = FrequencyType.DAILY.name,
            scheduledTimeMinutes = 9 * 60,
            strictness = StrictnessTier.GENTLE.name,
            isActive = true,
        )
        val lockdownHabit = HabitEntity(
            id = 2L,
            title = "Wake Up",
            frequencyType = FrequencyType.DAILY.name,
            scheduledTimeMinutes = 10 * 60,
            strictness = StrictnessTier.LOCKDOWN.name,
            isActive = true,
        )
        dao.insertHabit(gentleHabit)
        dao.insertHabit(lockdownHabit)

        scheduler.scheduleHabit(gentleHabit)
        scheduler.scheduleHabit(lockdownHabit)

        assertEquals(2, target.fallbackCalls.size)
        assertEquals(1L, target.fallbackCalls[0].first)
        assertEquals(2L, target.fallbackCalls[1].first)
    }

    @Test
    fun crashHandlerWriteReadTruncateAndClearLifecycle() {
        val tempDir = Files.createTempDirectory("inhabit_crash_test").toFile()
        try {
            val file = File(tempDir, InhabitCrashHandler.CRASH_FILE_NAME)
            assertNull(InhabitCrashHandler.readCrashReport(file))

            val written = InhabitCrashHandler.writeCrashReport(
                file = file,
                throwable = IllegalStateException("Test failure detail"),
                threadName = "main",
                appVersionName = "1.4.1",
                appVersionCode = 7,
                androidRelease = "14",
                sdkInt = 34,
                manufacturer = "Motorola",
                model = "edge 50 neo",
                timestampMs = 1_700_000_000_000L,
            )
            assertTrue(written)

            val readBack = InhabitCrashHandler.readCrashReport(file)
            assertNotNull(readBack)
            assertTrue(readBack!!.contains("Inhabit crash report"))
            assertTrue(readBack.contains("v1.4.1 (7)"))
            assertTrue(readBack.contains("API 34"))
            assertTrue(readBack.contains("Motorola edge 50 neo"))
            assertTrue(readBack.contains("IllegalStateException: Test failure detail"))

            val huge = RuntimeException("x".repeat(25_000))
            assertTrue(
                InhabitCrashHandler.writeCrashReport(
                    file = file,
                    throwable = huge,
                    threadName = "worker-1",
                    appVersionName = "1.4.1",
                    appVersionCode = 7,
                    androidRelease = "15",
                    sdkInt = 35,
                    manufacturer = "Google",
                    model = "Pixel",
                ),
            )
            val truncated = InhabitCrashHandler.readCrashReport(file)!!
            assertTrue(truncated.contains("... (truncated)"))
            assertTrue(truncated.length < 16_100)

            assertTrue(InhabitCrashHandler.clearCrashReport(file))
            assertFalse(file.exists())
            assertNull(InhabitCrashHandler.readCrashReport(file))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun releaseHighlightsContainsVersion141() {
        val entry = ReleaseHighlightsRegistry.highlightsForVersion(7)
        assertEquals(7, entry.versionCode)
        assertEquals("1.4.1", entry.versionName)
        assertTrue(entry.items.isNotEmpty())
    }
}
