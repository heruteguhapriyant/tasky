package com.heruteguhapriyant.tasky.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.heruteguhapriyant.tasky.data.local.converter.Converters
import com.heruteguhapriyant.tasky.data.local.dao.CategoryDao
import com.heruteguhapriyant.tasky.data.local.dao.GoalDao
import com.heruteguhapriyant.tasky.data.local.dao.ProjectDao
import com.heruteguhapriyant.tasky.data.local.dao.RecurringTaskDao
import com.heruteguhapriyant.tasky.data.local.dao.ReminderDao
import com.heruteguhapriyant.tasky.data.local.dao.TaskDao
import com.heruteguhapriyant.tasky.data.local.entity.CategoryEntity
import com.heruteguhapriyant.tasky.data.local.entity.GoalEntity
import com.heruteguhapriyant.tasky.data.local.entity.ProjectEntity
import com.heruteguhapriyant.tasky.data.local.entity.RecurringTaskEntity
import com.heruteguhapriyant.tasky.data.local.entity.ReminderEntity
import com.heruteguhapriyant.tasky.data.local.entity.TaskEntity

@Database(
    entities = [
        TaskEntity::class,
        CategoryEntity::class,
        GoalEntity::class,
        ProjectEntity::class,
        ReminderEntity::class,
        RecurringTaskEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TaskyDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun taskDao(): TaskDao
    abstract fun goalDao(): GoalDao
    abstract fun projectDao(): ProjectDao
    abstract fun reminderDao(): ReminderDao
    abstract fun recurringTaskDao(): RecurringTaskDao
}
