package com.rpedometer.app

import android.app.Application
import android.content.Context
import java.io.File

/** Saves the stack trace of any crash so the next launch can show it. */
class StepApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                crashFile(this).writeText("Thread: ${t.name}\n" + android.util.Log.getStackTraceString(e).take(6000))
            }
            previous?.uncaughtException(t, e)
        }
    }

    companion object {
        fun crashFile(ctx: Context) = File(ctx.filesDir, "last_crash.txt")
    }
}
