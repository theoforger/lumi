package com.theoforger.lumi.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Startup benchmarks (TTID budget, PLAN §5.1). Cold start is measured without AOT and with the
 * baseline profile so the profile's benefit is visible.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartNoCompilation() = start(StartupMode.COLD, CompilationMode.None())

    @Test
    fun coldStartBaselineProfile() = start(StartupMode.COLD, CompilationMode.Partial(BaselineProfileMode.Require))

    /** Process alive, activity recreated. */
    @Test
    fun warmStartBaselineProfile() = start(StartupMode.WARM, CompilationMode.Partial(BaselineProfileMode.Require))

    private fun start(startupMode: StartupMode, compilationMode: CompilationMode) = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilationMode,
        startupMode = startupMode,
        iterations = ITERATIONS,
        setupBlock = { pressHome() }
    ) {
        startActivityAndWait(homeIntent())
    }

    private companion object {
        const val ITERATIONS = 10
    }
}
