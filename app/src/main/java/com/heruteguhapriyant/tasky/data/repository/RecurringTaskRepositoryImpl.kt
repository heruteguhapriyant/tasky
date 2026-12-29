package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.RecurringTaskDao
import com.heruteguhapriyant.tasky.data.mapper.toDomain
import com.heruteguhapriyant.tasky.data.mapper.toEntity
import com.heruteguhapriyant.tasky.domain.model.RecurringTask
import com.heruteguhapriyant.tasky.domain.repository.RecurringTaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RecurringTaskRepositoryImpl(
    private val recurringTaskDao: RecurringTaskDao
) : RecurringTaskRepository {

    override fun getActiveRecurringTasks(): Flow<List<RecurringTask>> {
        return recurringTaskDao.getActiveRecurringTasks().map { list -> list.map { it.toDomain() } }
    }

    override fun getByTaskId(taskId: Int): Flow<RecurringTask?> {
        return recurringTaskDao.getByTaskId(taskId).map { it?.toDomain() }
    }

    override suspend fun getByTaskIdDirect(taskId: Int): RecurringTask? {
        return recurringTaskDao.getByTaskIdDirect(taskId)?.toDomain()
    }

    override suspend fun setRecurrence(recurringTask: RecurringTask): Result<Long> {
        if (recurringTask.interval < 1) {
            return Result.failure(IllegalArgumentException("Interval pengulangan minimal 1."))
        }
        val now = System.currentTimeMillis()
        return runCatching {
            val existing = recurringTaskDao.getByTaskIdDirect(recurringTask.taskId)
            val entity = recurringTask.copy(
                id = existing?.id ?: recurringTask.id,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            ).toEntity()
            recurringTaskDao.upsertRecurringTask(entity)
        }
    }

    override suspend fun removeRecurrenceForTask(taskId: Int): Result<Unit> {
        return runCatching {
            recurringTaskDao.deleteByTaskId(taskId)
        }
    }
}

