package com.heruteguhapriyant.tasky.domain.model

data class Goal(
    val id: Int = 0,
    val title: String,
    val description: String? = null,
    val targetDate: Long? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class GoalStatus {
    ACTIVE,
    COMPLETED,
    ARCHIVED
}

