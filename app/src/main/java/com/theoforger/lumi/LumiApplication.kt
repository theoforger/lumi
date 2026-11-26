package com.theoforger.lumi

import android.app.Application

class LumiApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Starts reading the app snapshot and settings in the background, so they're usually
        // ready by the time the first frame is composed.
        container.start()
    }
}
