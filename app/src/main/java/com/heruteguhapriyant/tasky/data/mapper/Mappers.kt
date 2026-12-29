package com.heruteguhapriyant.tasky.data.mapper

import com.heruteguhapriyant.tasky.data.local.entity.CategoryEntity
import com.heruteguhapriyant.tasky.data.local.entity.GoalEntity
import com.heruteguhapriyant.tasky.data.local.entity.ProjectEntity
import com.heruteguhapriyant.tasky.data.local.entity.RecurringTaskEntity
import com.heruteguhapriyant.tasky.data.local.entity.ReminderEntity
import com.heruteguhapriyant.tasky.data.local.entity.TaskEntity
import com.heruteguhapriyant.tasky.domain.model.Category
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.RecurringTask
import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.model.Task

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    icon = icon,
    isSystem = isSystem,
    createdAt = createdAt
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    icon = icon,
    isSystem = isSystem,
    createdAt = createdAt
)

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title,
    description = description,
    categoryId = categoryId,
    projectId = projectId,
    goalId = goalId,
    status = status,
    priority = priority,
    dueDate = dueDate,
    hasDueTime = hasDueTime,
    createdAt = createdAt,
    updatedAt = updatedAt,
    completedAt = completedAt
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = description,
    categoryId = categoryId,
    projectId = projectId,
    goalId = goalId,
    status = status,
    priority = priority,
    dueDate = dueDate,
    hasDueTime = hasDueTime,
    createdAt = createdAt,
    updatedAt = updatedAt,
    completedAt = completedAt
)

fun GoalEntity.toDomain(): Goal = Goal(
    id = id,
    title = title,
    description = description,
    targetDate = targetDate,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Goal.toEntity(): GoalEntity = GoalEntity(
    id = id,
    title = title,
    description = description,
    targetDate = targetDate,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ProjectEntity.toDomain(): Project = Project(
    id = id,
    name = name,
    description = description,
    goalId = goalId,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Project.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    name = name,
    description = description,
    goalId = goalId,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ReminderEntity.toDomain(): Reminder = Reminder(
    id = id,
    taskId = taskId,
    title = title,
    hour = hour,
    minute = minute,
    triggerAtMillis = triggerAtMillis,
    repeatType = repeatType,
    repeatDays = repeatDays,
    isEnabled = isEnabled,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Reminder.toEntity(): ReminderEntity = ReminderEntity(
    id = id,
    taskId = taskId,
    title = title,
    hour = hour,
    minute = minute,
    triggerAtMillis = triggerAtMillis,
    repeatType = repeatType,
    repeatDays = repeatDays,
    isEnabled = isEnabled,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun RecurringTaskEntity.toDomain(): RecurringTask = RecurringTask(
    id = id,
    taskId = taskId,
    frequency = frequency,
    interval = interval,
    daysOfWeek = daysOfWeek,
    endDate = endDate,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun RecurringTask.toEntity(): RecurringTaskEntity = RecurringTaskEntity(
    id = id,
    taskId = taskId,
    frequency = frequency,
    interval = interval,
    daysOfWeek = daysOfWeek,
    endDate = endDate,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)
