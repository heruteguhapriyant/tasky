package com.heruteguhapriyant.tasky.domain.model

data class RecurringTask(
    val id: Int = 0,
    val taskId: Int,
    val frequency: RecurrenceFrequency = RecurrenceFrequency.DAILY,
    val interval: Int = 1,
    val daysOfWeek: String = "",
    val endDate: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class RecurrenceFrequency {
    DAILY,
    WEEKLY,
    MONTHLY
}

