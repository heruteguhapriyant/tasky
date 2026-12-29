package com.heruteguhapriyant.tasky.domain.model

data class Reminder(
    val id: Int = 0,
    val taskId: Int? = null,
    val title: String,
    val hour: Int,
    val minute: Int,
    val triggerAtMillis: Long? = null,
    val repeatType: RepeatType = RepeatType.ONCE,
    val repeatDays: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class RepeatType {
    ONCE,
    DAILY,
    WEEKLY,
    CUSTOM_DAYS
}

