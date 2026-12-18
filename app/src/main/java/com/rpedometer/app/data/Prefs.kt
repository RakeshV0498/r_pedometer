package com.rpedometer.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

data class Settings(
    val dailyGoal: Int = 8000,
    val remindersEnabled: Boolean = true,
    val reminderHour: Int = 19,
)

class Prefs(private val context: Context) {
    private val goalKey = intPreferencesKey("goal")
    private val remindKey = booleanPreferencesKey("remind")
    private val hourKey = intPreferencesKey("hour")

    val settings: Flow<Settings> = context.store.data.map {
        Settings(it[goalKey] ?: 8000, it[remindKey] ?: true, it[hourKey] ?: 19)
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setGoal(goal: Int) = context.store.edit { it[goalKey] = goal }
    suspend fun setReminders(enabled: Boolean) = context.store.edit { it[remindKey] = enabled }
    suspend fun setReminderHour(hour: Int) = context.store.edit { it[hourKey] = hour }
}
