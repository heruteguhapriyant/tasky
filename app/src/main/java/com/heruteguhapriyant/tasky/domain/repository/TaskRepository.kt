package com.heruteguhapriyant.tasky.domain.repository

import com.heruteguhapriyant.tasky.domain.model.DashboardSummary
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun getTasks(status: TaskStatus? = null, categoryId: Int? = null, searchQuery: String? = null): Flow<List<Task>>
    fun getTasksByFilter(
        statusFilter: TaskStatusFilter = TaskStatusFilter.ALL,
        categoryId: Int? = null,
        searchQuery: String? = null,
        priority: Priority? = null,
        sortOption: TaskSortOption = TaskSortOption.NEWEST
    ): Flow<List<Task>>
    fun getTaskById(id: Int): Flow<Task?>
    suspend fun getTaskByIdDirect(id: Int): Task?
    suspend fun saveTask(task: Task): Result<Long>
    suspend fun deleteTask(id: Int): Result<Unit>
    suspend fun restoreRecentlyDeletedTask(): Result<Unit>
    fun getRecentlyDeletedTask(): Task?
    suspend fun toggleTaskCompleted(id: Int): Result<Unit>
    fun getDashboardSummary(): Flow<DashboardSummary>
    fun getUpcomingTasks(limit: Int = 5): Flow<List<Task>>
    fun getTasksByProjectId(projectId: Int): Flow<List<Task>>
    fun getTasksByGoalId(goalId: Int): Flow<List<Task>>
    fun getTasksByDueDateRange(startMillis: Long, endMillis: Long): Flow<List<Task>>
}

enum class TaskStatusFilter {
    ALL,
    PENDING,
    COMPLETED,
    OVERDUE
}

enum class TaskSortOption {
    NEWEST,
    PRIORITY_HIGH_FIRST,
    DEADLINE_SOONEST
}
