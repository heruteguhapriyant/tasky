package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.ReminderDao
import com.heruteguhapriyant.tasky.data.mapper.toDomain
import com.heruteguhapriyant.tasky.data.mapper.toEntity
import com.heruteguhapriyant.tasky.data.worker.ReminderScheduler
import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.repository.ReminderRepository
import com.heruteguhapriyant.tasky.domain.repository.SettingsRepository
import com.heruteguhapriyant.tasky.domain.util.ReminderScheduleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ReminderRepositoryImpl(
    private val reminderDao: ReminderDao,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler
) : ReminderRepository {

    override fun getReminders(): Flow<List<Reminder>> {
        return reminderDao.getAllReminders().map { list -> list.map { it.toDomain() } }
    }

    override fun getRemindersByTaskId(taskId: Int): Flow<List<Reminder>> {
        return reminderDao.getRemindersByTaskId(taskId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveReminder(reminder: Reminder): Result<Long> {
        val trimmedTitle = reminder.title.trim()
        if (trimmedTitle.isEmpty() || trimmedTitle.length > 100) {
            return Result.failure(IllegalArgumentException("Judul pengingat harus 1-100 karakter."))
        }
        if (reminder.hour !in 0..23 || reminder.minute !in 0..59) {
            return Result.failure(IllegalArgumentException("Waktu pengingat tidak valid."))
        }

        val now = System.currentTimeMillis()
        val normalizedDays = ReminderScheduleCalculator.formatIsoDaysCsv(
            ReminderScheduleCalculator.parseIsoDays(reminder.repeatDays)
        )
        val nextTrigger = ReminderScheduleCalculator.computeNextTriggerMillis(
            hour = reminder.hour,
            minute = reminder.minute,
            repeatType = reminder.repeatType,
            repeatDays = normalizedDays,
            nowMillis = now
        )

        return runCatching {
            val savedId: Int
            val savedReminder: Reminder
            if (reminder.id == 0) {
                val entity = reminder.copy(
                    title = trimmedTitle,
                    repeatDays = normalizedDays,
                    triggerAtMillis = nextTrigger,
                    createdAt = now,
                    updatedAt = now
                ).toEntity()
                savedId = reminderDao.insertReminder(entity).toInt()
                savedReminder = entity.copy(id = savedId).toDomain()
            } else {
                val existing = reminderDao.getReminderByIdDirect(reminder.id)
                val entity = reminder.copy(
                    title = trimmedTitle,
                    repeatDays = normalizedDays,
                    triggerAtMillis = nextTrigger,
                    createdAt = existing?.createdAt ?: reminder.createdAt,
                    updatedAt = now
                ).toEntity()
                if (existing != null) {
                    reminderDao.updateReminder(entity)
                    savedId = reminder.id
                } else {
                    savedId = reminderDao.insertReminder(entity).toInt()
                }
                savedReminder = entity.copy(id = savedId).toDomain()
            }

            val globalEnabled = settingsRepository.isRemindersEnabled().first()
            if (globalEnabled && savedReminder.isEnabled) {
                reminderScheduler.schedule(savedReminder)
            } else {
                reminderScheduler.cancel(savedId)
            }
            savedId.toLong()
        }
    }

    override suspend fun toggleReminderEnabled(id: Int, enabled: Boolean): Result<Unit> {
        val existing = reminderDao.getReminderByIdDirect(id)
            ?: return Result.failure(IllegalArgumentException("Pengingat tidak ditemukan."))

        return runCatching {
            val now = System.currentTimeMillis()
            reminderDao.setReminderEnabled(id, enabled, now)
            val globalEnabled = settingsRepository.isRemindersEnabled().first()
            if (globalEnabled && enabled) {
                reminderScheduler.schedule(existing.copy(isEnabled = true, updatedAt = now).toDomain())
            } else {
                reminderScheduler.cancel(id)
            }
        }
    }

    override suspend fun deleteReminder(id: Int): Result<Unit> {
        return runCatching {
            reminderScheduler.cancel(id)
            reminderDao.deleteReminderById(id)
        }
    }

    override suspend fun syncAllSchedules(globalEnabled: Boolean) {
        if (!globalEnabled) {
            reminderScheduler.cancelAll()
            return
        }
        val enabledReminders = reminderDao.getEnabledRemindersDirect()
        enabledReminders.forEach { entity ->
            reminderScheduler.schedule(entity.toDomain())
        }
    }
}

