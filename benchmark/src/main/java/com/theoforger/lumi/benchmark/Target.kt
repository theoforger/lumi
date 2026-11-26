package com.theoforger.lumi.benchmark

import android.content.ComponentName
import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

/** Package of the app under test; supplied by the build as an instrumentation arg. */
internal val TARGET_PACKAGE: String =
    InstrumentationRegistry.getArguments().getString("targetAppId")
        ?: error("targetAppId instrumentation argument missing")

/**
 * Lumi has no LAUNCHER entry point, only HOME. Start the activity explicitly so benchmarks work
 * whether or not Lumi is the current default home app.
 */
internal fun homeIntent(): Intent = Intent(Intent.ACTION_MAIN)
    .addCategory(Intent.CATEGORY_HOME)
    .setComponent(ComponentName(TARGET_PACKAGE, "com.theoforger.lumi.MainActivity"))
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

private const val FIND_TIMEOUT_MS = 5_000L

/** Keeps the gesture clear of the system back-gesture edges. */
private const val GESTURE_MARGIN = 0.2f

/** centre → right → centre → left → centre, letting each page settle. */
internal fun MacrobenchmarkScope.swipeThroughPages() {
    val pager = device.wait(Until.findObject(By.res("pager")), FIND_TIMEOUT_MS)
        ?: error("pager not found")
    pager.setGestureMarginPercentage(GESTURE_MARGIN)
    for (direction in listOf(Direction.RIGHT, Direction.LEFT, Direction.LEFT, Direction.RIGHT)) {
        // fling(RIGHT) scrolls toward the page on the right (the finger moves left).
        pager.fling(direction)
        device.waitForIdle()
    }
}
