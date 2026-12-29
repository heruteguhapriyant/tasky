package com.heruteguhapriyant.tasky.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.heruteguhapriyant.tasky.data.local.entity.RecurringTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringTaskDao {
    @Query("SELECT * FROM recurring_tasks WHERE isActive = 1 ORDER BY createdAt DESC")
    fun getActiveRecurringTasks(): Flow<List<RecurringTaskEntity>>

    @Query("SELECT * FROM recurring_tasks WHERE taskId = :taskId LIMIT 1")
    fun getByTaskId(taskId: Int): Flow<RecurringTaskEntity?>

    @Query("SELECT * FROM recurring_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getByTaskIdDirect(taskId: Int): RecurringTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringTask(recurringTask: RecurringTaskEntity): Long

    @Update
    suspend fun updateRecurringTask(recurringTask: RecurringTaskEntity)

    @Delete
    suspend fun deleteRecurringTask(recurringTask: RecurringTaskEntity)

    @Query("DELETE FROM recurring_tasks WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: Int)
}

