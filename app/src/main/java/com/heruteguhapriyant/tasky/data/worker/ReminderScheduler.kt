package com.heruteguhapriyant.tasky.data.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.util.ReminderScheduleCalculator
import java.util.concurrent.TimeUnit

interface ReminderScheduler {
    fun schedule(reminder: Reminder)
    fun cancel(reminderId: Int)
    fun cancelAll()
}

class WorkManagerReminderScheduler(
    private val context: Context
) : ReminderScheduler {

    companion object {
        const val TAG_TASKY_REMINDER = "tasky_reminder"
        fun workName(reminderId: Int) = "tasky_reminder_$reminderId"
    }

    override fun schedule(reminder: Reminder) {
        val now = System.currentTimeMillis()
        val nextTrigger = ReminderScheduleCalculator.computeNextTriggerMillis(
            hour = reminder.hour,
            minute = reminder.minute,
            repeatType = reminder.repeatType,
            repeatDays = reminder.repeatDays,
            nowMillis = now
        )
        val delayMillis = (nextTrigger - now).coerceAtLeast(1_000L)

        val inputData = Data.Builder()
            .putInt(ReminderWorker.KEY_REMINDER_ID, reminder.id)
            .putString(ReminderWorker.KEY_TITLE, reminder.title)
            .putInt(ReminderWorker.KEY_HOUR, reminder.hour)
            .putInt(ReminderWorker.KEY_MINUTE, reminder.minute)
            .putString(ReminderWorker.KEY_REPEAT_TYPE, reminder.repeatType.name)
            .putString(ReminderWorker.KEY_REPEAT_DAYS, reminder.repeatDays)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag(TAG_TASKY_REMINDER)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(reminder.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancel(reminderId: Int) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(reminderId))
    }

    override fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG_TASKY_REMINDER)
    }
}

