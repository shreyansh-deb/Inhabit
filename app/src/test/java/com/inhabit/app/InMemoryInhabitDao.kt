package com.inhabit.app

import com.inhabit.app.data.local.InhabitDao
import com.inhabit.app.data.local.FrozenReminderDao
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.HydrationEventEntity
import com.inhabit.app.data.local.QuietWindowDao
import com.inhabit.app.data.local.ShieldRuleDao
import com.inhabit.app.data.local.SnoozeEventEntity
import com.inhabit.app.data.local.entity.FrozenReminderEntity
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.local.entity.ShieldRuleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Pure JVM in-memory [InhabitDao] implementing Room-equivalent Flow emissions,
 * auto-increment IDs, unique `(habitId, dateKey)` upserts, and cascade log cleanup.
 */
class InMemoryInhabitDao : InhabitDao {

    private var nextHabitId = 1L
    private var nextLogId = 1L
    private var nextHydrationEventId = 1L
    private var nextSnoozeEventId = 1L

    private val habitsFlow = MutableStateFlow<List<HabitEntity>>(emptyList())
    private val logsFlow = MutableStateFlow<List<HabitLogEntity>>(emptyList())
    private val hydrationEventsFlow = MutableStateFlow<List<HydrationEventEntity>>(emptyList())
    private val snoozeEventsFlow = MutableStateFlow<List<SnoozeEventEntity>>(emptyList())

    override fun observeAllHabits(): Flow<List<HabitEntity>> =
        habitsFlow.map { list -> list.sortedWith(compareBy<HabitEntity> { it.sortOrder }.thenBy { it.id }) }

    override suspend fun getAllHabitsOnce(): List<HabitEntity> =
        habitsFlow.value.sortedWith(compareBy<HabitEntity> { it.sortOrder }.thenBy { it.id })

    override fun observeActiveHabits(): Flow<List<HabitEntity>> =
        observeAllHabits().map { list -> list.filter { it.isActive } }

    override suspend fun getActiveHabitsOnce(): List<HabitEntity> =
        getAllHabitsOnce().filter { it.isActive }

    override suspend fun getHabitCount(): Int = habitsFlow.value.size

    override suspend fun getHabitById(id: Long): HabitEntity? =
        habitsFlow.value.firstOrNull { it.id == id }

    override suspend fun insertHabit(habit: HabitEntity): Long {
        val assignedId = if (habit.id == 0L) nextHabitId++ else {
            nextHabitId = maxOf(nextHabitId, habit.id + 1)
            habit.id
        }
        val persisted = habit.copy(id = assignedId)
        habitsFlow.value = habitsFlow.value.filterNot { it.id == assignedId } + persisted
        return assignedId
    }

    override suspend fun insertHabits(habits: List<HabitEntity>) {
        for (h in habits) {
            insertHabit(h)
        }
    }

    override suspend fun updateHabit(habit: HabitEntity) {
        habitsFlow.value = habitsFlow.value.map { existing ->
            if (existing.id == habit.id) habit else existing
        }
    }

    override suspend fun setHabitActive(habitId: Long, isActive: Boolean) {
        habitsFlow.value = habitsFlow.value.map { existing ->
            if (existing.id == habitId) existing.copy(isActive = isActive) else existing
        }
    }

    override suspend fun updateNextScheduledEpochMs(habitId: Long, nextEpochMs: Long) {
        habitsFlow.value = habitsFlow.value.map { existing ->
            if (existing.id == habitId) existing.copy(nextScheduledEpochMs = nextEpochMs) else existing
        }
    }

    override suspend fun getChildrenLinkedTo(parentHabitId: Long): List<HabitEntity> =
        habitsFlow.value
            .filter { it.linkedParentHabitId == parentHabitId }
            .sortedWith(compareBy<HabitEntity> { it.sortOrder }.thenBy { it.id })

    override suspend fun clearParentLinkForChildren(parentHabitId: Long) {
        habitsFlow.value = habitsFlow.value.map { existing ->
            if (existing.linkedParentHabitId == parentHabitId) {
                existing.copy(linkedParentHabitId = null)
            } else {
                existing
            }
        }
    }

    override suspend fun updateHabitSortOrder(habitId: Long, sortOrder: Int) {
        habitsFlow.value = habitsFlow.value.map { existing ->
            if (existing.id == habitId) existing.copy(sortOrder = sortOrder) else existing
        }
    }

    override suspend fun deleteHabitById(habitId: Long) {
        habitsFlow.value = habitsFlow.value.filterNot { it.id == habitId }
        logsFlow.value = logsFlow.value.filterNot { it.habitId == habitId }
        hydrationEventsFlow.value = hydrationEventsFlow.value.filterNot { it.habitId == habitId }
        snoozeEventsFlow.value = snoozeEventsFlow.value.filterNot { it.habitId == habitId }
    }

    override fun observeAllLogs(): Flow<List<HabitLogEntity>> =
        logsFlow.map { list -> list.sortedByDescending { it.dateKey } }

    override suspend fun getAllLogsOnce(): List<HabitLogEntity> =
        logsFlow.value.sortedByDescending { it.dateKey }

    override fun observeLogsForDate(dateKey: String): Flow<List<HabitLogEntity>> =
        logsFlow.map { list -> list.filter { it.dateKey == dateKey } }

    override suspend fun getLogsForDateOnce(dateKey: String): List<HabitLogEntity> =
        logsFlow.value.filter { it.dateKey == dateKey }

    override suspend fun getLogForHabitDate(habitId: Long, dateKey: String): HabitLogEntity? =
        logsFlow.value.firstOrNull { it.habitId == habitId && it.dateKey == dateKey }

    override suspend fun upsertLog(log: HabitLogEntity): Long {
        val existing = logsFlow.value.firstOrNull {
            it.habitId == log.habitId && it.dateKey == log.dateKey
        }
        val assignedId = when {
            log.id > 0L -> log.id
            existing != null -> existing.id
            else -> nextLogId++
        }
        val persisted = log.copy(id = assignedId)
        logsFlow.value = logsFlow.value.filterNot {
            it.id == assignedId || (it.habitId == log.habitId && it.dateKey == log.dateKey)
        } + persisted
        return assignedId
    }

    override suspend fun deleteLogsForDate(dateKey: String) {
        logsFlow.value = logsFlow.value.filterNot { it.dateKey == dateKey }
    }

    override suspend fun deleteAllLogs() {
        logsFlow.value = emptyList()
    }

    override suspend fun deleteAllHabits() {
        habitsFlow.value = emptyList()
        logsFlow.value = emptyList()
        hydrationEventsFlow.value = emptyList()
        snoozeEventsFlow.value = emptyList()
    }

    override fun observeAllHydrationEvents(): Flow<List<HydrationEventEntity>> =
        hydrationEventsFlow.map { list -> list.sortedBy { it.timestampEpochMs } }

    override suspend fun getHydrationEventsForDateOnce(dateKey: String): List<HydrationEventEntity> =
        hydrationEventsFlow.value.filter { it.dateKey == dateKey }.sortedBy { it.timestampEpochMs }

    override suspend fun getHydrationEventsInRangeOnce(
        startDateKey: String,
        endDateKey: String,
    ): List<HydrationEventEntity> =
        hydrationEventsFlow.value
            .filter { it.dateKey in startDateKey..endDateKey }
            .sortedBy { it.timestampEpochMs }

    override suspend fun insertHydrationEvent(event: HydrationEventEntity): Long {
        val assignedId = if (event.id == 0L) nextHydrationEventId++ else event.id
        hydrationEventsFlow.value = hydrationEventsFlow.value + event.copy(id = assignedId)
        return assignedId
    }

    override suspend fun deleteLatestHydrationEvent(habitId: Long, dateKey: String) {
        val latest = hydrationEventsFlow.value
            .filter { it.habitId == habitId && it.dateKey == dateKey }
            .maxWithOrNull(compareBy<HydrationEventEntity> { it.timestampEpochMs }.thenBy { it.id })
            ?: return
        hydrationEventsFlow.value = hydrationEventsFlow.value.filterNot { it.id == latest.id }
    }

    override suspend fun deleteHydrationEventsForHabitDate(habitId: Long, dateKey: String) {
        hydrationEventsFlow.value = hydrationEventsFlow.value.filterNot {
            it.habitId == habitId && it.dateKey == dateKey
        }
    }

    override suspend fun deleteHydrationEventsForDate(dateKey: String) {
        hydrationEventsFlow.value = hydrationEventsFlow.value.filterNot { it.dateKey == dateKey }
    }

    override suspend fun deleteAllHydrationEvents() {
        hydrationEventsFlow.value = emptyList()
    }

    override fun observeAllSnoozeEvents(): Flow<List<SnoozeEventEntity>> =
        snoozeEventsFlow.map { list -> list.sortedByDescending { it.dateKey } }

    override suspend fun getAllSnoozeEventsOnce(): List<SnoozeEventEntity> =
        snoozeEventsFlow.value.sortedByDescending { it.dateKey }

    override suspend fun getSnoozeEventForHabitDate(habitId: Long, dateKey: String): SnoozeEventEntity? =
        snoozeEventsFlow.value.firstOrNull { it.habitId == habitId && it.dateKey == dateKey }

    override suspend fun upsertSnoozeEvent(event: SnoozeEventEntity): Long {
        val existing = snoozeEventsFlow.value.firstOrNull {
            it.habitId == event.habitId && it.dateKey == event.dateKey
        }
        val assignedId = when {
            event.id > 0L -> event.id
            existing != null -> existing.id
            else -> nextSnoozeEventId++
        }
        val persisted = event.copy(id = assignedId)
        snoozeEventsFlow.value = snoozeEventsFlow.value.filterNot {
            it.id == assignedId || (it.habitId == event.habitId && it.dateKey == event.dateKey)
        } + persisted
        return assignedId
    }

    override suspend fun deleteSnoozeEventForHabitDate(habitId: Long, dateKey: String) {
        snoozeEventsFlow.value = snoozeEventsFlow.value.filterNot {
            it.habitId == habitId && it.dateKey == dateKey
        }
    }

    override suspend fun deleteSnoozeEventsForDate(dateKey: String) {
        snoozeEventsFlow.value = snoozeEventsFlow.value.filterNot { it.dateKey == dateKey }
    }

    override suspend fun deleteAllSnoozeEvents() {
        snoozeEventsFlow.value = emptyList()
    }
}

class InMemoryShieldRuleDao : ShieldRuleDao {

    private var nextRuleId = 1L
    private val rulesFlow = MutableStateFlow<List<ShieldRuleEntity>>(emptyList())

    override fun observeAllRules(): Flow<List<ShieldRuleEntity>> =
        rulesFlow.map { list -> list.sortedBy { it.id } }

    override suspend fun getAllRulesOnce(): List<ShieldRuleEntity> =
        rulesFlow.value.sortedBy { it.id }

    override fun observeActiveRules(): Flow<List<ShieldRuleEntity>> =
        rulesFlow.map { list -> list.filter { it.isActive }.sortedBy { it.id } }

    override suspend fun getActiveRules(): List<ShieldRuleEntity> =
        rulesFlow.value.filter { it.isActive }.sortedBy { it.id }

    override suspend fun getRuleById(ruleId: Long): ShieldRuleEntity? =
        rulesFlow.value.firstOrNull { it.id == ruleId }

    override suspend fun getRuleCount(): Int = rulesFlow.value.size

    override suspend fun upsert(rule: ShieldRuleEntity): Long {
        val assignedId = if (rule.id == 0L) nextRuleId++ else rule.id
        val persisted = rule.copy(id = assignedId)
        rulesFlow.value = rulesFlow.value.filterNot { it.id == assignedId } + persisted
        return assignedId
    }

    override suspend fun insertAll(rules: List<ShieldRuleEntity>) {
        for (rule in rules) {
            upsert(rule)
        }
    }

    override suspend fun delete(ruleId: Long) {
        rulesFlow.value = rulesFlow.value.filterNot { it.id == ruleId }
    }

    override suspend fun updateActive(ruleId: Long, isActive: Boolean) {
        rulesFlow.value = rulesFlow.value.map { existing ->
            if (existing.id == ruleId) existing.copy(isActive = isActive) else existing
        }
    }

    override suspend fun grantGracePass(
        ruleId: Long,
        untilEpochMs: Long,
        usedToday: Int,
        dateKey: String,
    ) {
        rulesFlow.value = rulesFlow.value.map { existing ->
            if (existing.id == ruleId) {
                existing.copy(
                    gracePassUntilEpochMs = untilEpochMs,
                    gracePassesUsedToday = usedToday,
                    gracePassDateKey = dateKey,
                )
            } else {
                existing
            }
        }
    }

    override suspend fun resetAllGracePasses() {
        rulesFlow.value = rulesFlow.value.map { existing ->
            existing.copy(
                gracePassUntilEpochMs = 0L,
                gracePassesUsedToday = 0,
                gracePassDateKey = "",
            )
        }
    }

    override suspend fun deleteAllRules() {
        rulesFlow.value = emptyList()
    }
}

class InMemoryFrozenReminderDao : FrozenReminderDao {

    private val entriesFlow = MutableStateFlow<List<FrozenReminderEntity>>(emptyList())

    override fun observeAll(): Flow<List<FrozenReminderEntity>> =
        entriesFlow.map { list -> list.sortedBy { it.queuedAtEpochMs } }

    override suspend fun getAllOnce(): List<FrozenReminderEntity> =
        entriesFlow.value.sortedBy { it.queuedAtEpochMs }

    override suspend fun countOnce(): Int = entriesFlow.value.size

    override suspend fun upsert(entry: FrozenReminderEntity) {
        entriesFlow.value = entriesFlow.value.filterNot { it.habitId == entry.habitId } + entry
    }

    override suspend fun deleteByHabitId(habitId: Long) {
        entriesFlow.value = entriesFlow.value.filterNot { it.habitId == habitId }
    }

    override suspend fun deleteByHabitIds(habitIds: List<Long>) {
        if (habitIds.isEmpty()) return
        val ids = habitIds.toSet()
        entriesFlow.value = entriesFlow.value.filterNot { it.habitId in ids }
    }

    override suspend fun deleteStaleBeforeDate(todayDateKey: String) {
        entriesFlow.value = entriesFlow.value.filter { it.dateKey == todayDateKey }
    }

    override suspend fun clearAll() {
        entriesFlow.value = emptyList()
    }
}

class InMemoryQuietWindowDao : QuietWindowDao {

    private var nextId = 1L
    private val windowsFlow = MutableStateFlow<List<QuietWindowEntity>>(emptyList())

    override fun observeAll(): Flow<List<QuietWindowEntity>> =
        windowsFlow.map { list -> list.sortedWith(compareBy<QuietWindowEntity> { it.sortOrder }.thenBy { it.id }) }

    override suspend fun getAllOnce(): List<QuietWindowEntity> =
        windowsFlow.value.sortedWith(compareBy<QuietWindowEntity> { it.sortOrder }.thenBy { it.id })

    override suspend fun getAllEnabled(): List<QuietWindowEntity> =
        windowsFlow.value.filter { it.isEnabled }.sortedWith(compareBy<QuietWindowEntity> { it.sortOrder }.thenBy { it.id })

    override suspend fun getById(windowId: Long): QuietWindowEntity? =
        windowsFlow.value.firstOrNull { it.id == windowId }

    override suspend fun countOnce(): Int = windowsFlow.value.size

    override suspend fun upsert(window: QuietWindowEntity): Long {
        val assignedId = if (window.id == 0L) nextId++ else {
            nextId = maxOf(nextId, window.id + 1)
            window.id
        }
        val persisted = window.copy(id = assignedId)
        windowsFlow.value = windowsFlow.value.filterNot { it.id == assignedId } + persisted
        return assignedId
    }

    override suspend fun insertAll(windows: List<QuietWindowEntity>) {
        for (window in windows) {
            upsert(window)
        }
    }

    override suspend fun deleteById(windowId: Long) {
        windowsFlow.value = windowsFlow.value.filterNot { it.id == windowId }
    }

    override suspend fun deleteTestWindows() {
        windowsFlow.value = windowsFlow.value.filterNot { it.isTestWindow() }
    }

    override suspend fun setEnabled(windowId: Long, isEnabled: Boolean) {
        windowsFlow.value = windowsFlow.value.map { existing ->
            if (existing.id == windowId) existing.copy(isEnabled = isEnabled) else existing
        }
    }

    override suspend fun updateSortOrder(windowId: Long, sortOrder: Int) {
        windowsFlow.value = windowsFlow.value.map { existing ->
            if (existing.id == windowId) existing.copy(sortOrder = sortOrder) else existing
        }
    }

    override suspend fun deleteAllWindows() {
        windowsFlow.value = emptyList()
    }
}
