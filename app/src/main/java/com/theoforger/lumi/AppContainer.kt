package com.theoforger.lumi

import android.app.Application
import android.content.Context
import android.content.pm.LauncherApps
import android.os.UserManager
import com.theoforger.lumi.core.apps.AppLauncher
import com.theoforger.lumi.core.apps.AppRepository
import com.theoforger.lumi.core.apps.FileAppSnapshotStore
import com.theoforger.lumi.core.apps.LauncherAppSource
import com.theoforger.lumi.core.haptics.Haptics
import com.theoforger.lumi.core.haptics.HapticsLevel
import com.theoforger.lumi.core.haptics.defaultHapticsLevel
import com.theoforger.lumi.core.settings.SettingsStore
import com.theoforger.lumi.core.ui.WallpaperTextColor
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Manual DI: one instance per process, owned by [LumiApplication]. Everything is lazy so nothing
 * is built before it's needed; [start] kicks off the background work the first frame benefits from.
 */
class AppContainer(private val app: Application) {
    /** Process-lifetime scope. A launcher's process is effectively always alive. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val io = Dispatchers.IO

    val settingsStore: SettingsStore by lazy {
        SettingsStore.create(app, CoroutineScope(SupervisorJob() + io))
    }

    val appRepository: AppRepository by lazy {
        AppRepository(
            source = LauncherAppSource(app),
            snapshotStore = FileAppSnapshotStore(File(app.noBackupFilesDir, "app_snapshot.json")),
            scope = appScope,
            ioDispatcher = io
        )
    }

    val appLauncher: AppLauncher by lazy {
        AppLauncher(app.getSystemService(LauncherApps::class.java), app.getSystemService(UserManager::class.java))
    }

    /**
     * The effective level is the user's choice, or the capability-based default. Until both are
     * known (a few ms after start) it's *Subtle*, the safe middle.
     */
    val haptics: Haptics by lazy {
        val level = MutableStateFlow(HapticsLevel.Subtle)
        appScope.launch(io) {
            val default = defaultHapticsLevel(app)
            settingsStore.settings.collect { level.value = it.haptics ?: default }
        }
        Haptics(level)
    }

    val wallpaperTextColor: WallpaperTextColor by lazy { WallpaperTextColor(app, appScope, io) }

    fun start() {
        appRepository.start()
        wallpaperTextColor.start()
        haptics
        appScope.launch(io) { settingsStore.recordFirstRunIfNeeded(System.currentTimeMillis()) }
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as LumiApplication).container
