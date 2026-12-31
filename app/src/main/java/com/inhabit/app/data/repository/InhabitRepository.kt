package com.inhabit.app.data.repository

import androidx.compose.runtime.Immutable
import com.inhabit.app.core.alarm.HabitLinkValidator
import com.inhabit.app.data.local.InhabitDao
import com.inhabit.app.data.local.FrozenReminderDao
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.HydrationEventEntity
import com.inhabit.app.data.local.QuietWindowDao
import com.inhabit.app.data.local.RoutineRole
import com.inhabit.app.data.local.ShieldRuleDao
import com.inhabit.app.data.local.SnoozeEventEntity
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.local.entity.FrozenReminderEntity
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.local.entity.ShieldRuleEntity
import com.inhabit.app.data.local.entity.ShieldRuleType
import com.inhabit.app.core.reports.ReportAggregator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class HabitWithLog(
    val habit: HabitEntity,
    val completedCount: Int,
    val isCompleted: Boolean,
)

class InhabitRepository(
    private val dao: InhabitDao,
    private val shieldDao: ShieldRuleDao,
    private val frozenDao: FrozenReminderDao? = null,
    private val quietWindowDao: QuietWindowDao? = null,
) {

    fun observeAllHabits(): Flow<List<HabitEntity>> = dao.observeAllHabits()

    suspend fun getAllHabitsOnce(): List<HabitEntity> = dao.getAllHabitsOnce()

    fun observeAllLogs(): Flow<List<HabitLogEntity>> = dao.observeAllLogs()

    suspend fun getAllLogsOnce(): List<HabitLogEntity> = dao.getAllLogsOnce()

    fun observeAllHydrationEvents(): Flow<List<HydrationEventEntity>> = dao.observeAllHydrationEvents()

    fun observeAllSnoozeEvents(): Flow<List<SnoozeEventEntity>> = dao.observeAllSnoozeEvents()

    suspend fun getHabitById(habitId: Long): HabitEntity? = dao.getHabitById(habitId)

    suspend fun getTodayLog(habitId: Long, date: LocalDate = LocalDate.now()): HabitLogEntity? =
        dao.getLogForHabitDate(habitId, date.toString())

    suspend fun recordHabitSnooze(
        habitId: Long,
        date: LocalDate = LocalDate.now(),
        snoozedEpochMs: Long = System.currentTimeMillis(),
    ): Int {
        if (habitId <= 0L) return 0
        val dateKey = date.toString()
        val existingSnooze = dao.getSnoozeEventForHabitDate(habitId, dateKey)
        val newCount = (existingSnooze?.count ?: 0) + 1
        dao.upsertSnoozeEvent(
            SnoozeEventEntity(
                id = existingSnooze?.id ?: 0L,
                habitId = habitId,
                dateKey = dateKey,
                count = newCount,
                lastSnoozedEpochMs = snoozedEpochMs,
            ),
        )
        val existingLog = dao.getLogForHabitDate(habitId, dateKey)
        if (existingLog != null) {
            dao.upsertLog(existingLog.copy(snoozeCount = newCount))
        }
        return newCount
    }

    suspend fun markHabitCompletedForToday(
        habit: HabitEntity,
        date: LocalDate = LocalDate.now(),
        completionEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        val dateKey = date.toString()
        val existing = dao.getLogForHabitDate(habit.id, dateKey)
        val target = habit.targetCount.coerceAtLeast(1)
        val snoozeCount = maxOf(
            existing?.snoozeCount ?: 0,
            dao.getSnoozeEventForHabitDate(habit.id, dateKey)?.count ?: 0,
        )
        val isInterval = habit.resolvedFrequency() == FrequencyType.INTERVAL
        val scheduledMin = if (isInterval) habit.startTimeMinutes else habit.scheduledTimeMinutes
        val actualMin = Instant.ofEpochMilli(completionEpochMs).atZone(zoneId).let { it.hour * 60 + it.minute }
        val drift = if (isInterval) null else ReportAggregator.computeSignedDriftMinutes(scheduledMin, actualMin)
        dao.upsertLog(
            HabitLogEntity(
                id = existing?.id ?: 0L,
                habitId = habit.id,
                dateKey = dateKey,
                completedCount = maxOf(existing?.completedCount ?: 0, target),
                isCompleted = true,
                updatedAt = completionEpochMs,
                scheduledMinuteOfDay = scheduledMin,
                actualCompletedEpochMs = completionEpochMs,
                snoozeCount = snoozeCount,
                driftMinutes = drift,
            ),
        )
    }

    fun observeTodayHabits(date: LocalDate = LocalDate.now()): Flow<List<HabitWithLog>> {
        val dateKey = date.toString()
        return combine(
            dao.observeActiveHabits(),
            dao.observeLogsForDate(dateKey),
        ) { habits, logs ->
            val logMap = logs.associateBy { it.habitId }
            habits
                .filter { it.isScheduledForDate(date) }
                .map { habit ->
                    val log = logMap[habit.id]
                    val count = log?.completedCount ?: 0
                    val done = log?.isCompleted ?: (count >= habit.targetCount && habit.targetCount > 0)
                    HabitWithLog(
                        habit = habit,
                        completedCount = count,
                        isCompleted = done,
                    )
                }
        }
    }

    fun observeShields(): Flow<List<ShieldRuleEntity>> = shieldDao.observeAllRules()

    fun observeActiveShields(): Flow<List<ShieldRuleEntity>> = shieldDao.observeActiveRules()

    suspend fun getShieldById(ruleId: Long): ShieldRuleEntity? = shieldDao.getRuleById(ruleId)

    suspend fun incrementIntervalHabit(
        habit: HabitEntity,
        delta: Int = 1,
        date: LocalDate = LocalDate.now(),
        eventEpochMs: Long = System.currentTimeMillis(),
    ): Pair<Int, Int> {
        val dateKey = date.toString()
        val existing = dao.getLogForHabitDate(habit.id, dateKey)
        val previousCount = existing?.completedCount ?: 0
        val newCount = (previousCount + delta).coerceAtLeast(0)
        val completed = newCount >= habit.targetCount.coerceAtLeast(1)
        val snoozeCount = maxOf(
            existing?.snoozeCount ?: 0,
            dao.getSnoozeEventForHabitDate(habit.id, dateKey)?.count ?: 0,
        )
        if (delta > 0) {
            repeat(delta) {
                dao.insertHydrationEvent(
                    HydrationEventEntity(
                        habitId = habit.id,
                        dateKey = dateKey,
                        timestampEpochMs = eventEpochMs,
                        snoozeCount = snoozeCount,
                    ),
                )
            }
        } else if (delta < 0) {
            repeat((-delta).coerceAtMost(previousCount)) {
                dao.deleteLatestHydrationEvent(habit.id, dateKey)
            }
        }
        val latestEpoch = if (newCount == 0) {
            0L
        } else if (delta > 0) {
            eventEpochMs
        } else {
            existing?.actualCompletedEpochMs ?: eventEpochMs
        }
        dao.upsertLog(
            HabitLogEntity(
                id = existing?.id ?: 0L,
                habitId = habit.id,
                dateKey = dateKey,
                completedCount = newCount,
                isCompleted = completed,
                updatedAt = eventEpochMs,
                scheduledMinuteOfDay = habit.startTimeMinutes,
                actualCompletedEpochMs = latestEpoch,
                snoozeCount = if (newCount == 0) 0 else snoozeCount,
                driftMinutes = null,
            ),
        )
        return previousCount to newCount
    }

    suspend fun toggleHabitCompletion(
        habit: HabitEntity,
        date: LocalDate = LocalDate.now(),
        completionEpochMs: Long = System.currentTimeMillis(),
    ): Boolean {
        val dateKey = date.toString()
        val existing = dao.getLogForHabitDate(habit.id, dateKey)
        val wasCompleted = existing?.isCompleted ?: false
        val nowCompleted = !wasCompleted
        if (nowCompleted) {
            markHabitCompletedForToday(habit, date = date, completionEpochMs = completionEpochMs)
        } else {
            setHabitLogState(
                habitId = habit.id,
                completedCount = 0,
                isCompleted = false,
                date = date,
                resetTelemetryOnUncomplete = true,
            )
        }
        return nowCompleted
    }

    suspend fun setHabitLogState(
        habitId: Long,
        completedCount: Int,
        isCompleted: Boolean,
        date: LocalDate = LocalDate.now(),
        resetTelemetryOnUncomplete: Boolean = false,
    ) {
        val dateKey = date.toString()
        val existing = dao.getLogForHabitDate(habitId, dateKey)
        val safeCount = completedCount.coerceAtLeast(0)
        val clearing = resetTelemetryOnUncomplete && !isCompleted && safeCount == 0
        if (clearing) {
            dao.deleteHydrationEventsForHabitDate(habitId, dateKey)
            dao.deleteSnoozeEventForHabitDate(habitId, dateKey)
        }
        dao.upsertLog(
            HabitLogEntity(
                id = existing?.id ?: 0L,
                habitId = habitId,
                dateKey = dateKey,
                completedCount = safeCount,
                isCompleted = isCompleted,
                updatedAt = System.currentTimeMillis(),
                scheduledMinuteOfDay = if (clearing) null else existing?.scheduledMinuteOfDay,
                actualCompletedEpochMs = if (clearing) 0L else (existing?.actualCompletedEpochMs ?: 0L),
                snoozeCount = if (clearing) 0 else (existing?.snoozeCount ?: 0),
                driftMinutes = if (clearing) null else existing?.driftMinutes,
            ),
        )
    }

    suspend fun getChildrenLinkedTo(parentHabitId: Long): List<HabitEntity> =
        if (parentHabitId <= 0L) emptyList() else dao.getChildrenLinkedTo(parentHabitId)

    suspend fun updateNextScheduledEpochMs(habitId: Long, nextEpochMs: Long) {
        if (habitId <= 0L) return
        dao.updateNextScheduledEpochMs(habitId, nextEpochMs.coerceAtLeast(0L))
    }

    suspend fun detachAndGetChildren(parentHabitId: Long): List<HabitEntity> {
        if (parentHabitId <= 0L) return emptyList()
        val children = dao.getChildrenLinkedTo(parentHabitId)
        if (children.isNotEmpty()) {
            dao.clearParentLinkForChildren(parentHabitId)
        }
        return children.map { it.copy(linkedParentHabitId = null) }
    }

    suspend fun saveHabit(habit: HabitEntity): Long {
        val allHabits = dao.getAllHabitsOnce()
        val sanitizedParentId = habit.linkedParentHabitId?.takeIf { candidate ->
            HabitLinkValidator.isValidParentLink(
                habitId = habit.id,
                candidateParentId = candidate,
                allHabits = allHabits,
            )
        }
        val normalized = habit.copy(
            linkedParentHabitId = sanitizedParentId,
            linkedDelayMinutes = HabitLinkValidator.normalizeDelayMinutes(habit.linkedDelayMinutes),
        )
        return if (normalized.id == 0L) {
            dao.insertHabit(normalized)
        } else {
            dao.updateHabit(normalized)
            normalized.id
        }
    }

    /**
     * Creates or updates the primary Hydration INTERVAL habit without duplicating rows
     * if the user replays the guided tutorial from Settings.
     */
    suspend fun upsertOnboardingHydrationHabit(
        startTimeMinutes: Int,
        endTimeMinutes: Int,
        intervalMinutes: Int,
        targetCount: Int,
        glassSizeMl: Int,
        strictness: StrictnessTier,
    ): HabitEntity {
        val allHabits = dao.getAllHabitsOnce()
        val existing = allHabits.firstOrNull {
            it.resolvedFrequency() == FrequencyType.INTERVAL &&
                (it.resolvedIconKey() == HabitIconKey.WATER ||
                    it.title.equals("Hydration", ignoreCase = true))
        }
        val entity = HabitEntity(
            id = existing?.id ?: 0L,
            title = existing?.title?.takeIf { it.isNotBlank() } ?: "Hydration",
            subtitle = "$glassSizeMl ml per glass across waking hours",
            iconKey = HabitIconKey.WATER.name,
            colorTone = existing?.colorTone ?: HabitColorTone.PLUM.name,
            frequencyType = FrequencyType.INTERVAL.name,
            startTimeMinutes = startTimeMinutes,
            endTimeMinutes = endTimeMinutes,
            intervalMinutes = intervalMinutes,
            targetCount = targetCount.coerceAtLeast(1),
            scheduledTimeMinutes = startTimeMinutes,
            daysOfWeekMask = HabitEntity.ALL_DAYS_MASK,
            strictness = strictness.name,
            isActive = true,
            sortOrder = existing?.sortOrder ?: 0,
            linkedParentHabitId = existing?.linkedParentHabitId,
            linkedDelayMinutes = existing?.linkedDelayMinutes ?: 10,
            linkedFallbackToStartTime = existing?.linkedFallbackToStartTime ?: true,
            nextScheduledEpochMs = existing?.nextScheduledEpochMs ?: 0L,
            routineRole = RoutineRole.HYDRATION.name,
        )
        val savedId = saveHabit(entity)
        return entity.copy(id = savedId)
    }

    suspend fun setHabitActive(habitId: Long, isActive: Boolean) {
        dao.setHabitActive(habitId, isActive)
        if (!isActive) {
            dao.updateNextScheduledEpochMs(habitId, 0L)
            dao.clearParentLinkForChildren(habitId)
            frozenDao?.deleteByHabitId(habitId)
        }
    }

    suspend fun deleteHabit(habitId: Long) {
        dao.clearParentLinkForChildren(habitId)
        dao.deleteHabitById(habitId)
        frozenDao?.deleteByHabitId(habitId)
    }

    suspend fun persistHabitOrder(orderedHabitIds: List<Long>) {
        orderedHabitIds.forEachIndexed { index, habitId ->
            dao.updateHabitSortOrder(habitId, index)
        }
    }

    suspend fun seedStarterRoutineIfEmpty(): Boolean {
        if (dao.getHabitCount() > 0) return false
        dao.insertHabits(
            listOf(
                HabitEntity(
                    title = "Hydration",
                    subtitle = "300 ml per glass across waking hours",
                    iconKey = HabitIconKey.WATER.name,
                    colorTone = HabitColorTone.PLUM.name,
                    frequencyType = FrequencyType.INTERVAL.name,
                    startTimeMinutes = 8 * 60,
                    endTimeMinutes = 24 * 60,
                    intervalMinutes = 90,
                    targetCount = 8,
                    scheduledTimeMinutes = 8 * 60,
                    daysOfWeekMask = HabitEntity.ALL_DAYS_MASK,
                    strictness = StrictnessTier.GENTLE.name,
                    isActive = true,
                    sortOrder = 0,
                    routineRole = RoutineRole.HYDRATION.name,
                ),
                HabitEntity(
                    title = "Evening Dry Fruits",
                    subtitle = "Almonds, walnuts, and soaked raisins",
                    iconKey = HabitIconKey.NUTRITION.name,
                    colorTone = HabitColorTone.BRONZE.name,
                    frequencyType = FrequencyType.DAILY.name,
                    scheduledTimeMinutes = 19 * 60 + 30,
                    targetCount = 1,
                    daysOfWeekMask = HabitEntity.ALL_DAYS_MASK,
                    strictness = StrictnessTier.ALARM.name,
                    isActive = true,
                    sortOrder = 1,
                ),
                HabitEntity(
                    title = "Friday Content Session",
                    subtitle = "90 min deep focus and publishing block",
                    iconKey = HabitIconKey.FOCUS.name,
                    colorTone = HabitColorTone.TEAL.name,
                    frequencyType = FrequencyType.WEEKLY.name,
                    scheduledTimeMinutes = 18 * 60,
                    daysOfWeekMask = HabitEntity.dayBit(DayOfWeek.FRIDAY),
                    targetCount = 1,
                    strictness = StrictnessTier.LOCKDOWN.name,
                    isActive = true,
                    sortOrder = 2,
                ),
            ),
        )
        return true
    }

    suspend fun seedStarterShieldsIfEmpty(): Boolean {
        if (shieldDao.getRuleCount() > 0) return false
        val firstHabit = dao.getActiveHabitsOnce().firstOrNull()
        shieldDao.insertAll(
            listOf(
                ShieldRuleEntity(
                    title = "Night Wind-Down",
                    ruleType = ShieldRuleType.SCHEDULED,
                    blockedPackagesCsv = "",
                    startTimeMinutes = 23 * 60 + 30,
                    endTimeMinutes = 7 * 60,
                    daysOfWeekMask = HabitEntity.ALL_DAYS_MASK,
                    isActive = false,
                ),
                ShieldRuleEntity(
                    title = "Evening Earn Unlock",
                    ruleType = ShieldRuleType.HABIT_GATED,
                    blockedPackagesCsv = "",
                    startTimeMinutes = 18 * 60,
                    endTimeMinutes = 23 * 60,
                    daysOfWeekMask = HabitEntity.ALL_DAYS_MASK,
                    linkedHabitId = firstHabit?.id,
                    isActive = false,
                ),
            ),
        )
        return true
    }

    suspend fun saveShield(shield: ShieldRuleEntity): Long = shieldDao.upsert(shield)

    suspend fun setShieldActive(shieldId: Long, isActive: Boolean) {
        shieldDao.updateActive(shieldId, isActive)
    }

    suspend fun deleteShield(shieldId: Long) {
        shieldDao.delete(shieldId)
    }

    suspend fun grantShieldGracePass(
        ruleId: Long,
        nowMillis: Long = System.currentTimeMillis(),
        dateKey: String = LocalDate.now().toString(),
    ): Boolean {
        val rule = shieldDao.getRuleById(ruleId) ?: return false
        val usedToday = rule.usedGracePassesToday(dateKey)
        if (usedToday >= ShieldRuleEntity.MAX_DAILY_GRACE_PASSES) return false
        val untilEpochMs = nowMillis + 5 * 60_000L
        shieldDao.grantGracePass(
            ruleId = ruleId,
            untilEpochMs = untilEpochMs,
            usedToday = usedToday + 1,
            dateKey = dateKey,
        )
        return true
    }

    suspend fun resetAllGracePasses() {
        shieldDao.resetAllGracePasses()
    }

    suspend fun resetLogsForDate(date: LocalDate = LocalDate.now()) {
        val dateKey = date.toString()
        dao.deleteLogsForDate(dateKey)
        dao.deleteHydrationEventsForDate(dateKey)
        dao.deleteSnoozeEventsForDate(dateKey)
    }

    suspend fun setHydrationDoubleGoal(
        date: LocalDate = LocalDate.now(),
        unitMl: Int = 300,
    ): HabitEntity {
        val activeHabits = dao.getActiveHabitsOnce()
        val hydration = activeHabits.firstOrNull {
            it.resolvedFrequency() == FrequencyType.INTERVAL
        } ?: upsertOnboardingHydrationHabit(
            startTimeMinutes = 8 * 60,
            endTimeMinutes = 24 * 60,
            glassSizeMl = unitMl,
            targetCount = 8,
            intervalMinutes = 90,
            strictness = StrictnessTier.GENTLE,
        )
        val doubleCount = hydration.targetCount.coerceAtLeast(1) * 2
        setHabitLogState(
            habitId = hydration.id,
            completedCount = doubleCount,
            isCompleted = true,
            date = date,
        )
        return hydration
    }

    suspend fun simulateSevenDayStreak(today: LocalDate = LocalDate.now()): HabitEntity {
        if (dao.getHabitCount() == 0) {
            seedStarterRoutineIfEmpty()
        }
        val active = dao.getActiveHabitsOnce().ifEmpty { dao.getAllHabitsOnce() }
        val targetHabit = active.firstOrNull { it.resolvedFrequency() == FrequencyType.DAILY }
            ?: active.firstOrNull()
            ?: upsertOnboardingHydrationHabit(
                startTimeMinutes = 8 * 60,
                endTimeMinutes = 24 * 60,
                glassSizeMl = 300,
                targetCount = 8,
                intervalMinutes = 90,
                strictness = StrictnessTier.GENTLE,
            )
        val targetCount = targetHabit.targetCount.coerceAtLeast(1)
        for (daysBack in 0L..6L) {
            val date = today.minusDays(daysBack)
            if (targetHabit.isScheduledForDate(date)) {
                setHabitLogState(
                    habitId = targetHabit.id,
                    completedCount = targetCount,
                    isCompleted = true,
                    date = date,
                )
            }
        }
        return targetHabit
    }

    fun observeFrozenReminders(): Flow<List<FrozenReminderEntity>> =
        frozenDao?.observeAll() ?: flowOf(emptyList())

    suspend fun getFrozenRemindersOnce(): List<FrozenReminderEntity> =
        frozenDao?.getAllOnce().orEmpty()

    suspend fun getFrozenReminderCount(): Int =
        frozenDao?.countOnce() ?: 0

    suspend fun enqueueFrozenReminder(entry: FrozenReminderEntity) {
        frozenDao?.upsert(entry)
    }

    suspend fun removeFrozenReminder(habitId: Long) {
        frozenDao?.deleteByHabitId(habitId)
    }

    suspend fun clearAllFrozenReminders() {
        frozenDao?.clearAll()
    }

    fun observeQuietWindows(): Flow<List<QuietWindowEntity>> =
        quietWindowDao?.observeAll() ?: flowOf(emptyList())

    suspend fun getAllQuietWindowsOnce(): List<QuietWindowEntity> =
        quietWindowDao?.getAllOnce().orEmpty()

    suspend fun getEnabledQuietWindowsOnce(): List<QuietWindowEntity> =
        quietWindowDao?.getAllEnabled().orEmpty()

    suspend fun saveQuietWindow(window: QuietWindowEntity): Long {
        val targetDao = quietWindowDao ?: return 0L
        return targetDao.upsert(window)
    }

    suspend fun setQuietWindowEnabled(windowId: Long, enabled: Boolean) {
        quietWindowDao?.setEnabled(windowId, enabled)
    }

    suspend fun persistQuietWindowOrder(orderedWindowIds: List<Long>) {
        val targetDao = quietWindowDao ?: return
        orderedWindowIds.forEachIndexed { index, windowId ->
            targetDao.updateSortOrder(windowId, index)
        }
    }

    suspend fun deleteQuietWindow(windowId: Long) {
        quietWindowDao?.deleteById(windowId)
    }

    suspend fun deleteTestQuietWindows() {
        quietWindowDao?.deleteTestWindows()
    }

    suspend fun clearAllDatabaseData() {
        dao.deleteAllHydrationEvents()
        dao.deleteAllSnoozeEvents()
        dao.deleteAllLogs()
        dao.deleteAllHabits()
        shieldDao.deleteAllRules()
        frozenDao?.clearAll()
        quietWindowDao?.let { qDao ->
            qDao.deleteAllWindows()
            qDao.insertAll(QuietWindowEntity.defaultSeeds())
        }
    }
}
