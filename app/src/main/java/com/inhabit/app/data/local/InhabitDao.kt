package com.inhabit.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InhabitDao {

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE isActive = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE isActive = 1 ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveHabitsOnce(): List<HabitEntity>

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: Long): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("UPDATE habits SET isActive = :isActive WHERE id = :habitId")
    suspend fun setHabitActive(habitId: Long, isActive: Boolean)

    @Query("UPDATE habits SET nextScheduledEpochMs = :nextEpochMs WHERE id = :habitId")
    suspend fun updateNextScheduledEpochMs(habitId: Long, nextEpochMs: Long)

    @Query("SELECT * FROM habits WHERE linkedParentHabitId = :parentHabitId ORDER BY sortOrder ASC, id ASC")
    suspend fun getChildrenLinkedTo(parentHabitId: Long): List<HabitEntity>

    @Query("UPDATE habits SET linkedParentHabitId = NULL WHERE linkedParentHabitId = :parentHabitId")
    suspend fun clearParentLinkForChildren(parentHabitId: Long)

    @Query("UPDATE habits SET sortOrder = :sortOrder WHERE id = :habitId")
    suspend fun updateHabitSortOrder(habitId: Long, sortOrder: Int)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: Long)

    @Query("SELECT * FROM habit_logs ORDER BY dateKey DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY dateKey DESC")
    suspend fun getAllLogsOnce(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE dateKey = :dateKey")
    fun observeLogsForDate(dateKey: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateKey = :dateKey")
    suspend fun getLogsForDateOnce(dateKey: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey LIMIT 1")
    suspend fun getLogForHabitDate(habitId: Long, dateKey: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_logs WHERE dateKey = :dateKey")
    suspend fun deleteLogsForDate(dateKey: String)

    @Query("DELETE FROM habit_logs")
    suspend fun deleteAllLogs()

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("SELECT * FROM hydration_events ORDER BY timestampEpochMs ASC")
    fun observeAllHydrationEvents(): Flow<List<HydrationEventEntity>>

    @Query("SELECT * FROM hydration_events WHERE dateKey = :dateKey ORDER BY timestampEpochMs ASC")
    suspend fun getHydrationEventsForDateOnce(dateKey: String): List<HydrationEventEntity>

    @Query("SELECT * FROM hydration_events WHERE dateKey BETWEEN :startDateKey AND :endDateKey ORDER BY timestampEpochMs ASC")
    suspend fun getHydrationEventsInRangeOnce(startDateKey: String, endDateKey: String): List<HydrationEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHydrationEvent(event: HydrationEventEntity): Long

    @Query("DELETE FROM hydration_events WHERE id = (SELECT id FROM hydration_events WHERE habitId = :habitId AND dateKey = :dateKey ORDER BY timestampEpochMs DESC, id DESC LIMIT 1)")
    suspend fun deleteLatestHydrationEvent(habitId: Long, dateKey: String)

    @Query("DELETE FROM hydration_events WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteHydrationEventsForHabitDate(habitId: Long, dateKey: String)

    @Query("DELETE FROM hydration_events WHERE dateKey = :dateKey")
    suspend fun deleteHydrationEventsForDate(dateKey: String)

    @Query("DELETE FROM hydration_events")
    suspend fun deleteAllHydrationEvents()

    @Query("SELECT * FROM snooze_events ORDER BY dateKey DESC")
    fun observeAllSnoozeEvents(): Flow<List<SnoozeEventEntity>>

    @Query("SELECT * FROM snooze_events ORDER BY dateKey DESC")
    suspend fun getAllSnoozeEventsOnce(): List<SnoozeEventEntity>

    @Query("SELECT * FROM snooze_events WHERE habitId = :habitId AND dateKey = :dateKey LIMIT 1")
    suspend fun getSnoozeEventForHabitDate(habitId: Long, dateKey: String): SnoozeEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnoozeEvent(event: SnoozeEventEntity): Long

    @Query("DELETE FROM snooze_events WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteSnoozeEventForHabitDate(habitId: Long, dateKey: String)

    @Query("DELETE FROM snooze_events WHERE dateKey = :dateKey")
    suspend fun deleteSnoozeEventsForDate(dateKey: String)

    @Query("DELETE FROM snooze_events")
    suspend fun deleteAllSnoozeEvents()
}
