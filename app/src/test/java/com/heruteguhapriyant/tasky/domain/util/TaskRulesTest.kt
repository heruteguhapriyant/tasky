package com.heruteguhapriyant.tasky.domain.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TaskRulesTest {

    private val testZone: ZoneId = ZoneId.of("Asia/Jakarta")

    @Test
    fun isOverdue_nullDueDate_returnsFalse() {
        assertFalse(TaskRules.isOverdue(dueDate = null, hasDueTime = false, nowMillis = 1_000_000L, zoneId = testZone))
    }

    @Test
    fun isOverdue_dateOnly_beforeEndOfDay_returnsFalse() {
        val dueDate = LocalDate.of(2026, 6, 15).atStartOfDay(testZone).toInstant().toEpochMilli()
        val nowSameDayEvening = LocalDateTime.of(2026, 6, 15, 23, 59, 59)
            .atZone(testZone).toInstant().toEpochMilli()

        assertFalse(TaskRules.isOverdue(dueDate, hasDueTime = false, nowMillis = nowSameDayEvening, zoneId = testZone))
    }

    @Test
    fun isOverdue_dateOnly_nextDayMidnight_returnsTrue() {
        val dueDate = LocalDate.of(2026, 6, 15).atStartOfDay(testZone).toInstant().toEpochMilli()
        val nowNextDay = LocalDateTime.of(2026, 6, 16, 0, 0, 0)
            .atZone(testZone).toInstant().toEpochMilli()

        assertTrue(TaskRules.isOverdue(dueDate, hasDueTime = false, nowMillis = nowNextDay, zoneId = testZone))
    }

    @Test
    fun isOverdue_withTime_comparesExactTime() {
        val dueDate = LocalDateTime.of(2026, 6, 15, 14, 0, 0).atZone(testZone).toInstant().toEpochMilli()
        val oneMinuteBefore = LocalDateTime.of(2026, 6, 15, 13, 59, 0).atZone(testZone).toInstant().toEpochMilli()
        val oneMinuteAfter = LocalDateTime.of(2026, 6, 15, 14, 1, 0).atZone(testZone).toInstant().toEpochMilli()

        assertFalse(TaskRules.isOverdue(dueDate, hasDueTime = true, nowMillis = oneMinuteBefore, zoneId = testZone))
        assertTrue(TaskRules.isOverdue(dueDate, hasDueTime = true, nowMillis = oneMinuteAfter, zoneId = testZone))
    }
}

