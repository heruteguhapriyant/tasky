package com.heruteguhapriyant.tasky.domain.util

import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.model.RepeatType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

object ReminderScheduleCalculator {

    fun parseIsoDays(daysCsv: String): Set<Int> {
        return daysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }

    fun formatIsoDaysCsv(days: Collection<Int>): String {
        return days.filter { it in 1..7 }.distinct().sorted().joinToString(",")
    }

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatType: RepeatType,
        repeatDays: String,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val targetTime = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

        return when (repeatType) {
            RepeatType.ONCE, RepeatType.DAILY -> {
                var candidate = nowZoned.toLocalDate().atTime(targetTime).atZone(zoneId)
                if (!candidate.isAfter(nowZoned)) {
                    candidate = candidate.plusDays(1)
                }
                candidate.toInstant().toEpochMilli()
            }

            RepeatType.WEEKLY, RepeatType.CUSTOM_DAYS -> {
                val allowedDays = parseIsoDays(repeatDays).ifEmpty {
                    setOf(nowZoned.dayOfWeek.value)
                }
                var candidateDate = nowZoned.toLocalDate()
                for (offset in 0..7) {
                    val date = candidateDate.plusDays(offset.toLong())
                    if (date.dayOfWeek.value in allowedDays) {
                        val candidate = date.atTime(targetTime).atZone(zoneId)
                        if (candidate.isAfter(nowZoned)) {
                            return candidate.toInstant().toEpochMilli()
                        }
                    }
                }
                // Fallback 7 days later
                nowZoned.toLocalDate().plusDays(7).atTime(targetTime).atZone(zoneId).toInstant().toEpochMilli()
            }
        }
    }

    fun formatTime(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    fun formatScheduleSubtitle(reminder: Reminder): String {
        val timeText = formatTime(reminder.hour, reminder.minute)
        val repeatText = formatRepeatSummary(reminder.repeatType, reminder.repeatDays)
        return "$timeText • $repeatText"
    }

    fun formatRepeatSummary(repeatType: RepeatType, repeatDays: String): String {
        return when (repeatType) {
            RepeatType.ONCE -> "Once"
            RepeatType.DAILY -> "Daily"
            RepeatType.WEEKLY, RepeatType.CUSTOM_DAYS -> {
                val days = parseIsoDays(repeatDays).sorted()
                when {
                    days.isEmpty() -> "Weekly"
                    days.size == 7 -> "Daily"
                    days.size == 1 -> fullDayName(days.first())
                    else -> days.joinToString(", ") { shortDayName(it) }
                }
            }
        }
    }

    fun shortDayName(isoDay: Int): String = when (DayOfWeek.of(isoDay)) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
    }

    fun fullDayName(isoDay: Int): String = when (DayOfWeek.of(isoDay)) {
        DayOfWeek.MONDAY -> "Monday"
        DayOfWeek.TUESDAY -> "Tuesday"
        DayOfWeek.WEDNESDAY -> "Wednesday"
        DayOfWeek.THURSDAY -> "Thursday"
        DayOfWeek.FRIDAY -> "Friday"
        DayOfWeek.SATURDAY -> "Saturday"
        DayOfWeek.SUNDAY -> "Sunday"
    }
}

