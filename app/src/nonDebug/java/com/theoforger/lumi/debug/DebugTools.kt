package com.theoforger.lumi.debug

import androidx.activity.ComponentActivity

/** No-op for non-debug builds; see the src/debug twin. */
internal object DebugTools {
    @Suppress("UnusedParameter")
    fun install(activity: ComponentActivity) = Unit
}
