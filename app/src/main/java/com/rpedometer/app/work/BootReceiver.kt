package com.rpedometer.app.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rpedometer.app.data.Prefs
import kotlinx.coroutines.runBlocking

/** Restores the live step banner after a reboot. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val s = runBlocking { Prefs(context).current() }
        if (s.liveNotification && s.onboarded) StepNotificationService.start(context)
    }
}
