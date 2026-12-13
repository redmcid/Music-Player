package com.redmcid.musicplayer

import android.app.Application
import android.os.Process

class MusicPlayerApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                CrashActivity.start(this, thread, error)
                Thread.sleep(250)
            } catch (_: Throwable) {
                // The crash screen is best-effort; always terminate cleanly afterward.
            } finally {
                Process.killProcess(Process.myPid())
            }
        }
    }
}
