package com.heruteguhapriyant.tasky.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.heruteguhapriyant.tasky.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun getTaskById(id: Int): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskByIdDirect(id: Int): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)

    @Query("UPDATE tasks SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    suspend fun moveTasksToCategory(fromCategoryId: Int, toCategoryId: Int)

    @Query("SELECT COUNT(*) FROM tasks WHERE categoryId = :categoryId")
    suspend fun countTasksByCategoryId(categoryId: Int): Int

    @Query("""
        SELECT * FROM tasks
        WHERE (:status IS NULL OR status = :status)
          AND (:categoryId IS NULL OR categoryId = :categoryId)
          AND (
              :searchQuery IS NULL OR
              LOWER(title) LIKE '%' || LOWER(:searchQuery) || '%' OR
              (description IS NOT NULL AND LOWER(description) LIKE '%' || LOWER(:searchQuery) || '%')
          )
        ORDER BY createdAt DESC
    """)
    fun getTasksFiltered(
        status: String?,
        categoryId: Int?,
        searchQuery: String?
    ): Flow<List<TaskEntity>>

    @Query("""
        SELECT * FROM tasks
        WHERE (:categoryId IS NULL OR categoryId = :categoryId)
          AND (
              :searchQuery IS NULL OR
              LOWER(title) LIKE '%' || LOWER(:searchQuery) || '%' OR
              (description IS NOT NULL AND LOWER(description) LIKE '%' || LOWER(:searchQuery) || '%')
          )
        ORDER BY createdAt DESC
    """)
    fun getTasksByCategoryAndSearch(
        categoryId: Int?,
        searchQuery: String?
    ): Flow<List<TaskEntity>>

    @Query("""
        SELECT * FROM tasks
        WHERE status != 'COMPLETED' AND dueDate IS NOT NULL
        ORDER BY dueDate ASC
    """)
    fun getIncompleteTasksWithDueDate(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun getTasksByProjectId(projectId: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE goalId = :goalId ORDER BY createdAt DESC")
    fun getTasksByGoalId(goalId: Int): Flow<List<TaskEntity>>

    @Query("""
        SELECT * FROM tasks
        WHERE dueDate IS NOT NULL AND dueDate >= :startMillis AND dueDate <= :endMillis
        ORDER BY dueDate ASC
    """)
    fun getTasksByDueDateRange(startMillis: Long, endMillis: Long): Flow<List<TaskEntity>>
}
