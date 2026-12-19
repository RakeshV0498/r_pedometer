package com.rpedometer.app.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rpedometer.app.MainActivity
import com.rpedometer.app.R
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.data.Prefs
import com.rpedometer.app.domain.Motivation
import com.rpedometer.app.domain.StreakCalculator
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Daily nudge: only fires if today's goal has not been reached yet. */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val settings = Prefs(applicationContext).current()
        if (!settings.remindersEnabled) return Result.success()

        val repo = HealthRepository(applicationContext)
        var title = "Time for a walk 🚶"
        var text = "Don't forget to move today — your streak is counting on you."

        runCatching {
            check(repo.availability() == HealthRepository.Availability.AVAILABLE && repo.hasCorePermissions())
            val today = LocalDate.now()
            val steps = repo.stepsPerDay(today.minusDays(60), today, settings.stepSource)
            val todaySteps = steps[today] ?: 0L
            if (todaySteps >= settings.dailyGoal) return Result.success() // already done, stay quiet
            val rest = if (settings.restDay in 1..7) java.time.DayOfWeek.of(settings.restDay) else null
            if (today.dayOfWeek == rest) return Result.success() // rest day: no nagging
            val streak = StreakCalculator.compute(steps, settings.dailyGoal, today, rest)
            title = if (streak.current > 0) "Protect your ${streak.current}-day streak 🔥" else "Start a streak today 🚶"
            text = Motivation.message(todaySteps, settings.dailyGoal, streak, LocalDateTime.now().hour)
        } // on failure (e.g. no background permission) the generic nudge is used

        notify(title, text)
        return Result.success()
    }

    private fun notify(title: String, text: String) {
        val ctx = applicationContext
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Daily reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        nm.notify(
            1,
            NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_walk)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }

    companion object {
        private const val CHANNEL = "reminders"
        private const val WORK = "daily_reminder"

        fun schedule(ctx: Context, hour: Int) {
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(hour, 0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(Duration.between(now, next))
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun cancel(ctx: Context) = WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
    }
}
