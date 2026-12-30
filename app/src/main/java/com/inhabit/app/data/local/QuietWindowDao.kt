package com.inhabit.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.inhabit.app.data.local.entity.QuietWindowEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuietWindowDao {

    @Query("SELECT * FROM quiet_windows ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<QuietWindowEntity>>

    @Query("SELECT * FROM quiet_windows ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<QuietWindowEntity>

    @Query("SELECT * FROM quiet_windows WHERE isEnabled = 1 ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllEnabled(): List<QuietWindowEntity>

    @Query("SELECT * FROM quiet_windows WHERE id = :windowId LIMIT 1")
    suspend fun getById(windowId: Long): QuietWindowEntity?

    @Query("SELECT COUNT(*) FROM quiet_windows")
    suspend fun countOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(window: QuietWindowEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(windows: List<QuietWindowEntity>)

    @Query("DELETE FROM quiet_windows WHERE id = :windowId")
    suspend fun deleteById(windowId: Long)

    @Query("DELETE FROM quiet_windows WHERE name LIKE '[Test] %'")
    suspend fun deleteTestWindows()

    @Query("UPDATE quiet_windows SET isEnabled = :isEnabled WHERE id = :windowId")
    suspend fun setEnabled(windowId: Long, isEnabled: Boolean)

    @Query("UPDATE quiet_windows SET sortOrder = :sortOrder WHERE id = :windowId")
    suspend fun updateSortOrder(windowId: Long, sortOrder: Int)

    @Query("DELETE FROM quiet_windows")
    suspend fun deleteAllWindows()
}
