package com.heruteguhapriyant.tasky.domain.model

data class Project(
    val id: Int = 0,
    val name: String,
    val description: String? = null,
    val goalId: Int? = null,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class ProjectStatus {
    ACTIVE,
    COMPLETED,
    ARCHIVED
}

