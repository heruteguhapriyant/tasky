package com.heruteguhapriyant.tasky.data.worker

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.heruteguhapriyant.tasky.MainActivity
import com.heruteguhapriyant.tasky.R
import com.heruteguhapriyant.tasky.TaskyApplication
import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.model.RepeatType
import com.heruteguhapriyant.tasky.domain.util.ReminderScheduleCalculator

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_TITLE = "title"
        const val KEY_HOUR = "hour"
        const val KEY_MINUTE = "minute"
        const val KEY_REPEAT_TYPE = "repeat_type"
        const val KEY_REPEAT_DAYS = "repeat_days"
    }

    override suspend fun doWork(): Result {
        val reminderId = inputData.getInt(KEY_REMINDER_ID, 0)
        val title = inputData.getString(KEY_TITLE) ?: "Pengingat Tasky"
        val hour = inputData.getInt(KEY_HOUR, 9)
        val minute = inputData.getInt(KEY_MINUTE, 0)
        val repeatTypeStr = inputData.getString(KEY_REPEAT_TYPE) ?: RepeatType.ONCE.name
        val repeatDays = inputData.getString(KEY_REPEAT_DAYS) ?: ""
        val repeatType = try {
            RepeatType.valueOf(repeatTypeStr)
        } catch (e: Exception) {
            RepeatType.ONCE
        }

        showNotification(reminderId, title, hour, minute, repeatType, repeatDays)

        // Reschedule automatically for repeating reminders
        if (repeatType != RepeatType.ONCE && reminderId > 0) {
            val scheduler = WorkManagerReminderScheduler(applicationContext)
            scheduler.schedule(
                Reminder(
                    id = reminderId,
                    title = title,
                    hour = hour,
                    minute = minute,
                    repeatType = repeatType,
                    repeatDays = repeatDays,
                    isEnabled = true
                )
            )
        }

        return Result.success()
    }

    private fun showNotification(
        reminderId: Int,
        title: String,
        hour: Int,
        minute: Int,
        repeatType: RepeatType,
        repeatDays: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            reminderId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = ReminderScheduleCalculator.formatScheduleSubtitle(
            Reminder(
                id = reminderId,
                title = title,
                hour = hour,
                minute = minute,
                repeatType = repeatType,
                repeatDays = repeatDays
            )
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            TaskyApplication.REMINDER_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_notification_tasky)
            .setContentTitle(title)
            .setContentText("Pengingat Tasky • $subtitle")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(if (reminderId > 0) reminderId else title.hashCode(), notification)
    }
}

