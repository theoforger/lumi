package com.theoforger.lumi.core.haptics

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants.CLOCK_TICK
import android.view.HapticFeedbackConstants.CONFIRM
import android.view.HapticFeedbackConstants.CONTEXT_CLICK
import android.view.HapticFeedbackConstants.DRAG_START
import android.view.HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
import android.view.HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE
import android.view.HapticFeedbackConstants.LONG_PRESS
import android.view.HapticFeedbackConstants.REJECT
import android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
import android.view.HapticFeedbackConstants.SEGMENT_TICK
import android.view.HapticFeedbackConstants.TOGGLE_OFF
import android.view.HapticFeedbackConstants.TOGGLE_ON
import android.view.HapticFeedbackConstants.VIRTUAL_KEY
import kotlinx.serialization.Serializable

/** User-facing intensity setting (PLAN §4). */
@Serializable
enum class HapticsLevel { Off, Subtle, Full }

/**
 * Semantic haptic events. UI code only ever names one of these; [hapticConstantFor] picks the
 * platform effect.
 *
 * @property debounceMs the same event never repeats faster than this.
 * @property fullOnly dropped at [HapticsLevel.Subtle].
 */
enum class HapticEvent(internal val debounceMs: Long, internal val fullOnly: Boolean = false) {
    /** Pager settles on a new page. */
    PageSnap(debounceMs = TICK_DEBOUNCE_MS, fullOnly = true),

    /** A pull or drag passes its activation threshold. */
    ThresholdCross(debounceMs = GESTURE_DEBOUNCE_MS),

    /** A pull or drag goes back below its threshold. */
    ThresholdRelease(debounceMs = GESTURE_DEBOUNCE_MS),

    /** A context menu opens. */
    LongPress(debounceMs = DISCRETE_DEBOUNCE_MS),

    /** An item is picked up for dragging. */
    DragStart(debounceMs = DISCRETE_DEBOUNCE_MS),

    /** A dragged item swaps slots. */
    ReorderStep(debounceMs = TICK_DEBOUNCE_MS, fullOnly = true),

    /** Jump-grid selection, drop, setting applied. */
    Confirm(debounceMs = DISCRETE_DEBOUNCE_MS),

    /** Tap on a disabled target, invalid drop. */
    Reject(debounceMs = DISCRETE_DEBOUNCE_MS),

    /** A switch turned on. */
    ToggleOn(debounceMs = GESTURE_DEBOUNCE_MS),

    /** A switch turned off. */
    ToggleOff(debounceMs = GESTURE_DEBOUNCE_MS)
}

private const val TICK_DEBOUNCE_MS = 30L
private const val GESTURE_DEBOUNCE_MS = 60L
private const val DISCRETE_DEBOUNCE_MS = 100L

private const val API_29 = 29
private const val API_30 = 30
private const val API_34 = 34

/** One row of the PLAN §4 fallback table. `null` means "no haptic on this API level". */
private class Fallbacks(val api34: Int?, val api30: Int?, val api29: Int?)

/** The platform effect for [event] on [sdk]. `null` means "no haptic on this API level". */
internal fun hapticConstantFor(event: HapticEvent, sdk: Int): Int? {
    require(sdk >= API_29) { "minSdk is 29" }
    val row = fallbacksFor(event)
    return when {
        sdk >= API_34 -> row.api34
        sdk >= API_30 -> row.api30
        else -> row.api29
    }
}

/**
 * PLAN §4, column for column. Constants newer than minSdk are compile-time ints, and
 * [hapticConstantFor] only hands them out on API levels that have them, which lint can't follow,
 * hence the suppression.
 */
@SuppressLint("InlinedApi")
private fun fallbacksFor(event: HapticEvent): Fallbacks = when (event) {
    HapticEvent.PageSnap -> Fallbacks(SEGMENT_TICK, CLOCK_TICK, CLOCK_TICK)
    HapticEvent.ThresholdCross -> Fallbacks(GESTURE_THRESHOLD_ACTIVATE, CONTEXT_CLICK, CONTEXT_CLICK)
    HapticEvent.ThresholdRelease -> Fallbacks(GESTURE_THRESHOLD_DEACTIVATE, CLOCK_TICK, null)
    HapticEvent.LongPress -> Fallbacks(LONG_PRESS, LONG_PRESS, LONG_PRESS)
    HapticEvent.DragStart -> Fallbacks(DRAG_START, LONG_PRESS, LONG_PRESS)
    HapticEvent.ReorderStep -> Fallbacks(SEGMENT_FREQUENT_TICK, CLOCK_TICK, CLOCK_TICK)
    HapticEvent.Confirm -> Fallbacks(CONFIRM, CONFIRM, VIRTUAL_KEY)
    HapticEvent.Reject -> Fallbacks(REJECT, REJECT, null)
    HapticEvent.ToggleOn -> Fallbacks(TOGGLE_ON, CONTEXT_CLICK, CONTEXT_CLICK)
    HapticEvent.ToggleOff -> Fallbacks(TOGGLE_OFF, CONTEXT_CLICK, CONTEXT_CLICK)
}
