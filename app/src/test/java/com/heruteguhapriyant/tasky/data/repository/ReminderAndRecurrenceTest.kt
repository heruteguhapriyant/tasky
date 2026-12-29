package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.RecurringTaskDao
import com.heruteguhapriyant.tasky.data.local.dao.ReminderDao
import com.heruteguhapriyant.tasky.data.local.entity.RecurringTaskEntity
import com.heruteguhapriyant.tasky.data.local.entity.ReminderEntity
import com.heruteguhapriyant.tasky.data.local.entity.TaskEntity
import com.heruteguhapriyant.tasky.data.worker.ReminderScheduler
import com.heruteguhapriyant.tasky.domain.model.RecurrenceFrequency
import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.model.RepeatType
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.domain.util.RecurrenceCalculator
import com.heruteguhapriyant.tasky.domain.util.ReminderScheduleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderAndRecurrenceTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    @Test
    fun reminderScheduleCalculator_formatsMockupSchedulesCorrectly() {
        val daily = Reminder(title = "Belajar Kotlin", hour = 9, minute = 0, repeatType = RepeatType.DAILY)
        assertEquals("09:00 • Daily", ReminderScheduleCalculator.formatScheduleSubtitle(daily))

        val custom = Reminder(
            title = "Project Presentation",
            hour = 10,
            minute = 0,
            repeatType = RepeatType.CUSTOM_DAYS,
            repeatDays = "1,3,5"
        )
        assertEquals("10:00 • Mon, Wed, Fri", ReminderScheduleCalculator.formatScheduleSubtitle(custom))

        val singleDay = Reminder(
            title = "Meeting",
            hour = 15,
            minute = 0,
            repeatType = RepeatType.WEEKLY,
            repeatDays = "3"
        )
        assertEquals("15:00 • Wednesday", ReminderScheduleCalculator.formatScheduleSubtitle(singleDay))
    }

    @Test
    fun reminderScheduleCalculator_dailyAfterTime_schedulesTomorrow() {
        val now = LocalDateTime.of(2026, 10, 12, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val next = ReminderScheduleCalculator.computeNextTriggerMillis(
            hour = 9,
            minute = 0,
            repeatType = RepeatType.DAILY,
            repeatDays = "",
            nowMillis = now,
            zoneId = zone
        )
        val nextZoned = Instant.ofEpochMilli(next).atZone(zone)
        assertEquals(13, nextZoned.dayOfMonth)
        assertEquals(9, nextZoned.hour)
        assertEquals(0, nextZoned.minute)
    }

    @Test
    fun recurrenceCalculator_computesDailyWeeklyMonthlyAndRespectsEndDate() {
        val base = LocalDateTime.of(2026, 10, 1, 9, 0).atZone(zone).toInstant().toEpochMilli()

        val nextDaily = RecurrenceCalculator.computeNextDueDateMillis(
            currentDueDateMillis = base,
            frequency = RecurrenceFrequency.DAILY,
            interval = 1,
            zoneId = zone
        )!!
        assertEquals(2, Instant.ofEpochMilli(nextDaily).atZone(zone).dayOfMonth)

        val nextWeekly = RecurrenceCalculator.computeNextDueDateMillis(
            currentDueDateMillis = base,
            frequency = RecurrenceFrequency.WEEKLY,
            interval = 1,
            zoneId = zone
        )!!
        assertEquals(8, Instant.ofEpochMilli(nextWeekly).atZone(zone).dayOfMonth)

        val nextMonthly = RecurrenceCalculator.computeNextDueDateMillis(
            currentDueDateMillis = base,
            frequency = RecurrenceFrequency.MONTHLY,
            interval = 1,
            zoneId = zone
        )!!
        assertEquals(11, Instant.ofEpochMilli(nextMonthly).atZone(zone).monthValue)

        val pastEnd = RecurrenceCalculator.computeNextDueDateMillis(
            currentDueDateMillis = base,
            frequency = RecurrenceFrequency.DAILY,
            interval = 1,
            endDateMillis = base,
            zoneId = zone
        )
        assertNull(pastEnd)
    }

    @Test
    fun reminderRepository_saveToggleAndSync_controlsScheduler() = runBlocking {
        val fakeDao = FakeReminderDao()
        val fakeSettings = SettingsRepositoryImpl(FakeDataStore())
        val fakeScheduler = FakeReminderScheduler()
        val repo = ReminderRepositoryImpl(fakeDao, fakeSettings, fakeScheduler)

        val id = repo.saveReminder(
            Reminder(title = "Belajar Kotlin", hour = 9, minute = 0, repeatType = RepeatType.DAILY)
        ).getOrThrow().toInt()

        assertTrue(id in fakeScheduler.scheduledIds)

        repo.toggleReminderEnabled(id, false)
        assertTrue(id in fakeScheduler.cancelledIds)

        repo.toggleReminderEnabled(id, true)
        assertTrue(id in fakeScheduler.scheduledIds)

        repo.syncAllSchedules(globalEnabled = false)
        assertTrue(fakeScheduler.cancelAllCalled)
    }

    @Test
    fun taskRepository_completingRecurringTask_generatesNextOccurrence() = runBlocking {
        val fakeTaskDao = FakeTaskDao()
        val fakeRecurringDao = FakeRecurringTaskDao()
        val taskRepo = TaskRepositoryImpl(fakeTaskDao, fakeRecurringDao)

        val due = LocalDateTime.of(2026, 10, 10, 9, 0).atZone(zone).toInstant().toEpochMilli()
        fakeTaskDao.tasks.add(
            TaskEntity(id = 1, title = "Standup", categoryId = 1, dueDate = due, hasDueTime = true)
        )
        fakeRecurringDao.items.add(
            RecurringTaskEntity(id = 1, taskId = 1, frequency = RecurrenceFrequency.DAILY, interval = 1, isActive = true)
        )

        val result = taskRepo.toggleTaskCompleted(1)
        assertTrue(result.isSuccess)
        assertEquals(2, fakeTaskDao.tasks.size)

        val completed = fakeTaskDao.tasks.first { it.id == 1 }
        val nextTask = fakeTaskDao.tasks.first { it.id != 1 }

        assertEquals(TaskStatus.COMPLETED, completed.status)
        assertEquals(TaskStatus.TODO, nextTask.status)
        assertEquals("Standup", nextTask.title)
        assertNotNull(nextTask.dueDate)
        assertTrue(nextTask.dueDate!! > due)
        assertEquals(nextTask.id, fakeRecurringDao.items.first().taskId)
    }
}

private class FakeReminderScheduler : ReminderScheduler {
    val scheduledIds = mutableSetOf<Int>()
    val cancelledIds = mutableSetOf<Int>()
    var cancelAllCalled = false

    override fun schedule(reminder: Reminder) {
        cancelledIds.remove(reminder.id)
        scheduledIds.add(reminder.id)
    }

    override fun cancel(reminderId: Int) {
        scheduledIds.remove(reminderId)
        cancelledIds.add(reminderId)
    }

    override fun cancelAll() {
        scheduledIds.clear()
        cancelAllCalled = true
    }
}

private class FakeReminderDao : ReminderDao {
    val items = mutableListOf<ReminderEntity>()
    private var nextId = 1

    override fun getAllReminders(): Flow<List<ReminderEntity>> = flowOf(items)
    override suspend fun getEnabledRemindersDirect(): List<ReminderEntity> = items.filter { it.isEnabled }
    override fun getRemindersByTaskId(taskId: Int): Flow<List<ReminderEntity>> =
        flowOf(items.filter { it.taskId == taskId })

    override suspend fun getReminderByIdDirect(id: Int): ReminderEntity? = items.find { it.id == id }

    override suspend fun insertReminder(reminder: ReminderEntity): Long {
        val id = if (reminder.id == 0) nextId++ else reminder.id
        items.removeAll { it.id == id }
        items.add(reminder.copy(id = id))
        return id.toLong()
    }

    override suspend fun updateReminder(reminder: ReminderEntity) {
        items.removeAll { it.id == reminder.id }
        items.add(reminder)
    }

    override suspend fun setReminderEnabled(id: Int, isEnabled: Boolean, updatedAt: Long) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) {
            items[idx] = items[idx].copy(isEnabled = isEnabled, updatedAt = updatedAt)
        }
    }

    override suspend fun deleteReminder(reminder: ReminderEntity) {
        items.removeAll { it.id == reminder.id }
    }

    override suspend fun deleteReminderById(id: Int) {
        items.removeAll { it.id == id }
    }
}

private class FakeRecurringTaskDao : RecurringTaskDao {
    val items = mutableListOf<RecurringTaskEntity>()
    private var nextId = 1

    override fun getActiveRecurringTasks(): Flow<List<RecurringTaskEntity>> = flowOf(items.filter { it.isActive })
    override fun getByTaskId(taskId: Int): Flow<RecurringTaskEntity?> = flowOf(items.find { it.taskId == taskId })
    override suspend fun getByTaskIdDirect(taskId: Int): RecurringTaskEntity? = items.find { it.taskId == taskId }

    override suspend fun upsertRecurringTask(recurringTask: RecurringTaskEntity): Long {
        val id = if (recurringTask.id == 0) nextId++ else recurringTask.id
        items.removeAll { it.id == id || it.taskId == recurringTask.taskId }
        items.add(recurringTask.copy(id = id))
        return id.toLong()
    }

    override suspend fun updateRecurringTask(recurringTask: RecurringTaskEntity) {
        items.removeAll { it.id == recurringTask.id }
        items.add(recurringTask)
    }

    override suspend fun deleteRecurringTask(recurringTask: RecurringTaskEntity) {
        items.removeAll { it.id == recurringTask.id }
    }

    override suspend fun deleteByTaskId(taskId: Int) {
        items.removeAll { it.taskId == taskId }
    }
}

