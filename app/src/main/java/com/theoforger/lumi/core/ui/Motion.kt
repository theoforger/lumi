package com.theoforger.lumi.core.ui

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext

/**
 * Shared motion specs (PLAN §5.3). Springs only; no fixed durations except opacity crossfades.
 * With the system "Remove animations" setting on, every spec becomes an instant [snap].
 */
@Immutable
class Motion private constructor(val reduced: Boolean) {
    /** Pager settle: slightly underdamped so pages land with a hint of physicality. */
    val pageSnap: AnimationSpec<Float> =
        if (reduced) snap() else spring(dampingRatio = PAGE_SNAP_DAMPING, stiffness = Spring.StiffnessMediumLow)

    /** General-purpose, no overshoot. For colours, positions, sizes. */
    fun <T> standard(): AnimationSpec<T> =
        if (reduced) snap() else spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)

    /** Small, quick state changes (press feedback, toggles). */
    fun <T> fast(): AnimationSpec<T> =
        if (reduced) snap() else spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)

    companion object {
        private const val PAGE_SNAP_DAMPING = 0.85f

        val Default = Motion(reduced = false)
        val Reduced = Motion(reduced = true)
    }
}

val LocalMotion = staticCompositionLocalOf { Motion.Default }

/** Tracks the system animator duration scale; `0` ("Remove animations") selects [Motion.Reduced]. */
@Composable
fun rememberMotion(): State<Motion> {
    val context = LocalContext.current
    val motion = remember { mutableStateOf(Motion.Default) }
    LaunchedEffect(context) {
        val resolver = context.contentResolver
        val read = { motion.value = if (animationsRemoved(context)) Motion.Reduced else Motion.Default }
        withContext(Dispatchers.IO) { read() }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = read()
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        try {
            awaitCancellation()
        } finally {
            resolver.unregisterContentObserver(observer)
        }
    }
    return motion
}

private fun animationsRemoved(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
