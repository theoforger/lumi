package com.theoforger.lumi.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.theoforger.lumi.core.ui.LumiText
import com.theoforger.lumi.core.ui.LumiTheme

/** Centre page. Placeholder until M3 (clock, favorites, dock). */
@Composable
internal fun HomePage(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
        LumiText("Lumi", LumiTheme.typography.display)
    }
}
