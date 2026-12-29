package com.heruteguhapriyant.tasky.domain.repository

import com.heruteguhapriyant.tasky.domain.model.Reminder
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun getReminders(): Flow<List<Reminder>>
    fun getRemindersByTaskId(taskId: Int): Flow<List<Reminder>>
    suspend fun saveReminder(reminder: Reminder): Result<Long>
    suspend fun toggleReminderEnabled(id: Int, enabled: Boolean): Result<Unit>
    suspend fun deleteReminder(id: Int): Result<Unit>
    suspend fun syncAllSchedules(globalEnabled: Boolean)
}

