package com.theoforger.lumi.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pager swipe smoothness (PLAN §5.1: 0 frames over budget at P95, < 1 % janky). Each iteration
 * swipes centre → right → centre → left → centre.
 *
 * [FrameTimingMetric] needs SurfaceFlinger's expected/actual frame timeline. The `lumi_atd37`
 * emulator (software GPU) doesn't produce it, and neither gfxinfo-based metrics nor this one
 * report frames there, so run this on real hardware that supports Perfetto tracing.
 */
@RunWith(AndroidJUnit4::class)
class PagerBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun swipePagesBaselineProfile() = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
        startupMode = StartupMode.WARM,
        iterations = ITERATIONS,
        setupBlock = {
            pressHome()
            startActivityAndWait(homeIntent())
        }
    ) {
        swipeThroughPages()
    }

    private companion object {
        const val ITERATIONS = 10
    }
}
