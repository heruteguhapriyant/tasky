package com.heruteguhapriyant.tasky.domain.repository

import com.heruteguhapriyant.tasky.domain.model.RecurringTask
import kotlinx.coroutines.flow.Flow

interface RecurringTaskRepository {
    fun getActiveRecurringTasks(): Flow<List<RecurringTask>>
    fun getByTaskId(taskId: Int): Flow<RecurringTask?>
    suspend fun getByTaskIdDirect(taskId: Int): RecurringTask?
    suspend fun setRecurrence(recurringTask: RecurringTask): Result<Long>
    suspend fun removeRecurrenceForTask(taskId: Int): Result<Unit>
}

