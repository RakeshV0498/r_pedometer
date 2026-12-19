package com.rpedometer.app.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.rpedometer.app.MainActivity
import com.rpedometer.app.R
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.data.Prefs
import com.rpedometer.app.data.Settings
import com.rpedometer.app.data.Snapshot
import com.rpedometer.app.domain.Estimates
import com.rpedometer.app.domain.StreakCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Keeps a live step banner in the notification shade, like other pedometer apps.
 * It shows the same Health Connect number as the app and refreshes every two minutes.
 */
class StepNotificationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = Prefs(this)
        val (snap, settings) = runBlocking { prefs.snapshot() to prefs.current() }
        try {
            val n = build(this, snap, settings)
            if (Build.VERSION.SDK_INT >= 34) {
                ServiceCompat.startForeground(this, ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
            } else startForeground(ID, n)
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (job == null) job = scope.launch {
            while (isActive) {
                refresh()
                delay(120_000)
            }
        }
        // Not sticky: if the system kills us, the app restarts the banner next time it opens.
        // A sticky restart could run without the permissions Android 14+ requires and crash.
        return START_NOT_STICKY
    }

    private suspend fun refresh() {
        val prefs = Prefs(this)
        val s = prefs.current()
        if (!s.liveNotification) { stopSelf(); return }
        runCatching {
            val repo = HealthRepository(this)
            check(repo.availability() == HealthRepository.Availability.AVAILABLE && repo.hasCorePermissions())
            val today = LocalDate.now()
            val steps = repo.stepsPerDay(today.minusDays(60), today, s.stepSource)
            val rest = if (s.restDay in 1..7) DayOfWeek.of(s.restDay) else null
            val streak = StreakCalculator.compute(steps, s.dailyGoal, today, rest)
            val snap = Snapshot(steps[today] ?: 0L, s.dailyGoal, streak.current, System.currentTimeMillis())
            prefs.saveSnapshot(snap)
            StepWidget.refresh(this, snap)
            getSystemService(NotificationManager::class.java).notify(ID, build(this, snap, s))
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ID = 42
        private const val CHANNEL = "live_steps"

        /** Android 14+ only allows a health foreground service when Physical activity access is granted. */
        fun canRun(ctx: Context): Boolean =
            Build.VERSION.SDK_INT < 34 ||
                ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACTIVITY_RECOGNITION) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED

        fun start(ctx: Context) {
            if (!canRun(ctx)) return
            try { ContextCompat.startForegroundService(ctx, Intent(ctx, StepNotificationService::class.java)) } catch (_: Exception) { }
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, StepNotificationService::class.java))
        }

        fun build(ctx: Context, snap: Snapshot, s: Settings): Notification {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Live step counter", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Shows today's steps in the notification bar"
                    setShowBadge(false)
                }
            )
            val pct = (snap.steps * 100 / snap.goal.coerceAtLeast(1)).toInt()
            val km = Estimates.distanceKm(snap.steps, 0.0, s.heightCm)
            val (dist, unit) = Estimates.distanceLabel(km, s.useMiles)
            val kcal = Estimates.calories(km, s.weightKg, 0.0)
            val title = "%,d steps".format(snap.steps)
            val sub = "$pct% of %,d · $dist $unit · $kcal kcal · 🔥${snap.streak}".format(snap.goal)
            val rv = RemoteViews(ctx.packageName, R.layout.notification_steps).apply {
                setTextViewText(R.id.n_title, title)
                setTextViewText(R.id.n_sub, sub)
                setProgressBar(R.id.n_progress, 100, pct.coerceIn(0, 100), false)
            }
            val open = PendingIntent.getActivity(
                ctx, 1, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_walk)
                .setContentTitle(title).setContentText(sub)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(rv)
                .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(open)
                .build()
        }
    }
}
