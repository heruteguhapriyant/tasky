package com.heruteguhapriyant.tasky.data.local.converter

import androidx.room.TypeConverter
import com.heruteguhapriyant.tasky.domain.model.GoalStatus
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.model.ProjectStatus
import com.heruteguhapriyant.tasky.domain.model.RecurrenceFrequency
import com.heruteguhapriyant.tasky.domain.model.RepeatType
import com.heruteguhapriyant.tasky.domain.model.TaskStatus

class Converters {
    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String = status.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus = try {
        TaskStatus.valueOf(value)
    } catch (e: Exception) {
        TaskStatus.TODO
    }

    @TypeConverter
    fun fromPriority(priority: Priority): String = priority.name

    @TypeConverter
    fun toPriority(value: String): Priority = try {
        Priority.valueOf(value)
    } catch (e: Exception) {
        Priority.MEDIUM
    }

    @TypeConverter
    fun fromGoalStatus(status: GoalStatus): String = status.name

    @TypeConverter
    fun toGoalStatus(value: String): GoalStatus = try {
        GoalStatus.valueOf(value)
    } catch (e: Exception) {
        GoalStatus.ACTIVE
    }

    @TypeConverter
    fun fromProjectStatus(status: ProjectStatus): String = status.name

    @TypeConverter
    fun toProjectStatus(value: String): ProjectStatus = try {
        ProjectStatus.valueOf(value)
    } catch (e: Exception) {
        ProjectStatus.ACTIVE
    }

    @TypeConverter
    fun fromRepeatType(type: RepeatType): String = type.name

    @TypeConverter
    fun toRepeatType(value: String): RepeatType = try {
        RepeatType.valueOf(value)
    } catch (e: Exception) {
        RepeatType.ONCE
    }

    @TypeConverter
    fun fromRecurrenceFrequency(frequency: RecurrenceFrequency): String = frequency.name

    @TypeConverter
    fun toRecurrenceFrequency(value: String): RecurrenceFrequency = try {
        RecurrenceFrequency.valueOf(value)
    } catch (e: Exception) {
        RecurrenceFrequency.DAILY
    }
}
