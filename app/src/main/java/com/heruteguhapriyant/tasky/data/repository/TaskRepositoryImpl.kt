package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.RecurringTaskDao
import com.heruteguhapriyant.tasky.data.local.dao.TaskDao
import com.heruteguhapriyant.tasky.data.mapper.toDomain
import com.heruteguhapriyant.tasky.data.mapper.toEntity
import com.heruteguhapriyant.tasky.domain.model.DashboardSummary
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.domain.repository.TaskRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskSortOption
import com.heruteguhapriyant.tasky.domain.repository.TaskStatusFilter
import com.heruteguhapriyant.tasky.domain.util.RecurrenceCalculator
import com.heruteguhapriyant.tasky.domain.util.TaskRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRepositoryImpl(
    private val taskDao: TaskDao,
    private val recurringTaskDao: RecurringTaskDao? = null
) : TaskRepository {

    override fun getTasks(
        status: TaskStatus?,
        categoryId: Int?,
        searchQuery: String?
    ): Flow<List<Task>> {
        val statusStr = status?.name
        val query = searchQuery?.trim()?.ifEmpty { null }
        return taskDao.getTasksFiltered(statusStr, categoryId, query).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getTasksByFilter(
        statusFilter: TaskStatusFilter,
        categoryId: Int?,
        searchQuery: String?,
        priority: Priority?,
        sortOption: TaskSortOption
    ): Flow<List<Task>> {
        val query = searchQuery?.trim()?.ifEmpty { null }
        return taskDao.getTasksByCategoryAndSearch(categoryId, query).map { list ->
            val now = System.currentTimeMillis()
            val domainTasks = list.map { it.toDomain() }
                .let { tasks ->
                    if (priority == null) tasks else tasks.filter { it.priority == priority }
                }

            val statusFiltered = when (statusFilter) {
                TaskStatusFilter.ALL -> domainTasks
                TaskStatusFilter.COMPLETED -> domainTasks.filter { it.status == TaskStatus.COMPLETED }
                TaskStatusFilter.OVERDUE -> domainTasks.filter {
                    it.status != TaskStatus.COMPLETED &&
                        TaskRules.isOverdue(it.dueDate, it.hasDueTime, now)
                }
                TaskStatusFilter.PENDING -> domainTasks.filter {
                    it.status != TaskStatus.COMPLETED &&
                        !TaskRules.isOverdue(it.dueDate, it.hasDueTime, now)
                }
            }

            when (sortOption) {
                TaskSortOption.NEWEST -> statusFiltered.sortedByDescending { it.createdAt }
                TaskSortOption.PRIORITY_HIGH_FIRST -> statusFiltered.sortedWith(
                    compareBy<Task> { priorityRank(it.priority) }
                        .thenByDescending { it.createdAt }
                )
                TaskSortOption.DEADLINE_SOONEST -> statusFiltered.sortedWith(
                    compareBy<Task> { it.dueDate == null }
                        .thenBy { task ->
                            task.dueDate?.let { TaskRules.getEffectiveDeadlineMillis(it, task.hasDueTime) }
                                ?: Long.MAX_VALUE
                        }
                        .thenByDescending { it.createdAt }
                )
            }
        }
    }

    private fun priorityRank(priority: Priority): Int = when (priority) {
        Priority.HIGH -> 0
        Priority.MEDIUM -> 1
        Priority.LOW -> 2
    }

    override fun getTaskById(id: Int): Flow<Task?> {
        return taskDao.getTaskById(id).map { it?.toDomain() }
    }

    override suspend fun getTaskByIdDirect(id: Int): Task? {
        return taskDao.getTaskByIdDirect(id)?.toDomain()
    }

    override suspend fun saveTask(task: Task): Result<Long> {
        val trimmedTitle = task.title.trim()
        if (trimmedTitle.isEmpty() || trimmedTitle.length > 100) {
            return Result.failure(IllegalArgumentException("Judul task harus 1-100 karakter."))
        }
        val normalizedDescription = task.description?.trim()?.ifEmpty { null }
        if (normalizedDescription != null && normalizedDescription.length > 1000) {
            return Result.failure(IllegalArgumentException("Deskripsi task maksimal 1000 karakter."))
        }

        val currentTime = System.currentTimeMillis()
        return runCatching {
            if (task.id == 0) {
                val newEntity = task.copy(
                    title = trimmedTitle,
                    description = normalizedDescription,
                    createdAt = currentTime,
                    updatedAt = currentTime,
                    completedAt = if (task.status == TaskStatus.COMPLETED) currentTime else null
                ).toEntity()
                taskDao.insertTask(newEntity)
            } else {
                val existing = taskDao.getTaskByIdDirect(task.id)
                val resolvedCompletedAt = when {
                    task.status != TaskStatus.COMPLETED -> null
                    existing?.status == TaskStatus.COMPLETED && existing.completedAt != null -> existing.completedAt
                    else -> currentTime
                }
                val updatedEntity = task.copy(
                    title = trimmedTitle,
                    description = normalizedDescription,
                    createdAt = existing?.createdAt ?: task.createdAt,
                    updatedAt = currentTime,
                    completedAt = resolvedCompletedAt
                ).toEntity()
                if (existing != null) {
                    taskDao.updateTask(updatedEntity)
                    task.id.toLong()
                } else {
                    taskDao.insertTask(updatedEntity)
                }
            }
        }
    }

    private var recentlyDeletedTask: Task? = null

    override suspend fun deleteTask(id: Int): Result<Unit> {
        val existing = taskDao.getTaskByIdDirect(id)?.toDomain()
            ?: return Result.failure(IllegalArgumentException("Task tidak ditemukan."))
        recentlyDeletedTask = existing
        return runCatching { taskDao.deleteTaskById(id) }
    }

    override suspend fun restoreRecentlyDeletedTask(): Result<Unit> {
        val taskToRestore = recentlyDeletedTask
            ?: return Result.failure(IllegalStateException("Tidak ada task yang dapat dipulihkan."))

        return runCatching {
            taskDao.insertTask(taskToRestore.toEntity())
            recentlyDeletedTask = null
        }
    }

    override fun getRecentlyDeletedTask(): Task? {
        return recentlyDeletedTask
    }

    override suspend fun toggleTaskCompleted(id: Int): Result<Unit> {
        val existing = taskDao.getTaskByIdDirect(id)
            ?: return Result.failure(IllegalArgumentException("Task tidak ditemukan."))

        val isCompleted = existing.status == TaskStatus.COMPLETED
        val newStatus = if (isCompleted) TaskStatus.TODO else TaskStatus.COMPLETED
        val now = System.currentTimeMillis()
        val completedAt = if (isCompleted) null else now

        val updated = existing.copy(
            status = newStatus,
            completedAt = completedAt,
            updatedAt = now
        )
        return runCatching {
            taskDao.updateTask(updated)

            // V2-M3: If completing an active recurring task, generate the next occurrence
            if (!isCompleted && recurringTaskDao != null) {
                val rule = recurringTaskDao.getByTaskIdDirect(existing.id)
                if (rule != null && rule.isActive) {
                    val nextDueDate = RecurrenceCalculator.computeNextDueDateMillis(
                        currentDueDateMillis = existing.dueDate,
                        frequency = rule.frequency,
                        interval = rule.interval,
                        daysOfWeek = rule.daysOfWeek,
                        endDateMillis = rule.endDate,
                        nowMillis = now
                    )
                    if (nextDueDate != null) {
                        val nextTaskId = taskDao.insertTask(
                            existing.copy(
                                id = 0,
                                status = TaskStatus.TODO,
                                dueDate = nextDueDate,
                                createdAt = now,
                                updatedAt = now,
                                completedAt = null
                            )
                        ).toInt()
                        // Move recurrence rule to follow the newly scheduled occurrence
                        recurringTaskDao.updateRecurringTask(
                            rule.copy(taskId = nextTaskId, updatedAt = now)
                        )
                    } else {
                        recurringTaskDao.updateRecurringTask(
                            rule.copy(isActive = false, updatedAt = now)
                        )
                    }
                }
            }
        }
    }

    override fun getDashboardSummary(): Flow<DashboardSummary> {
        return taskDao.getAllTasks().map { tasks ->
            val now = System.currentTimeMillis()
            var completedCount = 0
            var overdueCount = 0
            var pendingCount = 0

            for (task in tasks) {
                if (task.status == TaskStatus.COMPLETED) {
                    completedCount++
                } else if (TaskRules.isOverdue(task.dueDate, task.hasDueTime, now)) {
                    overdueCount++
                } else {
                    pendingCount++
                }
            }

            val totalCount = completedCount + pendingCount + overdueCount
            DashboardSummary(
                total = totalCount,
                completed = completedCount,
                pending = pendingCount,
                overdue = overdueCount
            )
        }
    }

    override fun getUpcomingTasks(limit: Int): Flow<List<Task>> {
        return taskDao.getIncompleteTasksWithDueDate().map { list ->
            val now = System.currentTimeMillis()
            list.map { it.toDomain() }
                .filter { !TaskRules.isOverdue(it.dueDate, it.hasDueTime, now) }
                .sortedBy { TaskRules.getEffectiveDeadlineMillis(it.dueDate!!, it.hasDueTime) }
                .take(limit)
        }
    }

    override fun getTasksByProjectId(projectId: Int): Flow<List<Task>> {
        return taskDao.getTasksByProjectId(projectId).map { list -> list.map { it.toDomain() } }
    }

    override fun getTasksByGoalId(goalId: Int): Flow<List<Task>> {
        return taskDao.getTasksByGoalId(goalId).map { list -> list.map { it.toDomain() } }
    }

    override fun getTasksByDueDateRange(startMillis: Long, endMillis: Long): Flow<List<Task>> {
        return taskDao.getTasksByDueDateRange(startMillis, endMillis).map { list -> list.map { it.toDomain() } }
    }
}
