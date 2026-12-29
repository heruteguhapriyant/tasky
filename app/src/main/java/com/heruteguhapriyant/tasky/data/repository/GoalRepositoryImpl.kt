package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.GoalDao
import com.heruteguhapriyant.tasky.data.mapper.toDomain
import com.heruteguhapriyant.tasky.data.mapper.toEntity
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.GoalWithProgress
import com.heruteguhapriyant.tasky.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GoalRepositoryImpl(
    private val goalDao: GoalDao
) : GoalRepository {

    override fun getGoals(): Flow<List<Goal>> {
        return goalDao.getAllGoals().map { list -> list.map { it.toDomain() } }
    }

    override fun getGoalsWithProgress(): Flow<List<GoalWithProgress>> {
        return goalDao.getGoalsWithProgress().map { tuples ->
            tuples.map { t ->
                GoalWithProgress(
                    goal = Goal(
                        id = t.id,
                        title = t.title,
                        description = t.description,
                        targetDate = t.targetDate,
                        status = t.status,
                        createdAt = t.createdAt,
                        updatedAt = t.updatedAt
                    ),
                    totalTasks = t.totalTasks,
                    completedTasks = t.completedTasks
                )
            }
        }
    }

    override fun getGoalById(id: Int): Flow<Goal?> {
        return goalDao.getGoalById(id).map { it?.toDomain() }
    }

    override suspend fun getGoalByIdDirect(id: Int): Goal? {
        return goalDao.getGoalByIdDirect(id)?.toDomain()
    }

    override suspend fun saveGoal(goal: Goal): Result<Long> {
        val trimmedTitle = goal.title.trim()
        if (trimmedTitle.isEmpty() || trimmedTitle.length > 100) {
            return Result.failure(IllegalArgumentException("Judul goal harus 1-100 karakter."))
        }
        val normalizedDesc = goal.description?.trim()?.ifEmpty { null }
        if (normalizedDesc != null && normalizedDesc.length > 1000) {
            return Result.failure(IllegalArgumentException("Deskripsi goal maksimal 1000 karakter."))
        }

        val now = System.currentTimeMillis()
        return runCatching {
            if (goal.id == 0) {
                goalDao.insertGoal(
                    goal.copy(
                        title = trimmedTitle,
                        description = normalizedDesc,
                        createdAt = now,
                        updatedAt = now
                    ).toEntity()
                )
            } else {
                val existing = goalDao.getGoalByIdDirect(goal.id)
                val updated = goal.copy(
                    title = trimmedTitle,
                    description = normalizedDesc,
                    createdAt = existing?.createdAt ?: goal.createdAt,
                    updatedAt = now
                ).toEntity()
                if (existing != null) {
                    goalDao.updateGoal(updated)
                    goal.id.toLong()
                } else {
                    goalDao.insertGoal(updated)
                }
            }
        }
    }

    override suspend fun deleteGoal(id: Int): Result<Unit> {
        return runCatching {
            goalDao.deleteGoalById(id)
        }
    }
}

