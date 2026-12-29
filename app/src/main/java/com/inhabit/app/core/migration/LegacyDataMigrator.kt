package com.inhabit.app.core.migration

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.inhabit.app.core.reports.ReportAggregator
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.InhabitDatabase
import com.inhabit.app.data.local.entity.FrozenReminderEntity
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.local.entity.ShieldRuleEntity
import com.inhabit.app.data.local.entity.ShieldRuleType
import com.inhabit.app.data.preferences.UserPreferencesRepository
import com.inhabit.app.feature.widget.HydrationGlanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId

/**
 * One-time signature-protected IPC importer transferring all rooms, logs, shields,
 * quiet windows, frozen reminders, and DataStore preferences from the legacy companion build.
 */
object LegacyDataMigrator {

    private const val TAG = "LegacyMigration"
    private const val PROVIDER_URI = "content://com.cadence.routine.migration/export"

    suspend fun migrateIfNeeded(
        context: Context,
        database: InhabitDatabase,
        prefsRepo: UserPreferencesRepository,
    ): Boolean = withContext(Dispatchers.IO) {
        if (prefsRepo.isLegacyMigrationCompleted()) {
            return@withContext false
        }

        val jsonText = runCatching {
            context.contentResolver.openInputStream(Uri.parse(PROVIDER_URI))?.use { stream ->
                stream.bufferedReader(StandardCharsets.UTF_8).readText()
            }
        }.getOrNull() ?: return@withContext false

        return@withContext runCatching {
            val root = JSONObject(jsonText)
            val tables = root.optJSONObject("tables") ?: JSONObject()
            val inhabitDao = database.inhabitDao()
            val shieldDao = database.shieldRuleDao()
            val frozenDao = database.frozenReminderDao()
            val quietDao = database.quietWindowDao()

            val habitsJson = tables.optJSONArray("habits") ?: JSONArray()
            val logsJson = tables.optJSONArray("habit_logs") ?: JSONArray()
            val shieldsJson = tables.optJSONArray("shield_rules") ?: JSONArray()
            val frozenJson = tables.optJSONArray("frozen_reminders") ?: JSONArray()
            val quietJson = tables.optJSONArray("quiet_windows") ?: JSONArray()

            val importedHabits = ArrayList<HabitEntity>(habitsJson.length())
            for (i in 0 until habitsJson.length()) {
                val o = habitsJson.optJSONObject(i) ?: continue
                val title = o.optString("title")
                val iconKey = o.optString("iconKey", "FOCUS")
                val freq = o.optString("frequencyType", "DAILY")
                val parentId = if (o.isNull("linkedParentHabitId")) null else o.optLong("linkedParentHabitId").takeIf { it > 0L }
                importedHabits.add(
                    HabitEntity(
                        id = o.optLong("id", 0L),
                        title = title,
                        subtitle = o.optString("subtitle", ""),
                        iconKey = iconKey,
                        colorTone = o.optString("colorTone", "ROYAL_BLUE"),
                        frequencyType = freq,
                        startTimeMinutes = o.optInt("startTimeMinutes", 8 * 60),
                        endTimeMinutes = o.optInt("endTimeMinutes", 24 * 60),
                        intervalMinutes = o.optInt("intervalMinutes", 90),
                        targetCount = o.optInt("targetCount", 1).coerceAtLeast(1),
                        scheduledTimeMinutes = o.optInt("scheduledTimeMinutes", 9 * 60),
                        daysOfWeekMask = o.optInt("daysOfWeekMask", HabitEntity.ALL_DAYS_MASK),
                        strictness = o.optString("strictness", "GENTLE"),
                        isActive = o.optInt("isActive", 1) != 0,
                        sortOrder = o.optInt("sortOrder", i),
                        linkedParentHabitId = parentId,
                        linkedDelayMinutes = o.optInt("linkedDelayMinutes", 10),
                        linkedFallbackToStartTime = o.optInt("linkedFallbackToStartTime", 1) != 0,
                        nextScheduledEpochMs = o.optLong("nextScheduledEpochMs", 0L),
                        routineRole = HabitEntity.inferRoutineRole(title, iconKey, freq).name,
                    ),
                )
            }

            if (importedHabits.isNotEmpty()) {
                inhabitDao.deleteAllHydrationEvents()
                inhabitDao.deleteAllSnoozeEvents()
                inhabitDao.deleteAllLogs()
                inhabitDao.deleteAllHabits()
                inhabitDao.insertHabits(importedHabits)
            }

            val habitById = importedHabits.associateBy { it.id }
            val zoneId = ZoneId.systemDefault()
            var logsImported = 0
            for (i in 0 until logsJson.length()) {
                val o = logsJson.optJSONObject(i) ?: continue
                val habitId = o.optLong("habitId", -1L)
                if (habitId !in habitById) continue
                val habit = habitById.getValue(habitId)
                val isCompleted = o.optInt("isCompleted", 0) != 0
                val updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                val isInterval = habit.resolvedFrequency() == FrequencyType.INTERVAL
                val schedMin = if (isInterval) habit.startTimeMinutes else habit.scheduledTimeMinutes
                val actEpoch = if (isCompleted) updatedAt else 0L
                val drift = if (!isInterval && isCompleted && actEpoch > 0L) {
                    val zdt = Instant.ofEpochMilli(actEpoch).atZone(zoneId)
                    ReportAggregator.computeSignedDriftMinutes(schedMin, zdt.hour * 60 + zdt.minute)
                } else {
                    null
                }
                inhabitDao.upsertLog(
                    HabitLogEntity(
                        id = o.optLong("id", 0L),
                        habitId = habitId,
                        dateKey = o.optString("dateKey"),
                        completedCount = o.optInt("completedCount", 0),
                        isCompleted = isCompleted,
                        updatedAt = updatedAt,
                        scheduledMinuteOfDay = if (isCompleted) schedMin else null,
                        actualCompletedEpochMs = actEpoch,
                        snoozeCount = 0,
                        driftMinutes = drift,
                    ),
                )
                logsImported++
            }

            val importedShields = ArrayList<ShieldRuleEntity>(shieldsJson.length())
            for (i in 0 until shieldsJson.length()) {
                val o = shieldsJson.optJSONObject(i) ?: continue
                val ruleType = runCatching {
                    ShieldRuleType.valueOf(o.optString("ruleType", ShieldRuleType.SCHEDULED.name))
                }.getOrDefault(ShieldRuleType.SCHEDULED)
                val linkedId = if (o.isNull("linkedHabitId")) null else o.optLong("linkedHabitId").takeIf { it > 0L && it in habitById }
                importedShields.add(
                    ShieldRuleEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", "Focus Shield"),
                        ruleType = ruleType,
                        blockedPackagesCsv = o.optString("blockedPackagesCsv", ""),
                        startTimeMinutes = o.optInt("startTimeMinutes", 0),
                        endTimeMinutes = o.optInt("endTimeMinutes", 0),
                        daysOfWeekMask = o.optInt("daysOfWeekMask", HabitEntity.ALL_DAYS_MASK),
                        dailyLimitMinutes = o.optInt("dailyLimitMinutes", 45),
                        linkedHabitId = linkedId,
                        isActive = o.optInt("isActive", 0) != 0,
                        gracePassUntilEpochMs = o.optLong("gracePassUntilEpochMs", 0L),
                        gracePassesUsedToday = o.optInt("gracePassesUsedToday", 0),
                        gracePassDateKey = o.optString("gracePassDateKey", ""),
                    ),
                )
            }
            if (importedShields.isNotEmpty()) {
                shieldDao.deleteAllRules()
                shieldDao.insertAll(importedShields)
            }

            var frozenImported = 0
            if (frozenJson.length() > 0) {
                frozenDao.clearAll()
                for (i in 0 until frozenJson.length()) {
                    val o = frozenJson.optJSONObject(i) ?: continue
                    frozenDao.upsert(
                        FrozenReminderEntity(
                            habitId = o.optLong("habitId"),
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle"),
                            colorTone = o.optString("colorTone", "ROYAL_BLUE"),
                            strictness = o.optString("strictness", "GENTLE"),
                            frequencyType = o.optString("frequencyType", "DAILY"),
                            queuedAtEpochMs = o.optLong("queuedAtEpochMs", 0L),
                            dateKey = o.optString("dateKey"),
                            isTestTrigger = o.optInt("isTestTrigger", 0) != 0,
                        ),
                    )
                    frozenImported++
                }
            }

            val importedQuiet = ArrayList<QuietWindowEntity>(quietJson.length())
            for (i in 0 until quietJson.length()) {
                val o = quietJson.optJSONObject(i) ?: continue
                importedQuiet.add(
                    QuietWindowEntity(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", "Quiet Window"),
                        iconKey = o.optString("iconKey", "bedtime"),
                        startMinuteOfDay = o.optInt("startMinuteOfDay", 0),
                        endMinuteOfDay = o.optInt("endMinuteOfDay", 0),
                        daysOfWeekMask = o.optInt("daysOfWeekMask", 127),
                        afterWindowPolicy = o.optString("afterWindowPolicy", "DROP"),
                        isEnabled = o.optInt("isEnabled", 0) != 0,
                    ),
                )
            }
            if (importedQuiet.isNotEmpty()) {
                quietDao.deleteAllWindows()
                quietDao.insertAll(importedQuiet)
            }

            val pbBase64 = root.optString("datastore_pb_base64", "")
            val prefsImported = if (pbBase64.isNotBlank()) {
                val rawBytes = Base64.decode(pbBase64, Base64.DEFAULT)
                val decoded = decodePreferencesProto(rawBytes)
                prefsRepo.applyLegacyPreferencesMap(
                    strings = decoded.strings,
                    booleans = decoded.booleans,
                    ints = decoded.ints,
                    longs = decoded.longs,
                    floats = decoded.floats,
                    stringSets = decoded.stringSets,
                )
            } else {
                prefsRepo.markLegacyMigrationCompleted()
                0
            }

            runCatching { HydrationGlanceWidget.refreshAll(context.applicationContext) }
            Log.i(
                TAG,
                "MIGRATION_DONE db=${root.optString("db_name")} v=${root.optInt("db_version")} habits=${importedHabits.size} logs=$logsImported shields=${importedShields.size} frozen=$frozenImported quiet=${importedQuiet.size} prefs=$prefsImported",
            )
            true
        }.onFailure { err ->
            Log.e(TAG, "Migration failed", err)
        }.getOrDefault(false)
    }

    private data class DecodedPrefs(
        val strings: MutableMap<String, String> = mutableMapOf(),
        val booleans: MutableMap<String, Boolean> = mutableMapOf(),
        val ints: MutableMap<String, Int> = mutableMapOf(),
        val longs: MutableMap<String, Long> = mutableMapOf(),
        val floats: MutableMap<String, Float> = mutableMapOf(),
        val stringSets: MutableMap<String, Set<String>> = mutableMapOf(),
    )

    private fun decodePreferencesProto(bytes: ByteArray): DecodedPrefs {
        val out = DecodedPrefs()
        val r = WireReader(bytes, 0, bytes.size)
        while (!r.eof()) {
            val tag = r.readVarint().toInt()
            val field = tag ushr 3
            val wire = tag and 0x07
            if (field == 1 && wire == 2) {
                val entryBytes = r.readBytes()
                parseEntry(entryBytes, out)
            } else {
                r.skip(wire)
            }
        }
        return out
    }

    private fun parseEntry(bytes: ByteArray, out: DecodedPrefs) {
        val r = WireReader(bytes, 0, bytes.size)
        var key = ""
        var valueBytes: ByteArray? = null
        while (!r.eof()) {
            val tag = r.readVarint().toInt()
            val field = tag ushr 3
            val wire = tag and 0x07
            when {
                field == 1 && wire == 2 -> key = String(r.readBytes(), StandardCharsets.UTF_8)
                field == 2 && wire == 2 -> valueBytes = r.readBytes()
                else -> r.skip(wire)
            }
        }
        val vb = valueBytes ?: return
        if (key.isEmpty()) return
        val vr = WireReader(vb, 0, vb.size)
        while (!vr.eof()) {
            val tag = vr.readVarint().toInt()
            val field = tag ushr 3
            val wire = tag and 0x07
            when {
                field == 1 && wire == 0 -> out.booleans[key] = vr.readVarint() != 0L
                field == 2 && wire == 5 -> out.floats[key] = vr.readFixed32Float()
                field == 3 && wire == 0 -> out.ints[key] = vr.readVarint().toInt()
                field == 4 && wire == 0 -> out.longs[key] = vr.readVarint()
                field == 5 && wire == 2 -> out.strings[key] = String(vr.readBytes(), StandardCharsets.UTF_8)
                field == 6 && wire == 2 -> out.stringSets[key] = parseStringSet(vr.readBytes())
                else -> vr.skip(wire)
            }
        }
    }

    private fun parseStringSet(bytes: ByteArray): Set<String> {
        val result = LinkedHashSet<String>()
        val r = WireReader(bytes, 0, bytes.size)
        while (!r.eof()) {
            val tag = r.readVarint().toInt()
            val field = tag ushr 3
            val wire = tag and 0x07
            if (field == 1 && wire == 2) {
                result.add(String(r.readBytes(), StandardCharsets.UTF_8))
            } else {
                r.skip(wire)
            }
        }
        return result
    }

    private class WireReader(
        private val buf: ByteArray,
        private var pos: Int,
        private val end: Int,
    ) {
        fun eof(): Boolean = pos >= end

        fun readVarint(): Long {
            var shift = 0
            var res = 0L
            while (pos < end && shift < 64) {
                val b = buf[pos++].toInt() and 0xFF
                res = res or ((b and 0x7F).toLong() shl shift)
                if ((b and 0x80) == 0) return res
                shift += 7
            }
            return res
        }

        fun readBytes(): ByteArray {
            val len = readVarint().toInt().coerceAtLeast(0)
            val safeEnd = (pos + len).coerceAtMost(end)
            val slice = buf.copyOfRange(pos, safeEnd)
            pos = safeEnd
            return slice
        }

        fun readFixed32Float(): Float {
            if (pos + 4 > end) {
                pos = end
                return 0f
            }
            val value = ByteBuffer.wrap(buf, pos, 4).order(ByteOrder.LITTLE_ENDIAN).float
            pos += 4
            return value
        }

        fun skip(wire: Int) {
            when (wire) {
                0 -> readVarint()
                1 -> pos = (pos + 8).coerceAtMost(end)
                2 -> readBytes()
                5 -> pos = (pos + 4).coerceAtMost(end)
                else -> pos = end
            }
        }
    }
}
