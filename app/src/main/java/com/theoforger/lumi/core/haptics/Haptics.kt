package com.theoforger.lumi.core.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.StateFlow

/**
 * The haptics engine. UI code never touches the vibrator: it calls [perform] with a semantic
 * [HapticEvent]. Everything goes through [View.performHapticFeedback], which honours the system
 * haptics setting and needs no VIBRATE permission.
 *
 * Main thread only.
 */
class Haptics internal constructor(
    private val level: StateFlow<HapticsLevel>,
    sdk: Int = Build.VERSION.SDK_INT,
    private val clock: () -> Long = SystemClock::uptimeMillis
) {
    private val policy = HapticsPolicy(sdk)

    /** Call on the same frame as the visual change it confirms. */
    fun perform(view: View, event: HapticEvent) {
        val constant = policy.resolve(event, level.value, clock()) ?: return
        view.performHapticFeedback(constant)
    }
}

/** Level gating, debouncing and API fallback, without Android dependencies (unit-tested). */
internal class HapticsPolicy(private val sdk: Int) {
    private val lastFiredAt = LongArray(HapticEvent.entries.size)
    private val hasFired = BooleanArray(HapticEvent.entries.size)

    fun resolve(event: HapticEvent, level: HapticsLevel, nowMs: Long): Int? {
        val allowed = level == HapticsLevel.Full || (level == HapticsLevel.Subtle && !event.fullOnly)
        val constant = if (allowed) hapticConstantFor(event, sdk) else null
        val i = event.ordinal
        if (constant == null || (hasFired[i] && nowMs - lastFiredAt[i] < event.debounceMs)) return null
        hasFired[i] = true
        lastFiredAt[i] = nowMs
        return constant
    }
}

/**
 * Default level when the user hasn't chosen one. On actuators without rich primitives or
 * amplitude control a soft tick is better than a muddy buzz, so those default to *Subtle*.
 * Involves a system-service call: keep it off the main thread.
 */
internal fun defaultHapticsLevel(context: Context): HapticsLevel {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }
    if (vibrator == null || !vibrator.hasVibrator()) return HapticsLevel.Off
    val rich = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
        vibrator.hasAmplitudeControl() &&
        vibrator.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_CLICK,
            VibrationEffect.Composition.PRIMITIVE_TICK
        )
    return if (rich) HapticsLevel.Full else HapticsLevel.Subtle
}

val LocalHaptics = staticCompositionLocalOf<Haptics> { error("No Haptics provided") }
