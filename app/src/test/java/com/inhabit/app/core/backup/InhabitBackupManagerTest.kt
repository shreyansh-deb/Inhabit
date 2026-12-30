package com.inhabit.app.core.backup

import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.HydrationEventEntity
import com.inhabit.app.data.local.SnoozeEventEntity
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.local.entity.ShieldRuleEntity
import com.inhabit.app.data.local.entity.ShieldRuleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InhabitBackupManagerTest {

    @Test
    fun roundTripSerializationPreservesAllFieldsAndEscapes() {
        val payload = InhabitBackupPayload(
            schemaVersion = InhabitBackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 1_798_500_000_000L,
            habits = listOf(
                HabitEntity(
                    id = 1L,
                    title = "Morning \"Deep\" Hydration",
                    subtitle = "Line 1\nLine 2 \\ calm",
                    iconKey = "WATER",
                    colorTone = "ROYAL_BLUE",
                    frequencyType = "INTERVAL",
                    startTimeMinutes = 480,
                    endTimeMinutes = 1380,
                    intervalMinutes = 90,
                    targetCount = 8,
                    scheduledTimeMinutes = 480,
                    daysOfWeekMask = 127,
                    strictness = "GENTLE",
                    isActive = true,
                    sortOrder = 2,
                    linkedParentHabitId = null,
                    linkedDelayMinutes = 15,
                    linkedFallbackToStartTime = true,
                    nextScheduledEpochMs = 1_798_501_000_000L,
                    routineRole = "HYDRATION",
                ),
                HabitEntity(
                    id = 2L,
                    title = "Stretch",
                    subtitle = "Linked to water",
                    iconKey = "MOVEMENT",
                    colorTone = "TEAL",
                    frequencyType = "DAILY",
                    scheduledTimeMinutes = 510,
                    daysOfWeekMask = 31,
                    strictness = "LOCKDOWN",
                    isActive = true,
                    sortOrder = 1,
                    linkedParentHabitId = 1L,
                    linkedDelayMinutes = 10,
                    linkedFallbackToStartTime = false,
                    routineRole = "GENERAL",
                ),
            ),
            habitLogs = listOf(
                HabitLogEntity(
                    id = 10L,
                    habitId = 2L,
                    dateKey = "2026-12-29",
                    completedCount = 1,
                    isCompleted = true,
                    updatedAt = 1_798_490_000_000L,
                    scheduledMinuteOfDay = 510,
                    actualCompletedEpochMs = 1_798_490_120_000L,
                    snoozeCount = 1,
                    driftMinutes = 12,
                ),
            ),
            hydrationEvents = listOf(
                HydrationEventEntity(
                    id = 20L,
                    habitId = 1L,
                    dateKey = "2026-12-29",
                    timestampEpochMs = 1_798_480_000_000L,
                    snoozeCount = 0,
                ),
            ),
            snoozeEvents = listOf(
                SnoozeEventEntity(
                    id = 30L,
                    habitId = 2L,
                    dateKey = "2026-12-29",
                    count = 2,
                    lastSnoozedEpochMs = 1_798_490_050_000L,
                ),
            ),
            quietWindows = listOf(
                QuietWindowEntity(
                    id = 40L,
                    name = "Sleep",
                    iconKey = QuietWindowEntity.ICON_BEDTIME,
                    startMinuteOfDay = 1410,
                    endMinuteOfDay = 420,
                    daysOfWeekMask = 127,
                    afterWindowPolicy = "DROP",
                    isEnabled = true,
                    sortOrder = 0,
                ),
            ),
            focusShields = listOf(
                ShieldRuleEntity(
                    id = 50L,
                    title = "Social Cap",
                    ruleType = ShieldRuleType.DAILY_LIMIT,
                    blockedPackagesCsv = "com.example.social,com.example.video",
                    startTimeMinutes = 540,
                    endTimeMinutes = 1320,
                    daysOfWeekMask = 127,
                    dailyLimitMinutes = 30,
                    linkedHabitId = 2L,
                    isActive = true,
                    gracePassUntilEpochMs = 0L,
                    gracePassesUsedToday = 1,
                    gracePassDateKey = "2026-12-29",
                ),
            ),
            preferences = BackupPreferencesSnapshot(
                themeMode = "DUSK",
                accentPalette = "FOREST",
                useDynamicColor = false,
                appFont = "OUTFIT",
                glassStyle = "LIQUID_GLASS",
                dockStyle = "PILL",
                dockScale = 0.95f,
                fontScale = 1.05f,
                soundEnabled = true,
                soundVolume = 0.65f,
                soundProfile = "WOOD",
                hapticsEnabled = true,
                respectRingerMode = true,
                performanceMode = "AUTO",
                disableAnimations = false,
                hydrationUnitMl = 250,
                manualPausePolicy = "HOLD_AND_RESUME",
                autoUpdateNotificationsEnabled = false,
            ),
        )

        val json = InhabitBackupManager.serializeToJson(payload)
        val parsed = InhabitBackupManager.parseAndValidate(json)
        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success

        assertEquals(2, success.summary.habitCount)
        assertEquals(1, success.summary.logDayCount)
        assertEquals(1, success.summary.quietWindowCount)
        assertEquals(1, success.summary.shieldCount)
        assertEquals(1, success.summary.hydrationEventCount)

        assertEquals("Morning \"Deep\" Hydration", success.payload.habits[0].title)
        assertEquals("Line 1\nLine 2 \\ calm", success.payload.habits[0].subtitle)
        assertEquals(2, success.payload.habits[0].sortOrder)
        assertEquals(null, success.payload.habits[0].linkedParentHabitId)
        assertEquals(1L, success.payload.habits[1].linkedParentHabitId)
        assertEquals(false, success.payload.habits[1].linkedFallbackToStartTime)
        assertEquals(12, success.payload.habitLogs[0].driftMinutes)
        assertEquals(2, success.payload.snoozeEvents[0].count)
        assertEquals("DROP", success.payload.quietWindows[0].afterWindowPolicy)
        assertEquals(ShieldRuleType.DAILY_LIMIT, success.payload.focusShields[0].ruleType)
        assertEquals(2L, success.payload.focusShields[0].linkedHabitId)
        assertEquals("OUTFIT", success.payload.preferences.appFont)
        assertEquals(250, success.payload.preferences.hydrationUnitMl)
    }

    @Test
    fun parseRejectsMalformedAndEmptyJson() {
        assertTrue(InhabitBackupManager.parseAndValidate("") is BackupParseResult.Error)
        assertTrue(InhabitBackupManager.parseAndValidate("{not valid json") is BackupParseResult.Error)
        assertTrue(InhabitBackupManager.parseAndValidate("[]") is BackupParseResult.Error)
        assertTrue(InhabitBackupManager.parseAndValidate("""{"schemaVersion":1}""") is BackupParseResult.Error)
    }

    @Test
    fun parseRejectsUnsupportedSchemaVersion() {
        val futureJson = """{"schemaVersion":99,"habits":[]}"""
        val result = InhabitBackupManager.parseAndValidate(futureJson)
        assertTrue(result is BackupParseResult.Error)
        assertTrue((result as BackupParseResult.Error).message.contains("99"))
    }
}
