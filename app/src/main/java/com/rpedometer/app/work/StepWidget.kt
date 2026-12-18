package com.rpedometer.app.work

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.rpedometer.app.MainActivity
import com.rpedometer.app.R
import com.rpedometer.app.data.Prefs
import com.rpedometer.app.data.Snapshot
import kotlinx.coroutines.runBlocking

/** Home-screen widget showing today's steps, goal progress and streak. */
class StepWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val snap = runBlocking { Prefs(context).snapshot() }
        ids.forEach { manager.updateAppWidget(it, views(context, snap)) }
    }

    companion object {
        fun views(ctx: Context, s: Snapshot): RemoteViews = RemoteViews(ctx.packageName, R.layout.widget_steps).apply {
            setTextViewText(R.id.w_steps, "%,d".format(s.steps))
            setTextViewText(R.id.w_goal, "of %,d steps".format(s.goal))
            setProgressBar(R.id.w_progress, 100, (s.steps * 100 / s.goal.coerceAtLeast(1)).toInt().coerceIn(0, 100), false)
            setTextViewText(R.id.w_streak, "🔥 ${s.streak}-day streak")
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            setOnClickPendingIntent(R.id.w_root, open)
        }

        fun refresh(ctx: Context, s: Snapshot) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, StepWidget::class.java))
            ids.forEach { mgr.updateAppWidget(it, views(ctx, s)) }
        }
    }
}
