package com.rpedometer.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.data.Prefs
import com.rpedometer.app.data.Settings
import com.rpedometer.app.data.Snapshot
import com.rpedometer.app.domain.ActivitySession
import com.rpedometer.app.domain.Derived
import com.rpedometer.app.domain.HeartStats
import com.rpedometer.app.work.ReminderWorker
import com.rpedometer.app.work.StepNotificationService
import com.rpedometer.app.work.StepWidget
import com.rpedometer.app.work.SyncWorker
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val loading: Boolean = true,
    val settingsLoaded: Boolean = false,
    val availability: HealthRepository.Availability = HealthRepository.Availability.AVAILABLE,
    val hasPermission: Boolean = false,
    val hasExtras: Boolean = false,
    val settings: Settings = Settings(),
    val stepsByDay: Map<LocalDate, Long> = emptyMap(), // up to 365 days
    val todayDistanceMeters: Double = 0.0,
    val activeKcal: Double = 0.0,
    val hourly: List<Long> = emptyList(),
    val heart: HeartStats? = null,
    val sleep: Duration? = null,
    val sessions: List<ActivitySession> = emptyList(), // newest first, 35 days
    val sources: List<HealthRepository.StepSource> = emptyList(),
    val mergedToday: Long = 0L,
    val error: String? = null,
) {
    val todaySteps: Long get() = stepsByDay[LocalDate.now()] ?: 0L
    val derived: Derived by lazy { Derived.compute(stepsByDay, sessions, settings) }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val repo = HealthRepository(app)
    private val prefs = Prefs(app)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Day the goal confetti already played, so it only fires once a day. */
    var confettiShownFor: LocalDate? = null

    init {
        viewModelScope.launch {
            prefs.settings.collect { s -> _state.update { it.copy(settings = s, settingsLoaded = true) } }
        }
        viewModelScope.launch {
            val s = prefs.current()
            if (s.remindersEnabled) ReminderWorker.schedule(app, s.reminderHour)
            SyncWorker.schedule(app)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val availability = repo.availability()
            if (availability != HealthRepository.Availability.AVAILABLE) {
                _state.update { it.copy(loading = false, availability = availability) }
                return@launch
            }
            if (!repo.hasCorePermissions()) {
                _state.update { it.copy(loading = false, availability = availability, hasPermission = false) }
                return@launch
            }
            try {
                val today = LocalDate.now()
                val s = prefs.current()
                val steps = repo.stepsPerDay(today.minusDays(364), today, s.stepSource)
                val sessions = runCatching { repo.sessions(today.minusDays(34), today) }.getOrDefault(emptyList())
                val extras = runCatching { repo.hasExtraPermissions() }.getOrDefault(false)
                val next = UiState(
                    loading = false, settingsLoaded = true, availability = availability,
                    hasPermission = true, hasExtras = extras, settings = s, stepsByDay = steps,
                    todayDistanceMeters = runCatching { repo.distanceTodayMeters() }.getOrDefault(0.0),
                    activeKcal = runCatching { repo.activeCaloriesToday() }.getOrDefault(0.0),
                    hourly = runCatching { repo.stepsByHourToday(s.stepSource) }.getOrDefault(emptyList()),
                    heart = runCatching { repo.heartRateToday() }.getOrNull(),
                    sleep = runCatching { repo.sleepLastNight() }.getOrNull(),
                    sessions = sessions,
                    sources = runCatching { repo.stepSourcesToday() }.getOrDefault(emptyList()),
                    mergedToday = runCatching { repo.stepsPerDay(today, today)[today] ?: 0L }.getOrDefault(0L),
                )
                _state.value = next
                val snap = Snapshot(next.todaySteps, s.dailyGoal, next.derived.streak.current, System.currentTimeMillis())
                prefs.saveSnapshot(snap)
                StepWidget.refresh(getApplication(), snap)
                if (s.liveNotification) StepNotificationService.start(getApplication()) else StepNotificationService.stop(getApplication())
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, hasPermission = true, error = e.message) }
            }
        }
    }

    /** Change settings. Pass [recompute] when the change affects streaks/XP (goal, rest day). */
    fun update(recompute: Boolean = false, f: (Settings) -> Settings) {
        viewModelScope.launch {
            val old = prefs.current()
            val new = f(old)
            prefs.save(new)
            val app = getApplication<Application>()
            if (new.remindersEnabled && (!old.remindersEnabled || old.reminderHour != new.reminderHour)) {
                ReminderWorker.schedule(app, new.reminderHour)
            } else if (!new.remindersEnabled && old.remindersEnabled) ReminderWorker.cancel(app)
            if (new.liveNotification != old.liveNotification) {
                if (new.liveNotification && _state.value.hasPermission) StepNotificationService.start(app)
                else StepNotificationService.stop(app)
            }
            if (recompute) {
                _state.update { it.copy(settings = new) } // new Derived is computed lazily from the copy
                refresh()
            }
        }
    }
}
