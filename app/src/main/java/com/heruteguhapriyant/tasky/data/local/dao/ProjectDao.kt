package com.heruteguhapriyant.tasky.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.heruteguhapriyant.tasky.data.local.entity.ProjectEntity
import com.heruteguhapriyant.tasky.domain.model.ProjectStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE goalId = :goalId ORDER BY createdAt DESC")
    fun getProjectsByGoalId(goalId: Int): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun getProjectById(id: Int): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectByIdDirect(id: Int): ProjectEntity?

    @Query(
        """
        SELECT p.id, p.name, p.description, p.goalId, p.status, p.createdAt, p.updatedAt,
               COUNT(t.id) AS totalTasks,
               SUM(CASE WHEN t.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completedTasks
        FROM projects p
        LEFT JOIN tasks t ON p.id = t.projectId
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun getProjectsWithProgress(): Flow<List<ProjectWithProgressTuple>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: Int)
}

data class ProjectWithProgressTuple(
    val id: Int,
    val name: String,
    val description: String?,
    val goalId: Int?,
    val status: ProjectStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val totalTasks: Int,
    val completedTasks: Int
)

