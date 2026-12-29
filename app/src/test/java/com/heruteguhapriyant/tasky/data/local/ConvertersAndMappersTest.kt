package com.heruteguhapriyant.tasky.data.local

import com.heruteguhapriyant.tasky.data.local.converter.Converters
import com.heruteguhapriyant.tasky.data.mapper.toDomain
import com.heruteguhapriyant.tasky.data.mapper.toEntity
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.GoalStatus
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.ProjectStatus
import com.heruteguhapriyant.tasky.domain.model.RecurrenceFrequency
import com.heruteguhapriyant.tasky.domain.model.RecurringTask
import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.model.RepeatType
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersAndMappersTest {

    private val converters = Converters()

    @Test
    fun converters_roundTripAndFallbacks() {
        assertEquals(GoalStatus.COMPLETED, converters.toGoalStatus(converters.fromGoalStatus(GoalStatus.COMPLETED)))
        assertEquals(GoalStatus.ACTIVE, converters.toGoalStatus("UNKNOWN"))

        assertEquals(ProjectStatus.ARCHIVED, converters.toProjectStatus(converters.fromProjectStatus(ProjectStatus.ARCHIVED)))
        assertEquals(ProjectStatus.ACTIVE, converters.toProjectStatus("UNKNOWN"))

        assertEquals(RepeatType.CUSTOM_DAYS, converters.toRepeatType(converters.fromRepeatType(RepeatType.CUSTOM_DAYS)))
        assertEquals(RepeatType.ONCE, converters.toRepeatType("UNKNOWN"))

        assertEquals(RecurrenceFrequency.WEEKLY, converters.toRecurrenceFrequency(converters.fromRecurrenceFrequency(RecurrenceFrequency.WEEKLY)))
        assertEquals(RecurrenceFrequency.DAILY, converters.toRecurrenceFrequency("UNKNOWN"))
    }

    @Test
    fun mappers_v2Models_roundTripCleanly() {
        val goal = Goal(id = 1, title = "Belajar Kotlin", description = "Target V2", targetDate = 12345L, status = GoalStatus.ACTIVE)
        assertEquals(goal, goal.toEntity().toDomain())

        val project = Project(id = 2, name = "Tasky App", description = "MVP+", goalId = 1, status = ProjectStatus.ACTIVE)
        assertEquals(project, project.toEntity().toDomain())

        val reminder = Reminder(
            id = 3,
            taskId = 10,
            title = "Belajar Kotlin",
            hour = 9,
            minute = 0,
            triggerAtMillis = 99999L,
            repeatType = RepeatType.CUSTOM_DAYS,
            repeatDays = "1,3,5",
            isEnabled = true
        )
        assertEquals(reminder, reminder.toEntity().toDomain())

        val recurring = RecurringTask(
            id = 4,
            taskId = 10,
            frequency = RecurrenceFrequency.WEEKLY,
            interval = 2,
            daysOfWeek = "1,4",
            endDate = 88888L,
            isActive = true
        )
        assertEquals(recurring, recurring.toEntity().toDomain())

        val task = Task(
            id = 10,
            title = "Task linked to project and goal",
            categoryId = 1,
            projectId = 2,
            goalId = 1,
            status = TaskStatus.TODO,
            priority = Priority.HIGH
        )
        assertEquals(task, task.toEntity().toDomain())
    }
}

