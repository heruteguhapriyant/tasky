package com.heruteguhapriyant.tasky.domain.repository

import com.heruteguhapriyant.tasky.domain.model.RepeatType
import com.heruteguhapriyant.tasky.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getThemeMode(): Flow<ThemeMode>
    suspend fun setThemeMode(themeMode: ThemeMode)

    fun isOnboardingCompleted(): Flow<Boolean>
    suspend fun setOnboardingCompleted(completed: Boolean)

    fun getLastUsedCategoryId(): Flow<Int?>
    suspend fun setLastUsedCategoryId(categoryId: Int)

    fun isRemindersEnabled(): Flow<Boolean>
    suspend fun setRemindersEnabled(enabled: Boolean)

    fun getDefaultReminderTime(): Flow<Pair<Int, Int>>
    suspend fun setDefaultReminderTime(hour: Int, minute: Int)

    fun getDefaultReminderRepeat(): Flow<RepeatType>
    suspend fun setDefaultReminderRepeat(repeatType: RepeatType)
}
