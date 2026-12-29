package com.heruteguhapriyant.tasky.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.heruteguhapriyant.tasky.data.local.TaskyDatabase
import com.heruteguhapriyant.tasky.data.local.dao.CategoryDao
import com.heruteguhapriyant.tasky.data.local.dao.GoalDao
import com.heruteguhapriyant.tasky.data.local.dao.ProjectDao
import com.heruteguhapriyant.tasky.data.local.dao.RecurringTaskDao
import com.heruteguhapriyant.tasky.data.local.dao.ReminderDao
import com.heruteguhapriyant.tasky.data.local.dao.TaskDao
import com.heruteguhapriyant.tasky.data.local.migration.DatabaseMigrations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    internal val DEFAULT_CATEGORIES = listOf(
        Triple("Study", "📚", false),
        Triple("Work", "💼", false),
        Triple("Programming", "💻", false),
        Triple("Personal", "👤", false),
        Triple("Finance", "💰", false),
        Triple("Health", "🏥", false),
        Triple("Other", "📁", true)
    )

    @Provides
    @Singleton
    fun provideTaskyDatabase(
        @ApplicationContext context: Context
    ): TaskyDatabase {
        return Room.databaseBuilder(
            context,
            TaskyDatabase::class.java,
            "tasky.db"
        )
            .addMigrations(DatabaseMigrations.MIGRATION_1_2)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    val now = System.currentTimeMillis()
                    DEFAULT_CATEGORIES.forEach { (name, icon, isSystem) ->
                        db.execSQL(
                            "INSERT OR IGNORE INTO categories (name, icon, isSystem, createdAt) VALUES (?, ?, ?, ?)",
                            arrayOf<Any>(name, icon, if (isSystem) 1 else 0, now)
                        )
                    }
                }
            })
            .build()
    }

    @Provides
    fun provideCategoryDao(database: TaskyDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideTaskDao(database: TaskyDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideGoalDao(database: TaskyDatabase): GoalDao = database.goalDao()

    @Provides
    fun provideProjectDao(database: TaskyDatabase): ProjectDao = database.projectDao()

    @Provides
    fun provideReminderDao(database: TaskyDatabase): ReminderDao = database.reminderDao()

    @Provides
    fun provideRecurringTaskDao(database: TaskyDatabase): RecurringTaskDao = database.recurringTaskDao()
}
