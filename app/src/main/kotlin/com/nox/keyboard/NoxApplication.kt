package com.nox.keyboard

import android.app.Application
import com.nox.keyboard.diag.NoxCrashReporter

class NoxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Built-in crash reporter: saves crashes so they can be viewed in Settings → Crash Reports
        NoxCrashReporter.install(this)
        com.nox.keyboard.engine.BanglishLearner.init(this)
    }
}
