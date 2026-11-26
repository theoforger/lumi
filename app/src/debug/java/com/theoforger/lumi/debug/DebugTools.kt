package com.theoforger.lumi.debug

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.metrics.performance.JankStats

/** Debug-build-only tooling. The no-op twin for every other build type lives in src/nonDebug. */
internal object DebugTools {
    private const val TAG = "LumiJank"

    /** Logs every janky frame (with any UI state recorded via PerformanceMetricsState) to logcat. */
    fun install(activity: ComponentActivity) {
        val jankStats = JankStats.createAndTrack(activity.window) { frame ->
            if (frame.isJank) Log.d(TAG, frame.toString())
        }
        activity.lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> jankStats.isTrackingEnabled = true
                    Lifecycle.Event.ON_PAUSE -> jankStats.isTrackingEnabled = false
                    else -> Unit
                }
            }
        )
    }
}
