package com.heruteguhapriyant.tasky.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.heruteguhapriyant.tasky.domain.model.RepeatType
import com.heruteguhapriyant.tasky.domain.model.ThemeMode
import com.heruteguhapriyant.tasky.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_LAST_USED_CATEGORY_ID = intPreferencesKey("last_used_category_id")
        val KEY_REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val KEY_DEFAULT_REMINDER_HOUR = intPreferencesKey("default_reminder_hour")
        val KEY_DEFAULT_REMINDER_MINUTE = intPreferencesKey("default_reminder_minute")
        val KEY_DEFAULT_REMINDER_REPEAT = stringPreferencesKey("default_reminder_repeat")
    }

    override fun getThemeMode(): Flow<ThemeMode> {
        return dataStore.data.map { preferences ->
            val modeStr = preferences[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name
            try {
                ThemeMode.valueOf(modeStr)
            } catch (e: Exception) {
                ThemeMode.SYSTEM
            }
        }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = themeMode.name
        }
    }

    override fun isOnboardingCompleted(): Flow<Boolean> {
        return dataStore.data.map { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] ?: false
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    override fun getLastUsedCategoryId(): Flow<Int?> {
        return dataStore.data.map { preferences ->
            preferences[KEY_LAST_USED_CATEGORY_ID]
        }
    }

    override suspend fun setLastUsedCategoryId(categoryId: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_LAST_USED_CATEGORY_ID] = categoryId
        }
    }

    override fun isRemindersEnabled(): Flow<Boolean> {
        return dataStore.data.map { preferences ->
            preferences[KEY_REMINDERS_ENABLED] ?: true
        }
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_REMINDERS_ENABLED] = enabled
        }
    }

    override fun getDefaultReminderTime(): Flow<Pair<Int, Int>> {
        return dataStore.data.map { preferences ->
            val hour = (preferences[KEY_DEFAULT_REMINDER_HOUR] ?: 9).coerceIn(0, 23)
            val minute = (preferences[KEY_DEFAULT_REMINDER_MINUTE] ?: 0).coerceIn(0, 59)
            hour to minute
        }
    }

    override suspend fun setDefaultReminderTime(hour: Int, minute: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_REMINDER_HOUR] = hour.coerceIn(0, 23)
            preferences[KEY_DEFAULT_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    override fun getDefaultReminderRepeat(): Flow<RepeatType> {
        return dataStore.data.map { preferences ->
            val str = preferences[KEY_DEFAULT_REMINDER_REPEAT] ?: RepeatType.DAILY.name
            try {
                RepeatType.valueOf(str)
            } catch (e: Exception) {
                RepeatType.DAILY
            }
        }
    }

    override suspend fun setDefaultReminderRepeat(repeatType: RepeatType) {
        dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_REMINDER_REPEAT] = repeatType.name
        }
    }
}
