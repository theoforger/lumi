package com.theoforger.lumi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.theoforger.lumi.core.haptics.HapticEvent
import com.theoforger.lumi.core.haptics.LocalHaptics
import com.theoforger.lumi.core.ui.LumiTheme
import com.theoforger.lumi.core.ui.Motion
import kotlin.math.abs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal object Page {
    const val LEFT = 0
    const val CENTRE = 1
    const val RIGHT = 2
    const val COUNT = 3
}

/** What a Home-button press should do to the pager. */
internal enum class HomePress {
    /** Lumi was already in front: spring back to the centre. */
    Animate,

    /** Returning from another app: jump to the centre before anything is visible. */
    Reset
}

/** Within this fraction of a page, the pager counts as having landed (for the snap haptic). */
private const val LANDED_FRACTION = 0.02f

/**
 * The three-page pager. Starts on the centre page, no wrap-around. Side pages aren't composed
 * until the first swipe begins; after that they stay composed next to the centre.
 */
@Composable
internal fun LumiPager(
    homePresses: Flow<HomePress>,
    modifier: Modifier = Modifier,
    pageContent: @Composable (page: Int) -> Unit
) {
    val motion = LumiTheme.motion
    val state = rememberPagerState(initialPage = Page.CENTRE) { Page.COUNT }
    val scope = rememberCoroutineScope()

    var sidesComposed by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.first { it }
        sidesComposed = true
    }

    LaunchedEffect(state, motion) {
        homePresses.collectLatest { press -> state.returnToCentre(animate = press == HomePress.Animate, motion) }
    }

    PageSnapHaptics(state)

    // Back on a side page returns to the centre. On the centre it's swallowed: the home screen
    // has nothing to go back to.
    BackHandler { scope.launch { state.returnToCentre(animate = true, motion) } }

    HorizontalPager(
        state = state,
        modifier = modifier.fillMaxSize().testTag("pager"),
        beyondViewportPageCount = if (sidesComposed) 1 else 0,
        flingBehavior = PagerDefaults.flingBehavior(state = state, snapAnimationSpec = motion.pageSnap),
        key = { it }
    ) { page -> pageContent(page) }
}

private suspend fun PagerState.returnToCentre(animate: Boolean, motion: Motion) {
    val atCentre = currentPage == Page.CENTRE && currentPageOffsetFraction == 0f && !isScrollInProgress
    when {
        atCentre -> Unit
        animate -> animateScrollToPage(Page.CENTRE, animationSpec = motion.pageSnap)
        else -> scrollToPage(Page.CENTRE)
    }
}

/**
 * Fires [HapticEvent.PageSnap] the moment the pager lands on a different page. That's when the
 * page visibly arrives, not when the underdamped spring finally stops (which `settledPage` waits for).
 */
@Composable
private fun PageSnapHaptics(state: PagerState) {
    val haptics = LocalHaptics.current
    val view = LocalView.current
    LaunchedEffect(state, haptics, view) {
        var landedOn = state.currentPage
        snapshotFlow {
            val page = state.currentPage
            if (abs(state.currentPageOffsetFraction) < LANDED_FRACTION) page else -1
        }.collect { page ->
            if (page >= 0 && page != landedOn) {
                landedOn = page
                haptics.perform(view, HapticEvent.PageSnap)
            }
        }
    }
}
