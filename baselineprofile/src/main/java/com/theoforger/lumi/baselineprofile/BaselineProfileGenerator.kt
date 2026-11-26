package com.theoforger.lumi.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the baseline + startup profile for :app.
 *
 * Run: `./gradlew :app:generateBaselineProfile` with a device connected.
 *
 * M1 journey: cold start → swipe through all three pages and back. Later milestones extend it to
 * the full PLAN §5.2 journey: cold start → swipe right → search → open app → home → swipe left.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = true
    ) {
        pressHome()
        startActivityAndWait(homeIntent())
        swipeThroughPages()
    }
}
