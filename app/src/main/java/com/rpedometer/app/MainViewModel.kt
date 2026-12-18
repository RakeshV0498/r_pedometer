package com.rpedometer.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.data.Prefs
import com.rpedometer.app.data.Settings
import com.rpedometer.app.domain.ActivitySession
import com.rpedometer.app.domain.DayStats
import com.rpedometer.app.domain.Streak
import com.rpedometer.app.domain.StreakCalculator
import com.rpedometer.app.work.ReminderWorker
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val loading: Boolean = true,
    val availability: HealthRepository.Availability = HealthRepository.Availability.AVAILABLE,
    val hasPermission: Boolean = false,
    val settings: Settings = Settings(),
    val todaySteps: Long = 0,
    val todayDistanceMeters: Double = 0.0,
    val streak: Streak = Streak(0, 0, false),
    val history: List<DayStats> = emptyList(), // newest first, 35 days
    val sessions: List<ActivitySession> = emptyList(), // newest first, 35 days
    val error: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val repo = HealthRepository(app)
    /** Day the goal confetti already played, so it only fires once a day. */
    var confettiShownFor: LocalDate? = null
    private val prefs = Prefs(app)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val s = prefs.current()
            if (s.remindersEnabled) ReminderWorker.schedule(app, s.reminderHour)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val settings = prefs.current()
            val availability = repo.availability()
            if (availability != HealthRepository.Availability.AVAILABLE) {
                _state.update { it.copy(loading = false, availability = availability, settings = settings) }
                return@launch
            }
            if (!repo.hasCorePermissions()) {
                _state.update {
                    it.copy(loading = false, availability = availability, hasPermission = false, settings = settings)
                }
                return@launch
            }
            try {
                val today = LocalDate.now()
                val steps = repo.stepsPerDay(today.minusDays(364), today)
                val streak = StreakCalculator.compute(steps, settings.dailyGoal, today)
                val history = (0L until 35L).map { today.minusDays(it) }.map { DayStats(it, steps[it] ?: 0L) }
                val sessions = runCatching { repo.sessions(today.minusDays(34), today) }.getOrDefault(emptyList())
                val dist = runCatching { repo.distanceTodayMeters() }.getOrDefault(0.0)
                _state.value = UiState(
                    loading = false, availability = availability, hasPermission = true, settings = settings,
                    todaySteps = steps[today] ?: 0L, todayDistanceMeters = dist, streak = streak, history = history, sessions = sessions,
                )
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, hasPermission = true, settings = settings, error = e.message) }
            }
        }
    }

    fun setGoal(goal: Int) = viewModelScope.launch { prefs.setGoal(goal); refresh() }

    fun setReminders(enabled: Boolean) = viewModelScope.launch {
        prefs.setReminders(enabled)
        val s = prefs.current()
        if (enabled) ReminderWorker.schedule(getApplication(), s.reminderHour) else ReminderWorker.cancel(getApplication())
        refresh()
    }

    fun setReminderHour(hour: Int) = viewModelScope.launch {
        prefs.setReminderHour(hour)
        if (prefs.current().remindersEnabled) ReminderWorker.schedule(getApplication(), hour)
        refresh()
    }
}
