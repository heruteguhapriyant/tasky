package com.heruteguhapriyant.tasky.domain.repository

import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.ProjectWithProgress
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun getProjects(): Flow<List<Project>>
    fun getProjectsWithProgress(): Flow<List<ProjectWithProgress>>
    fun getProjectsByGoalId(goalId: Int): Flow<List<Project>>
    fun getProjectById(id: Int): Flow<Project?>
    suspend fun getProjectByIdDirect(id: Int): Project?
    suspend fun saveProject(project: Project): Result<Long>
    suspend fun deleteProject(id: Int): Result<Unit>
}

