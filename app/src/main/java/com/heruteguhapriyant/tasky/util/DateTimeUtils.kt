package com.heruteguhapriyant.tasky.util

import com.heruteguhapriyant.tasky.domain.util.TaskRules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private fun timeFormatter(): DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    private fun dateFormatter(): DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault())

    private fun fullDateTimeFormatter(): DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM dd, yyyy - HH:mm", Locale.getDefault())

    fun formatTime(epochMillis: Long?, zoneId: ZoneId = ZoneId.systemDefault()): String {
        if (epochMillis == null) return ""
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(timeFormatter())
    }

    fun formatDate(epochMillis: Long?, zoneId: ZoneId = ZoneId.systemDefault()): String {
        if (epochMillis == null) return ""
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(dateFormatter())
    }

    fun formatFullDateTime(
        epochMillis: Long?,
        hasDueTime: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        if (epochMillis == null) return "Tanpa deadline"
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return if (hasDueTime) {
            zoned.format(fullDateTimeFormatter())
        } else {
            zoned.format(dateFormatter())
        }
    }

    fun isToday(epochMillis: Long?, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (epochMillis == null) return false
        val taskDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return taskDate == LocalDate.now(zoneId)
    }

    fun isUpcoming(epochMillis: Long?, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (epochMillis == null) return false
        val taskDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return taskDate.isAfter(LocalDate.now(zoneId))
    }

    fun isOverdue(
        epochMillis: Long?,
        hasDueTime: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        return TaskRules.isOverdue(epochMillis, hasDueTime, nowMillis, zoneId)
    }
}
