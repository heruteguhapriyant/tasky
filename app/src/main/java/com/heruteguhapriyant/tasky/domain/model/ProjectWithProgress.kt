package com.heruteguhapriyant.tasky.domain.model

data class ProjectWithProgress(
    val project: Project,
    val totalTasks: Int = 0,
    val completedTasks: Int = 0
) {
    val progressFraction: Float
        get() = if (totalTasks <= 0) 0f else (completedTasks.toFloat() / totalTasks.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100).toInt()
}

