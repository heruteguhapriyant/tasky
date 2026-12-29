package com.heruteguhapriyant.tasky.domain.repository

import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.GoalWithProgress
import kotlinx.coroutines.flow.Flow

interface GoalRepository {
    fun getGoals(): Flow<List<Goal>>
    fun getGoalsWithProgress(): Flow<List<GoalWithProgress>>
    fun getGoalById(id: Int): Flow<Goal?>
    suspend fun getGoalByIdDirect(id: Int): Goal?
    suspend fun saveGoal(goal: Goal): Result<Long>
    suspend fun deleteGoal(id: Int): Result<Unit>
}

