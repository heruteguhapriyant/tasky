package com.heruteguhapriyant.tasky.di

import android.content.Context
import com.heruteguhapriyant.tasky.data.local.TaskyDatabase
import com.heruteguhapriyant.tasky.data.local.dao.CategoryDao
import com.heruteguhapriyant.tasky.data.local.dao.GoalDao
import com.heruteguhapriyant.tasky.data.local.dao.ProjectDao
import com.heruteguhapriyant.tasky.data.local.dao.RecurringTaskDao
import com.heruteguhapriyant.tasky.data.local.dao.ReminderDao
import com.heruteguhapriyant.tasky.data.local.dao.TaskDao
import com.heruteguhapriyant.tasky.data.repository.CategoryRepositoryImpl
import com.heruteguhapriyant.tasky.data.repository.GoalRepositoryImpl
import com.heruteguhapriyant.tasky.data.repository.ProjectRepositoryImpl
import com.heruteguhapriyant.tasky.data.repository.RecurringTaskRepositoryImpl
import com.heruteguhapriyant.tasky.data.repository.ReminderRepositoryImpl
import com.heruteguhapriyant.tasky.data.repository.TaskRepositoryImpl
import com.heruteguhapriyant.tasky.data.worker.ReminderScheduler
import com.heruteguhapriyant.tasky.data.worker.WorkManagerReminderScheduler
import com.heruteguhapriyant.tasky.domain.repository.CategoryRepository
import com.heruteguhapriyant.tasky.domain.repository.GoalRepository
import com.heruteguhapriyant.tasky.domain.repository.ProjectRepository
import com.heruteguhapriyant.tasky.domain.repository.RecurringTaskRepository
import com.heruteguhapriyant.tasky.domain.repository.ReminderRepository
import com.heruteguhapriyant.tasky.domain.repository.SettingsRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideCategoryRepository(
        db: TaskyDatabase,
        categoryDao: CategoryDao,
        taskDao: TaskDao
    ): CategoryRepository {
        return CategoryRepositoryImpl(db, categoryDao, taskDao)
    }

    @Provides
    @Singleton
    fun provideTaskRepository(
        taskDao: TaskDao,
        recurringTaskDao: RecurringTaskDao
    ): TaskRepository {
        return TaskRepositoryImpl(taskDao, recurringTaskDao)
    }

    @Provides
    @Singleton
    fun provideReminderScheduler(
        @ApplicationContext context: Context
    ): ReminderScheduler {
        return WorkManagerReminderScheduler(context)
    }

    @Provides
    @Singleton
    fun provideReminderRepository(
        reminderDao: ReminderDao,
        settingsRepository: SettingsRepository,
        reminderScheduler: ReminderScheduler
    ): ReminderRepository {
        return ReminderRepositoryImpl(reminderDao, settingsRepository, reminderScheduler)
    }

    @Provides
    @Singleton
    fun provideRecurringTaskRepository(
        recurringTaskDao: RecurringTaskDao
    ): RecurringTaskRepository {
        return RecurringTaskRepositoryImpl(recurringTaskDao)
    }

    @Provides
    @Singleton
    fun provideGoalRepository(
        goalDao: GoalDao
    ): GoalRepository {
        return GoalRepositoryImpl(goalDao)
    }

    @Provides
    @Singleton
    fun provideProjectRepository(
        projectDao: ProjectDao
    ): ProjectRepository {
        return ProjectRepositoryImpl(projectDao)
    }
}
