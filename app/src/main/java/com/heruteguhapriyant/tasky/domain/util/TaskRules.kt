package com.heruteguhapriyant.tasky.domain.util

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

object TaskRules {
    /**
     * PRD 4.1 & 4.3:
     * - Deadline tanpa jam (hasDueTime = false) dianggap jatuh tempo pada 23:59:59 waktu lokal di tanggal tersebut.
     * - Overdue jika status != COMPLETED dan dueDate != null dan deadline efektif sudah lewat.
     */
    fun getEffectiveDeadlineMillis(
        dueDate: Long,
        hasDueTime: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (hasDueTime) return dueDate
        val localDate = Instant.ofEpochMilli(dueDate).atZone(zoneId).toLocalDate()
        return localDate.atTime(LocalTime.of(23, 59, 59, 999_000_000))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun isOverdue(
        dueDate: Long?,
        hasDueTime: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (dueDate == null) return false
        return getEffectiveDeadlineMillis(dueDate, hasDueTime, zoneId) < nowMillis
    }
}

