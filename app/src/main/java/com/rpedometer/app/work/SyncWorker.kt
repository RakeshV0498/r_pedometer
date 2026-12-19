package com.rpedometer.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.data.Prefs
import com.rpedometer.app.data.Snapshot
import com.rpedometer.app.domain.StreakCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Keeps the home-screen widget and the notification banner fresh while the app is closed. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        val s = prefs.current()
        runCatching {
            val repo = HealthRepository(applicationContext)
            check(repo.availability() == HealthRepository.Availability.AVAILABLE && repo.hasCorePermissions())
            val today = LocalDate.now()
            val steps = repo.stepsPerDay(today.minusDays(120), today, s.stepSource)
            val rest = if (s.restDay in 1..7) DayOfWeek.of(s.restDay) else null
            val streak = StreakCalculator.compute(steps, s.dailyGoal, today, rest)
            val snap = Snapshot(steps[today] ?: 0L, s.dailyGoal, streak.current, System.currentTimeMillis())
            prefs.saveSnapshot(snap)
            StepWidget.refresh(applicationContext, snap)
            StepNotification.show(applicationContext, snap, s)
        }
        return Result.success()
    }

    companion object {
        fun schedule(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                "widget_sync", ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).build(),
            )
        }
    }
}
