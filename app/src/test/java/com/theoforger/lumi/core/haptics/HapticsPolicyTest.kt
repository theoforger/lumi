package com.theoforger.lumi.core.haptics

import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HapticsPolicyTest {
    @Test
    fun offSuppressesEverything() {
        val policy = HapticsPolicy(sdk = 35)
        HapticEvent.entries.forEach { assertNull(it.name, policy.resolve(it, HapticsLevel.Off, 0)) }
    }

    @Test
    fun subtleDropsPageSnapAndReorderStepOnly() {
        val policy = HapticsPolicy(sdk = 35)
        val dropped = HapticEvent.entries.filter { policy.resolve(it, HapticsLevel.Subtle, 0) == null }
        assertEquals(listOf(HapticEvent.PageSnap, HapticEvent.ReorderStep), dropped)
    }

    @Test
    fun fullAllowsEverythingOnModernApi() {
        val policy = HapticsPolicy(sdk = 35)
        HapticEvent.entries.forEach { assertNotNull(it.name, policy.resolve(it, HapticsLevel.Full, 0)) }
    }

    @Test
    fun debouncesPerEvent() {
        val policy = HapticsPolicy(sdk = 35)
        assertNotNull(policy.resolve(HapticEvent.PageSnap, HapticsLevel.Full, 1_000))
        assertNull(policy.resolve(HapticEvent.PageSnap, HapticsLevel.Full, 1_010))
        // A different event isn't blocked by PageSnap's debounce.
        assertNotNull(policy.resolve(HapticEvent.Confirm, HapticsLevel.Full, 1_010))
        assertNotNull(policy.resolve(HapticEvent.PageSnap, HapticsLevel.Full, 1_000 + HapticEvent.PageSnap.debounceMs))
    }

    @Test
    fun suppressedEventsDontStartDebounce() {
        val policy = HapticsPolicy(sdk = 35)
        assertNull(policy.resolve(HapticEvent.PageSnap, HapticsLevel.Subtle, 1_000))
        assertNotNull(policy.resolve(HapticEvent.PageSnap, HapticsLevel.Full, 1_001))
    }

    @Test
    fun firstEventAtTimeZeroFires() {
        assertNotNull(HapticsPolicy(sdk = 35).resolve(HapticEvent.Confirm, HapticsLevel.Full, 0))
    }

    @Test
    fun fallbackTableMatchesPlan() {
        // API 34+
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, hapticConstantFor(HapticEvent.PageSnap, 34))
        assertEquals(
            HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE,
            hapticConstantFor(HapticEvent.ThresholdCross, 34)
        )
        assertEquals(
            HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE,
            hapticConstantFor(HapticEvent.ThresholdRelease, 34)
        )
        assertEquals(HapticFeedbackConstants.LONG_PRESS, hapticConstantFor(HapticEvent.LongPress, 34))
        assertEquals(HapticFeedbackConstants.DRAG_START, hapticConstantFor(HapticEvent.DragStart, 34))
        assertEquals(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK, hapticConstantFor(HapticEvent.ReorderStep, 34))
        assertEquals(HapticFeedbackConstants.CONFIRM, hapticConstantFor(HapticEvent.Confirm, 34))
        assertEquals(HapticFeedbackConstants.REJECT, hapticConstantFor(HapticEvent.Reject, 34))
        assertEquals(HapticFeedbackConstants.TOGGLE_ON, hapticConstantFor(HapticEvent.ToggleOn, 34))
        assertEquals(HapticFeedbackConstants.TOGGLE_OFF, hapticConstantFor(HapticEvent.ToggleOff, 34))

        // API 30–33
        for (sdk in 30..33) {
            assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstantFor(HapticEvent.PageSnap, sdk))
            assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticEvent.ThresholdCross, sdk))
            assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstantFor(HapticEvent.ThresholdRelease, sdk))
            assertEquals(HapticFeedbackConstants.LONG_PRESS, hapticConstantFor(HapticEvent.DragStart, sdk))
            assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstantFor(HapticEvent.ReorderStep, sdk))
            assertEquals(HapticFeedbackConstants.CONFIRM, hapticConstantFor(HapticEvent.Confirm, sdk))
            assertEquals(HapticFeedbackConstants.REJECT, hapticConstantFor(HapticEvent.Reject, sdk))
            assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticEvent.ToggleOn, sdk))
        }

        // API 29
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstantFor(HapticEvent.PageSnap, 29))
        assertNull(hapticConstantFor(HapticEvent.ThresholdRelease, 29))
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, hapticConstantFor(HapticEvent.Confirm, 29))
        assertNull(hapticConstantFor(HapticEvent.Reject, 29))
    }
}
