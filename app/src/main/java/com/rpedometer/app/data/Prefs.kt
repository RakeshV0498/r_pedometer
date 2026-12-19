package com.rpedometer.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

data class Settings(
    val dailyGoal: Int = 8000,
    val remindersEnabled: Boolean = true,
    val reminderHour: Int = 19,
    val onboarded: Boolean = false,
    val name: String = "",
    val heightCm: Int = 170,
    val weightKg: Int = 70,
    val useMiles: Boolean = false,
    /** 0 = none, 1..7 = java.time.DayOfWeek value (Mon..Sun) that never breaks the streak. */
    val restDay: Int = 0,
    /** 0 = system, 1 = light, 2 = dark. */
    val themeMode: Int = 1,
    /** 0 = automatic (daily goal x 7). */
    val weeklyStepGoal: Int = 0,
    /** Weekly active goal in estimated heart points (WHO suggests 150). */
    val weeklyPointsGoal: Int = 150,
    /** Persistent notification-bar step counter. */
    val liveNotification: Boolean = true,
    /** Package name of the step source to use; empty = Health Connect's merged total. */
    val stepSource: String = "",
)

/** Last known numbers, shown by the home-screen widget. */
data class Snapshot(val steps: Long = 0, val goal: Int = 8000, val streak: Int = 0, val updated: Long = 0)

class Prefs(private val context: Context) {
    private val goal = intPreferencesKey("goal")
    private val remind = booleanPreferencesKey("remind")
    private val hour = intPreferencesKey("hour")
    private val onboarded = booleanPreferencesKey("onboarded")
    private val name = stringPreferencesKey("name")
    private val height = intPreferencesKey("height")
    private val weight = intPreferencesKey("weight")
    private val miles = booleanPreferencesKey("miles")
    private val rest = intPreferencesKey("rest")
    private val theme = intPreferencesKey("theme_v2")
    private val wSteps = intPreferencesKey("w_steps")
    private val wPoints = intPreferencesKey("w_points")
    private val live = booleanPreferencesKey("live_notif")
    private val source = stringPreferencesKey("step_source")
    private val sSteps = longPreferencesKey("snap_steps")
    private val sGoal = intPreferencesKey("snap_goal")
    private val sStreak = intPreferencesKey("snap_streak")
    private val sTime = longPreferencesKey("snap_time")

    val settings: Flow<Settings> = context.store.data.map {
        val d = Settings()
        Settings(
            it[goal] ?: d.dailyGoal, it[remind] ?: d.remindersEnabled, it[hour] ?: d.reminderHour,
            it[onboarded] ?: false, it[name] ?: "", it[height] ?: d.heightCm, it[weight] ?: d.weightKg,
            it[miles] ?: false, it[rest] ?: 0, it[theme] ?: d.themeMode,
            it[wSteps] ?: 0, it[wPoints] ?: d.weeklyPointsGoal,
            it[live] ?: true, it[source] ?: "",
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun save(s: Settings) {
        context.store.edit {
            it[goal] = s.dailyGoal; it[remind] = s.remindersEnabled; it[hour] = s.reminderHour
            it[onboarded] = s.onboarded; it[name] = s.name; it[height] = s.heightCm; it[weight] = s.weightKg
            it[miles] = s.useMiles; it[rest] = s.restDay; it[theme] = s.themeMode
            it[wSteps] = s.weeklyStepGoal; it[wPoints] = s.weeklyPointsGoal
            it[live] = s.liveNotification; it[source] = s.stepSource
        }
    }

    suspend fun saveSnapshot(s: Snapshot) {
        context.store.edit {
            it[sSteps] = s.steps; it[sGoal] = s.goal; it[sStreak] = s.streak; it[sTime] = s.updated
        }
    }

    suspend fun snapshot(): Snapshot {
        val p = context.store.data.first()
        return Snapshot(p[sSteps] ?: 0, p[sGoal] ?: 8000, p[sStreak] ?: 0, p[sTime] ?: 0)
    }
}
