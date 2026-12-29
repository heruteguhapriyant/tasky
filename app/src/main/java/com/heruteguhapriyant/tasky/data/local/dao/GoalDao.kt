package com.heruteguhapriyant.tasky.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.heruteguhapriyant.tasky.data.local.entity.GoalEntity
import com.heruteguhapriyant.tasky.domain.model.GoalStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    fun getAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id")
    fun getGoalById(id: Int): Flow<GoalEntity?>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getGoalByIdDirect(id: Int): GoalEntity?

    @Query(
        """
        SELECT g.id, g.title, g.description, g.targetDate, g.status, g.createdAt, g.updatedAt,
               COUNT(t.id) AS totalTasks,
               SUM(CASE WHEN t.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completedTasks
        FROM goals g
        LEFT JOIN tasks t ON g.id = t.goalId
        GROUP BY g.id
        ORDER BY g.createdAt DESC
        """
    )
    fun getGoalsWithProgress(): Flow<List<GoalWithProgressTuple>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Int)
}

data class GoalWithProgressTuple(
    val id: Int,
    val title: String,
    val description: String?,
    val targetDate: Long?,
    val status: GoalStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val totalTasks: Int,
    val completedTasks: Int
)

