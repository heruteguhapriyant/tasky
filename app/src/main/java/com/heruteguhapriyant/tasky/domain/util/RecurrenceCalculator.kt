package com.heruteguhapriyant.tasky.domain.util

import com.heruteguhapriyant.tasky.domain.model.RecurrenceFrequency
import com.heruteguhapriyant.tasky.domain.model.RecurringTask
import java.time.Instant
import java.time.ZoneId

object RecurrenceCalculator {

    /**
     * Computes the next dueDate (epoch millis UTC) for a recurring task after completion.
     * Returns null if the recurrence has an endDate and the next date would exceed it.
     */
    fun computeNextDueDateMillis(
        currentDueDateMillis: Long?,
        frequency: RecurrenceFrequency,
        interval: Int = 1,
        daysOfWeek: String = "",
        endDateMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val safeInterval = interval.coerceAtLeast(1).toLong()
        val baseMillis = currentDueDateMillis ?: nowMillis
        val baseZoned = Instant.ofEpochMilli(baseMillis).atZone(zoneId)

        val nextZoned = when (frequency) {
            RecurrenceFrequency.DAILY -> baseZoned.plusDays(safeInterval)

            RecurrenceFrequency.WEEKLY -> {
                val allowedDays = ReminderScheduleCalculator.parseIsoDays(daysOfWeek)
                if (allowedDays.isEmpty()) {
                    baseZoned.plusWeeks(safeInterval)
                } else {
                    var candidate = baseZoned.plusDays(1)
                    var found = false
                    for (step in 1..7) {
                        if (candidate.dayOfWeek.value in allowedDays) {
                            found = true
                            break
                        }
                        candidate = candidate.plusDays(1)
                    }
                    if (found) candidate else baseZoned.plusWeeks(safeInterval)
                }
            }

            RecurrenceFrequency.MONTHLY -> baseZoned.plusMonths(safeInterval)
        }

        val nextMillis = nextZoned.toInstant().toEpochMilli()
        if (endDateMillis != null && nextMillis > endDateMillis) {
            return null
        }
        return nextMillis
    }

    fun formatSummary(recurringTask: RecurringTask?): String {
        if (recurringTask == null || !recurringTask.isActive) return "Tidak berulang"
        val interval = recurringTask.interval.coerceAtLeast(1)
        return when (recurringTask.frequency) {
            RecurrenceFrequency.DAILY -> if (interval == 1) "Harian" else "Tiap $interval hari"
            RecurrenceFrequency.WEEKLY -> if (interval == 1) "Mingguan" else "Tiap $interval minggu"
            RecurrenceFrequency.MONTHLY -> if (interval == 1) "Bulanan" else "Tiap $interval bulan"
        }
    }
}

