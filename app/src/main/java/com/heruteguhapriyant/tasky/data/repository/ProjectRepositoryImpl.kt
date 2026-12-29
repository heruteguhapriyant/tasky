package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.ProjectDao
import com.heruteguhapriyant.tasky.data.mapper.toDomain
import com.heruteguhapriyant.tasky.data.mapper.toEntity
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.ProjectWithProgress
import com.heruteguhapriyant.tasky.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProjectRepositoryImpl(
    private val projectDao: ProjectDao
) : ProjectRepository {

    override fun getProjects(): Flow<List<Project>> {
        return projectDao.getAllProjects().map { list -> list.map { it.toDomain() } }
    }

    override fun getProjectsWithProgress(): Flow<List<ProjectWithProgress>> {
        return projectDao.getProjectsWithProgress().map { tuples ->
            tuples.map { t ->
                ProjectWithProgress(
                    project = Project(
                        id = t.id,
                        name = t.name,
                        description = t.description,
                        goalId = t.goalId,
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

    override fun getProjectsByGoalId(goalId: Int): Flow<List<Project>> {
        return projectDao.getProjectsByGoalId(goalId).map { list -> list.map { it.toDomain() } }
    }

    override fun getProjectById(id: Int): Flow<Project?> {
        return projectDao.getProjectById(id).map { it?.toDomain() }
    }

    override suspend fun getProjectByIdDirect(id: Int): Project? {
        return projectDao.getProjectByIdDirect(id)?.toDomain()
    }

    override suspend fun saveProject(project: Project): Result<Long> {
        val trimmedName = project.name.trim()
        if (trimmedName.isEmpty() || trimmedName.length > 100) {
            return Result.failure(IllegalArgumentException("Nama project harus 1-100 karakter."))
        }
        val normalizedDesc = project.description?.trim()?.ifEmpty { null }
        if (normalizedDesc != null && normalizedDesc.length > 1000) {
            return Result.failure(IllegalArgumentException("Deskripsi project maksimal 1000 karakter."))
        }

        val now = System.currentTimeMillis()
        return runCatching {
            if (project.id == 0) {
                projectDao.insertProject(
                    project.copy(
                        name = trimmedName,
                        description = normalizedDesc,
                        createdAt = now,
                        updatedAt = now
                    ).toEntity()
                )
            } else {
                val existing = projectDao.getProjectByIdDirect(project.id)
                val updated = project.copy(
                    name = trimmedName,
                    description = normalizedDesc,
                    createdAt = existing?.createdAt ?: project.createdAt,
                    updatedAt = now
                ).toEntity()
                if (existing != null) {
                    projectDao.updateProject(updated)
                    project.id.toLong()
                } else {
                    projectDao.insertProject(updated)
                }
            }
        }
    }

    override suspend fun deleteProject(id: Int): Result<Unit> {
        return runCatching {
            projectDao.deleteProjectById(id)
        }
    }
}

