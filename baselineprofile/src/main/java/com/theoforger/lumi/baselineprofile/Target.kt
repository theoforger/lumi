package com.theoforger.lumi.baselineprofile

import android.content.ComponentName
import android.content.Intent

/** Package of the app under test; supplied by the baselineprofile plugin as an instrumentation arg. */
internal val TARGET_PACKAGE: String =
    androidx.test.platform.app.InstrumentationRegistry
        .getArguments()
        .getString("targetAppId") ?: error("targetAppId instrumentation argument missing")

/**
 * Lumi has no LAUNCHER entry point, only HOME. Start the activity explicitly so the benchmark
 * works whether or not Lumi is the current default home app.
 */
internal fun homeIntent(): Intent = Intent(Intent.ACTION_MAIN)
    .addCategory(Intent.CATEGORY_HOME)
    .setComponent(ComponentName(TARGET_PACKAGE, "com.theoforger.lumi.MainActivity"))
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
