package com.theoforger.lumi

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.theoforger.lumi.applist.AppListPage
import com.theoforger.lumi.core.apps.LocalAppLauncher
import com.theoforger.lumi.core.haptics.LocalHaptics
import com.theoforger.lumi.core.ui.LumiTheme
import com.theoforger.lumi.core.ui.rememberMotion
import com.theoforger.lumi.debug.DebugTools
import com.theoforger.lumi.home.HomePage
import com.theoforger.lumi.widgets.WidgetsPage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

/** Single activity hosting the whole launcher: the three-page pager over the wallpaper. */
class MainActivity : ComponentActivity() {
    private val homePresses = MutableSharedFlow<HomePress>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        val container = appContainer
        applySystemBarStyle(darkIcons = container.wallpaperTextColor.darkText.value)
        super.onCreate(savedInstanceState)
        setContent { LumiRoot(container, homePresses) }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.wallpaperTextColor.darkText.collect(::applySystemBarStyle)
            }
        }
        DebugTools.install(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            // Same test as Launcher3: focused and not brought to front means Lumi was already showing.
            val alreadyInFront = hasWindowFocus() && intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT == 0
            homePresses.tryEmit(if (alreadyInFront) HomePress.Animate else HomePress.Reset)
        }
    }

    private fun applySystemBarStyle(darkIcons: Boolean) {
        val style = if (darkIcons) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}

@Composable
internal fun LumiRoot(container: AppContainer, homePresses: Flow<HomePress>) {
    val darkText by container.wallpaperTextColor.darkText.collectAsStateWithLifecycle()
    val motion by rememberMotion()
    LumiTheme(darkText = darkText, motion = motion) {
        CompositionLocalProvider(
            LocalHaptics provides container.haptics,
            LocalAppLauncher provides container.appLauncher
        ) {
            LumiPager(
                homePresses = homePresses,
                // Exposes test tags as resource ids for UiAutomator (benchmarks, baseline profiles).
                modifier = Modifier.semantics { testTagsAsResourceId = true }
            ) { page ->
                when (page) {
                    Page.LEFT -> WidgetsPage()
                    Page.CENTRE -> HomePage()
                    else -> AppListPage(container.appRepository)
                }
            }
        }
    }
}
