package com.theoforger.lumi.widgets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.theoforger.lumi.core.ui.LumiText
import com.theoforger.lumi.core.ui.LumiTheme

/** Left page. Placeholder until M5 (widget hosting). */
@Composable
internal fun WidgetsPage(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
        LumiText("Widgets", LumiTheme.typography.headline, color = LumiTheme.colors.contentSecondary)
    }
}
