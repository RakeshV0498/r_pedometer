package com.rpedometer.app.work

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.rpedometer.app.MainActivity
import com.rpedometer.app.R
import com.rpedometer.app.data.Settings
import com.rpedometer.app.data.Snapshot
import com.rpedometer.app.domain.Estimates

/**
 * Persistent step banner in the notification shade. It is a normal ongoing notification
 * (no foreground service), refreshed when the app opens and by the background sync.
 */
object StepNotification {
    private const val ID = 42
    private const val CHANNEL = "live_steps"

    fun show(ctx: Context, snap: Snapshot, s: Settings) {
        if (!s.liveNotification) { hide(ctx); return }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        runCatching { ctx.getSystemService(NotificationManager::class.java).notify(ID, build(ctx, snap, s)) }
    }

    fun hide(ctx: Context) {
        runCatching { ctx.getSystemService(NotificationManager::class.java).cancel(ID) }
    }

    private fun build(ctx: Context, snap: Snapshot, s: Settings): Notification {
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
        val sub = "$pct%% of %,d · $dist $unit · $kcal kcal · 🔥${snap.streak}".format(snap.goal)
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
