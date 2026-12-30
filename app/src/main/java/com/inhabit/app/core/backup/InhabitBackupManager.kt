package com.inhabit.app.core.backup

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.room.withTransaction
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.HydrationEventEntity
import com.inhabit.app.data.local.InhabitDatabase
import com.inhabit.app.data.local.SnoozeEventEntity
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.local.entity.ShieldRuleEntity
import com.inhabit.app.data.local.entity.ShieldRuleType
import com.inhabit.app.data.preferences.UserPreferences
import com.inhabit.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.time.LocalDate

@Immutable
data class BackupPreferencesSnapshot(
    val themeMode: String,
    val accentPalette: String,
    val useDynamicColor: Boolean,
    val appFont: String,
    val glassStyle: String,
    val dockStyle: String,
    val dockScale: Float,
    val fontScale: Float,
    val soundEnabled: Boolean,
    val soundVolume: Float,
    val soundProfile: String,
    val hapticsEnabled: Boolean,
    val respectRingerMode: Boolean,
    val performanceMode: String,
    val disableAnimations: Boolean,
    val hydrationUnitMl: Int,
    val manualPausePolicy: String,
    val autoUpdateNotificationsEnabled: Boolean,
) {
    companion object {
        fun from(prefs: UserPreferences): BackupPreferencesSnapshot = BackupPreferencesSnapshot(
            themeMode = prefs.themeMode.name,
            accentPalette = prefs.accentPalette.name,
            useDynamicColor = prefs.useDynamicColor,
            appFont = prefs.appFont.name,
            glassStyle = prefs.glassStyle.name,
            dockStyle = prefs.dockStyle.name,
            dockScale = prefs.dockScale,
            fontScale = prefs.fontScale,
            soundEnabled = prefs.soundEnabled,
            soundVolume = prefs.soundVolume,
            soundProfile = prefs.soundProfile.name,
            hapticsEnabled = prefs.hapticsEnabled,
            respectRingerMode = prefs.respectRingerMode,
            performanceMode = prefs.performanceMode.name,
            disableAnimations = prefs.disableAnimations,
            hydrationUnitMl = prefs.hydrationUnitMl,
            manualPausePolicy = prefs.manualPausePolicy,
            autoUpdateNotificationsEnabled = prefs.autoUpdateNotificationsEnabled,
        )
    }
}

@Immutable
data class InhabitBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val hydrationEvents: List<HydrationEventEntity>,
    val snoozeEvents: List<SnoozeEventEntity> = emptyList(),
    val quietWindows: List<QuietWindowEntity>,
    val focusShields: List<ShieldRuleEntity>,
    val preferences: BackupPreferencesSnapshot,
) {
    val distinctLogDays: Int get() = habitLogs.map { it.dateKey }.toSet().size

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Immutable
data class BackupSummary(
    val habitCount: Int,
    val logDayCount: Int,
    val quietWindowCount: Int,
    val shieldCount: Int,
    val hydrationEventCount: Int,
)

sealed interface BackupParseResult {
    data class Success(val payload: InhabitBackupPayload, val summary: BackupSummary) : BackupParseResult
    data class Error(val message: String) : BackupParseResult
}

/**
 * Pure-Kotlin offline JSON Backup & Restore engine using Storage Access Framework.
 * Zero extra storage permissions and zero `org.json` Android-stub coupling so unit tests
 * run cleanly on the standard JVM.
 */
object InhabitBackupManager {

    const val CURRENT_SCHEMA_VERSION = InhabitBackupPayload.CURRENT_SCHEMA_VERSION

    fun defaultBackupFileName(date: LocalDate = LocalDate.now()): String =
        "inhabit-backup-$date.json"

    fun serializeToJson(payload: InhabitBackupPayload): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        sb.append("  \"schemaVersion\": ").append(payload.schemaVersion).append(",\n")
        sb.append("  \"exportedAtEpochMs\": ").append(payload.exportedAtEpochMs).append(",\n")

        // habits
        sb.append("  \"habits\": [")
        payload.habits.forEachIndexed { i, h ->
            if (i > 0) sb.append(",")
            sb.append("\n    {")
            sb.append("\"id\":").append(h.id)
            sb.append(",\"title\":").append(q(h.title))
            sb.append(",\"subtitle\":").append(q(h.subtitle))
            sb.append(",\"iconKey\":").append(q(h.iconKey))
            sb.append(",\"colorTone\":").append(q(h.colorTone))
            sb.append(",\"frequencyType\":").append(q(h.frequencyType))
            sb.append(",\"startTimeMinutes\":").append(h.startTimeMinutes)
            sb.append(",\"endTimeMinutes\":").append(h.endTimeMinutes)
            sb.append(",\"intervalMinutes\":").append(h.intervalMinutes)
            sb.append(",\"targetCount\":").append(h.targetCount)
            sb.append(",\"scheduledTimeMinutes\":").append(h.scheduledTimeMinutes)
            sb.append(",\"daysOfWeekMask\":").append(h.daysOfWeekMask)
            sb.append(",\"strictness\":").append(q(h.strictness))
            sb.append(",\"isActive\":").append(h.isActive)
            sb.append(",\"sortOrder\":").append(h.sortOrder)
            sb.append(",\"linkedParentHabitId\":").append(h.linkedParentHabitId?.toString() ?: "null")
            sb.append(",\"linkedDelayMinutes\":").append(h.linkedDelayMinutes)
            sb.append(",\"linkedFallbackToStartTime\":").append(h.linkedFallbackToStartTime)
            sb.append(",\"nextScheduledEpochMs\":").append(h.nextScheduledEpochMs)
            sb.append(",\"routineRole\":").append(q(h.routineRole))
            sb.append("}")
        }
        sb.append(if (payload.habits.isEmpty()) "],\n" else "\n  ],\n")

        // habit_logs
        sb.append("  \"habit_logs\": [")
        payload.habitLogs.forEachIndexed { i, l ->
            if (i > 0) sb.append(",")
            sb.append("\n    {")
            sb.append("\"id\":").append(l.id)
            sb.append(",\"habitId\":").append(l.habitId)
            sb.append(",\"dateKey\":").append(q(l.dateKey))
            sb.append(",\"completedCount\":").append(l.completedCount)
            sb.append(",\"isCompleted\":").append(l.isCompleted)
            sb.append(",\"updatedAt\":").append(l.updatedAt)
            sb.append(",\"scheduledMinuteOfDay\":").append(l.scheduledMinuteOfDay?.toString() ?: "null")
            sb.append(",\"actualCompletedEpochMs\":").append(l.actualCompletedEpochMs)
            sb.append(",\"snoozeCount\":").append(l.snoozeCount)
            sb.append(",\"driftMinutes\":").append(l.driftMinutes?.toString() ?: "null")
            sb.append("}")
        }
        sb.append(if (payload.habitLogs.isEmpty()) "],\n" else "\n  ],\n")

        // hydration_events
        sb.append("  \"hydration_events\": [")
        payload.hydrationEvents.forEachIndexed { i, e ->
            if (i > 0) sb.append(",")
            sb.append("\n    {")
            sb.append("\"id\":").append(e.id)
            sb.append(",\"habitId\":").append(e.habitId)
            sb.append(",\"dateKey\":").append(q(e.dateKey))
            sb.append(",\"timestampEpochMs\":").append(e.timestampEpochMs)
            sb.append(",\"snoozeCount\":").append(e.snoozeCount)
            sb.append("}")
        }
        sb.append(if (payload.hydrationEvents.isEmpty()) "],\n" else "\n  ],\n")

        // snooze_events
        sb.append("  \"snooze_events\": [")
        payload.snoozeEvents.forEachIndexed { i, s ->
            if (i > 0) sb.append(",")
            sb.append("\n    {")
            sb.append("\"id\":").append(s.id)
            sb.append(",\"habitId\":").append(s.habitId)
            sb.append(",\"dateKey\":").append(q(s.dateKey))
            sb.append(",\"count\":").append(s.count)
            sb.append(",\"lastSnoozedEpochMs\":").append(s.lastSnoozedEpochMs)
            sb.append("}")
        }
        sb.append(if (payload.snoozeEvents.isEmpty()) "],\n" else "\n  ],\n")

        // quiet_windows
        sb.append("  \"quiet_windows\": [")
        payload.quietWindows.forEachIndexed { i, w ->
            if (i > 0) sb.append(",")
            sb.append("\n    {")
            sb.append("\"id\":").append(w.id)
            sb.append(",\"name\":").append(q(w.name))
            sb.append(",\"iconKey\":").append(q(w.iconKey))
            sb.append(",\"startMinuteOfDay\":").append(w.startMinuteOfDay)
            sb.append(",\"endMinuteOfDay\":").append(w.endMinuteOfDay)
            sb.append(",\"daysOfWeekMask\":").append(w.daysOfWeekMask)
            sb.append(",\"afterWindowPolicy\":").append(q(w.afterWindowPolicy))
            sb.append(",\"isEnabled\":").append(w.isEnabled)
            sb.append(",\"sortOrder\":").append(w.sortOrder)
            sb.append("}")
        }
        sb.append(if (payload.quietWindows.isEmpty()) "],\n" else "\n  ],\n")

        // focus_shields
        sb.append("  \"focus_shields\": [")
        payload.focusShields.forEachIndexed { i, r ->
            if (i > 0) sb.append(",")
            sb.append("\n    {")
            sb.append("\"id\":").append(r.id)
            sb.append(",\"title\":").append(q(r.title))
            sb.append(",\"ruleType\":").append(q(r.ruleType.name))
            sb.append(",\"blockedPackagesCsv\":").append(q(r.blockedPackagesCsv))
            sb.append(",\"startTimeMinutes\":").append(r.startTimeMinutes)
            sb.append(",\"endTimeMinutes\":").append(r.endTimeMinutes)
            sb.append(",\"daysOfWeekMask\":").append(r.daysOfWeekMask)
            sb.append(",\"dailyLimitMinutes\":").append(r.dailyLimitMinutes)
            sb.append(",\"linkedHabitId\":").append(r.linkedHabitId?.toString() ?: "null")
            sb.append(",\"isActive\":").append(r.isActive)
            sb.append(",\"gracePassUntilEpochMs\":").append(r.gracePassUntilEpochMs)
            sb.append(",\"gracePassesUsedToday\":").append(r.gracePassesUsedToday)
            sb.append(",\"gracePassDateKey\":").append(q(r.gracePassDateKey))
            sb.append("}")
        }
        sb.append(if (payload.focusShields.isEmpty()) "],\n" else "\n  ],\n")

        val p = payload.preferences
        sb.append("  \"preferences\": {\n")
        sb.append("    \"themeMode\": ").append(q(p.themeMode)).append(",\n")
        sb.append("    \"accentPalette\": ").append(q(p.accentPalette)).append(",\n")
        sb.append("    \"useDynamicColor\": ").append(p.useDynamicColor).append(",\n")
        sb.append("    \"appFont\": ").append(q(p.appFont)).append(",\n")
        sb.append("    \"glassStyle\": ").append(q(p.glassStyle)).append(",\n")
        sb.append("    \"dockStyle\": ").append(q(p.dockStyle)).append(",\n")
        sb.append("    \"dockScale\": ").append(p.dockScale).append(",\n")
        sb.append("    \"fontScale\": ").append(p.fontScale).append(",\n")
        sb.append("    \"soundEnabled\": ").append(p.soundEnabled).append(",\n")
        sb.append("    \"soundVolume\": ").append(p.soundVolume).append(",\n")
        sb.append("    \"soundProfile\": ").append(q(p.soundProfile)).append(",\n")
        sb.append("    \"hapticsEnabled\": ").append(p.hapticsEnabled).append(",\n")
        sb.append("    \"respectRingerMode\": ").append(p.respectRingerMode).append(",\n")
        sb.append("    \"performanceMode\": ").append(q(p.performanceMode)).append(",\n")
        sb.append("    \"disableAnimations\": ").append(p.disableAnimations).append(",\n")
        sb.append("    \"hydrationUnitMl\": ").append(p.hydrationUnitMl).append(",\n")
        sb.append("    \"manualPausePolicy\": ").append(q(p.manualPausePolicy)).append(",\n")
        sb.append("    \"autoUpdateNotificationsEnabled\": ").append(p.autoUpdateNotificationsEnabled).append("\n")
        sb.append("  }\n")
        sb.append("}\n")
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    fun parseAndValidate(jsonText: String): BackupParseResult {
        if (jsonText.isBlank()) {
            return BackupParseResult.Error("The selected file is empty.")
        }
        val root = runCatching { JsonReader(jsonText).parseValue() }.getOrElse {
            return BackupParseResult.Error("This file is not valid JSON.")
        } as? Map<String, Any?> ?: return BackupParseResult.Error("Backup file must be a JSON object.")

        val versionNum = (root["schemaVersion"] as? Number)?.toInt()
            ?: return BackupParseResult.Error("Missing backup schema version.")
        if (versionNum != CURRENT_SCHEMA_VERSION) {
            return BackupParseResult.Error("Unsupported backup version ($versionNum). Update Inhabit to restore it.")
        }

        val exportedAt = (root["exportedAtEpochMs"] as? Number)?.toLong() ?: 0L
        val habitsRaw = root["habits"] as? List<Any?>
            ?: return BackupParseResult.Error("Backup is missing the habits list.")

        return runCatching {
            val habits = habitsRaw.map { entry ->
                val m = entry as Map<String, Any?>
                HabitEntity(
                    id = m.reqLong("id"),
                    title = m.reqString("title"),
                    subtitle = m.optString("subtitle", ""),
                    iconKey = m.optString("iconKey", "WATER"),
                    colorTone = m.optString("colorTone", "PLUM"),
                    frequencyType = m.optString("frequencyType", "DAILY"),
                    startTimeMinutes = m.optInt("startTimeMinutes", 480),
                    endTimeMinutes = m.optInt("endTimeMinutes", 1440),
                    intervalMinutes = m.optInt("intervalMinutes", 90),
                    targetCount = m.optInt("targetCount", 1),
                    scheduledTimeMinutes = m.optInt("scheduledTimeMinutes", 480),
                    daysOfWeekMask = m.optInt("daysOfWeekMask", HabitEntity.ALL_DAYS_MASK),
                    strictness = m.optString("strictness", "GENTLE"),
                    isActive = m.optBool("isActive", true),
                    sortOrder = m.optInt("sortOrder", 0),
                    linkedParentHabitId = m.optLongOrNull("linkedParentHabitId"),
                    linkedDelayMinutes = m.optInt("linkedDelayMinutes", 10),
                    linkedFallbackToStartTime = m.optBool("linkedFallbackToStartTime", true),
                    nextScheduledEpochMs = m.optLong("nextScheduledEpochMs", 0L),
                    routineRole = m.optString("routineRole", "GENERAL"),
                )
            }

            val habitLogs = (root["habit_logs"] as? List<Any?>).orEmpty().map { entry ->
                val m = entry as Map<String, Any?>
                HabitLogEntity(
                    id = m.optLong("id", 0L),
                    habitId = m.reqLong("habitId"),
                    dateKey = m.reqString("dateKey"),
                    completedCount = m.optInt("completedCount", 0),
                    isCompleted = m.optBool("isCompleted", false),
                    updatedAt = m.optLong("updatedAt", 0L),
                    scheduledMinuteOfDay = m.optIntOrNull("scheduledMinuteOfDay"),
                    actualCompletedEpochMs = m.optLong("actualCompletedEpochMs", 0L),
                    snoozeCount = m.optInt("snoozeCount", 0),
                    driftMinutes = m.optIntOrNull("driftMinutes"),
                )
            }

            val hydrationEvents = (root["hydration_events"] as? List<Any?>).orEmpty().map { entry ->
                val m = entry as Map<String, Any?>
                HydrationEventEntity(
                    id = m.optLong("id", 0L),
                    habitId = m.reqLong("habitId"),
                    dateKey = m.reqString("dateKey"),
                    timestampEpochMs = m.optLong("timestampEpochMs", 0L),
                    snoozeCount = m.optInt("snoozeCount", 0),
                )
            }

            val snoozeEvents = (root["snooze_events"] as? List<Any?>).orEmpty().map { entry ->
                val m = entry as Map<String, Any?>
                SnoozeEventEntity(
                    id = m.optLong("id", 0L),
                    habitId = m.reqLong("habitId"),
                    dateKey = m.reqString("dateKey"),
                    count = m.optInt("count", 0),
                    lastSnoozedEpochMs = m.optLong("lastSnoozedEpochMs", 0L),
                )
            }

            val quietWindows = (root["quiet_windows"] as? List<Any?>).orEmpty().map { entry ->
                val m = entry as Map<String, Any?>
                QuietWindowEntity(
                    id = m.optLong("id", 0L),
                    name = m.reqString("name"),
                    iconKey = m.optString("iconKey", QuietWindowEntity.ICON_BEDTIME),
                    startMinuteOfDay = m.optInt("startMinuteOfDay", 1410),
                    endMinuteOfDay = m.optInt("endMinuteOfDay", 420),
                    daysOfWeekMask = m.optInt("daysOfWeekMask", HabitEntity.ALL_DAYS_MASK),
                    afterWindowPolicy = m.optString("afterWindowPolicy", "DROP"),
                    isEnabled = m.optBool("isEnabled", false),
                    sortOrder = m.optInt("sortOrder", 0),
                )
            }

            val focusShields = (root["focus_shields"] as? List<Any?>).orEmpty().map { entry ->
                val m = entry as Map<String, Any?>
                val typeRaw = m.optString("ruleType", ShieldRuleType.SCHEDULED.name)
                val type = runCatching { ShieldRuleType.valueOf(typeRaw) }.getOrDefault(ShieldRuleType.SCHEDULED)
                ShieldRuleEntity(
                    id = m.optLong("id", 0L),
                    title = m.reqString("title"),
                    ruleType = type,
                    blockedPackagesCsv = m.optString("blockedPackagesCsv", ""),
                    startTimeMinutes = m.optInt("startTimeMinutes", 1410),
                    endTimeMinutes = m.optInt("endTimeMinutes", 420),
                    daysOfWeekMask = m.optInt("daysOfWeekMask", HabitEntity.ALL_DAYS_MASK),
                    dailyLimitMinutes = m.optInt("dailyLimitMinutes", 45),
                    linkedHabitId = m.optLongOrNull("linkedHabitId"),
                    isActive = m.optBool("isActive", true),
                    gracePassUntilEpochMs = m.optLong("gracePassUntilEpochMs", 0L),
                    gracePassesUsedToday = m.optInt("gracePassesUsedToday", 0),
                    gracePassDateKey = m.optString("gracePassDateKey", ""),
                )
            }

            val pm = (root["preferences"] as? Map<String, Any?>).orEmpty()
            val prefs = BackupPreferencesSnapshot(
                themeMode = pm.optString("themeMode", "OLED"),
                accentPalette = pm.optString("accentPalette", "IRIS"),
                useDynamicColor = pm.optBool("useDynamicColor", false),
                appFont = pm.optString("appFont", "PLUS_JAKARTA"),
                glassStyle = pm.optString("glassStyle", "TRANSLUCENT"),
                dockStyle = pm.optString("dockStyle", "PILL"),
                dockScale = pm.optFloat("dockScale", 1.0f),
                fontScale = pm.optFloat("fontScale", 1.0f),
                soundEnabled = pm.optBool("soundEnabled", true),
                soundVolume = pm.optFloat("soundVolume", 0.70f),
                soundProfile = pm.optString("soundProfile", "DROPLET"),
                hapticsEnabled = pm.optBool("hapticsEnabled", true),
                respectRingerMode = pm.optBool("respectRingerMode", true),
                performanceMode = pm.optString("performanceMode", "AUTO"),
                disableAnimations = pm.optBool("disableAnimations", false),
                hydrationUnitMl = pm.optInt("hydrationUnitMl", 300),
                manualPausePolicy = pm.optString("manualPausePolicy", "DROP"),
                autoUpdateNotificationsEnabled = pm.optBool("autoUpdateNotificationsEnabled", true),
            )

            val payload = InhabitBackupPayload(
                schemaVersion = versionNum,
                exportedAtEpochMs = exportedAt,
                habits = habits,
                habitLogs = habitLogs,
                hydrationEvents = hydrationEvents,
                snoozeEvents = snoozeEvents,
                quietWindows = quietWindows,
                focusShields = focusShields,
                preferences = prefs,
            )
            val summary = BackupSummary(
                habitCount = habits.size,
                logDayCount = payload.distinctLogDays,
                quietWindowCount = quietWindows.size,
                shieldCount = focusShields.size,
                hydrationEventCount = hydrationEvents.size,
            )
            BackupParseResult.Success(payload, summary)
        }.getOrElse {
            BackupParseResult.Error("Backup contents are malformed or incomplete.")
        }
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        database: InhabitDatabase,
        currentPreferences: UserPreferences,
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val inhabitDao = database.inhabitDao()
            val shieldDao = database.shieldRuleDao()
            val quietDao = database.quietWindowDao()

            val payload = InhabitBackupPayload(
                habits = inhabitDao.getAllHabitsOnce(),
                habitLogs = inhabitDao.getAllLogsOnce(),
                hydrationEvents = inhabitDao.getHydrationEventsInRangeOnce("0000-01-01", "9999-12-31"),
                snoozeEvents = inhabitDao.getAllSnoozeEventsOnce(),
                quietWindows = quietDao.getAllOnce(),
                focusShields = shieldDao.getAllRulesOnce(),
                preferences = BackupPreferencesSnapshot.from(currentPreferences),
            )
            val json = serializeToJson(payload)
            val os = context.contentResolver.openOutputStream(uri)
                ?: error("Could not open destination file.")
            os.use { stream ->
                OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                    writer.write(json)
                    writer.flush()
                }
            }
            BackupSummary(
                habitCount = payload.habits.size,
                logDayCount = payload.distinctLogDays,
                quietWindowCount = payload.quietWindows.size,
                shieldCount = payload.focusShields.size,
                hydrationEventCount = payload.hydrationEvents.size,
            )
        }
    }

    suspend fun readAndValidateFromUri(
        context: Context,
        uri: Uri,
    ): BackupParseResult = withContext(Dispatchers.IO) {
        val text = runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupParseResult.Error("Could not open the selected file.")
            input.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            }
        }.getOrElse {
            return@withContext BackupParseResult.Error("Unable to read the selected file.")
        }
        parseAndValidate(text)
    }

    suspend fun restoreAtomically(
        database: InhabitDatabase,
        payload: InhabitBackupPayload,
        prefsRepo: UserPreferencesRepository,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val inhabitDao = database.inhabitDao()
            val shieldDao = database.shieldRuleDao()
            val quietDao = database.quietWindowDao()

            inhabitDao.deleteAllHydrationEvents()
            inhabitDao.deleteAllSnoozeEvents()
            inhabitDao.deleteAllLogs()
            shieldDao.deleteAllRules()
            inhabitDao.deleteAllHabits()
            quietDao.deleteAllWindows()

            if (payload.habits.isNotEmpty()) {
                inhabitDao.insertHabits(payload.habits)
            }
            val validHabitIds = payload.habits.map { it.id }.toSet()
            payload.habitLogs.filter { it.habitId in validHabitIds }.forEach { inhabitDao.upsertLog(it) }
            payload.hydrationEvents.filter { it.habitId in validHabitIds }.forEach { inhabitDao.insertHydrationEvent(it) }
            payload.snoozeEvents.filter { it.habitId in validHabitIds }.forEach { inhabitDao.upsertSnoozeEvent(it) }
            if (payload.quietWindows.isNotEmpty()) {
                quietDao.insertAll(payload.quietWindows)
            }
            if (payload.focusShields.isNotEmpty()) {
                shieldDao.insertAll(payload.focusShields)
            }
        }

        val p = payload.preferences
        prefsRepo.applyLegacyPreferencesMap(
            strings = mapOf(
                "theme_mode" to p.themeMode,
                "accent_palette" to p.accentPalette,
                "app_font" to p.appFont,
                "glass_style" to p.glassStyle,
                "dock_style" to p.dockStyle,
                "sound_profile" to p.soundProfile,
                "performance_mode" to p.performanceMode,
                "manual_pause_policy" to p.manualPausePolicy,
            ),
            booleans = mapOf(
                "use_dynamic_color" to p.useDynamicColor,
                "sound_enabled" to p.soundEnabled,
                "haptics_enabled" to p.hapticsEnabled,
                "respect_ringer_mode" to p.respectRingerMode,
                "disable_animations" to p.disableAnimations,
                "auto_update_notifications_enabled" to p.autoUpdateNotificationsEnabled,
            ),
            ints = mapOf(
                "hydration_unit_ml" to p.hydrationUnitMl,
            ),
            longs = emptyMap(),
            floats = mapOf(
                "dock_scale" to p.dockScale,
                "font_scale" to p.fontScale,
                "sound_volume" to p.soundVolume,
            ),
            stringSets = emptyMap(),
        )
    }

    private fun q(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (ch < ' ') {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun Map<String, Any?>.reqLong(key: String): Long =
        (this[key] as? Number)?.toLong() ?: error("Missing $key")

    private fun Map<String, Any?>.reqString(key: String): String =
        (this[key] as? String) ?: error("Missing $key")

    private fun Map<String, Any?>.optString(key: String, default: String): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.optInt(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.optIntOrNull(key: String): Int? =
        (this[key] as? Number)?.toInt()

    private fun Map<String, Any?>.optLong(key: String, default: Long): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any?>.optLongOrNull(key: String): Long? =
        (this[key] as? Number)?.toLong()

    private fun Map<String, Any?>.optFloat(key: String, default: Float): Float =
        (this[key] as? Number)?.toFloat() ?: default

    private fun Map<String, Any?>.optBool(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private class JsonReader(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= input.length) error("Unexpected EOF")
            return when (input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '${input[pos]}' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // {
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWs()
                if (pos >= input.length) error("Unterminated object")
                when (input[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> error("Expected , or } at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // [
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWs()
                if (pos >= input.length) error("Unterminated array")
                when (input[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> error("Expected , or ] at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) error("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) error("Bad unicode escape")
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("Bad escape \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (input[pos] == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun parseLiteral(lit: String, value: Any?): Any? {
            if (!input.startsWith(lit, pos)) error("Expected $lit at $pos")
            pos += lit.length
            return value
        }

        private fun expect(c: Char) {
            if (pos >= input.length || input[pos] != c) error("Expected '$c' at $pos")
            pos++
        }

        private fun skipWs() {
            while (pos < input.length && input[pos] <= ' ') pos++
        }
    }
}
