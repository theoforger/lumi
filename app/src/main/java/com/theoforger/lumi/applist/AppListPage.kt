package com.theoforger.lumi.applist

import android.graphics.Rect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theoforger.lumi.core.apps.AppInfo
import com.theoforger.lumi.core.apps.AppRepository
import com.theoforger.lumi.core.apps.LocalAppLauncher
import com.theoforger.lumi.core.ui.LumiText
import com.theoforger.lumi.core.ui.LumiTheme
import java.text.Collator

/**
 * Right page. A plain alphabetical list that exercises the repository and launching end to end;
 * M2 replaces it with the real app list (grouping, search, jump grid).
 */
@Composable
internal fun AppListPage(repository: AppRepository, modifier: Modifier = Modifier) {
    val apps by repository.apps.collectAsStateWithLifecycle()
    val sorted = remember(apps) {
        val collator = Collator.getInstance()
        apps.sortedWith { a, b -> collator.compare(a.label, b.label) }
    }
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("appList"),
        contentPadding = PaddingValues(
            top = insets.calculateTopPadding() + 24.dp,
            bottom = insets.calculateBottomPadding() + 24.dp
        )
    ) {
        // Lazy keys must be Bundle-saveable, so flatten the AppKey into a string.
        items(sorted, key = { "${it.key.packageName}/${it.key.activity}/${it.key.userSerial}" }) { app -> AppRow(app) }
    }
}

@Composable
private fun AppRow(app: AppInfo) {
    val launcher = LocalAppLauncher.current
    val view = LocalView.current
    // Holder, not state: the bounds are only read when tapped, so they must not trigger recomposition.
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    LumiText(
        text = app.label,
        style = LumiTheme.typography.title,
        maxLines = 1,
        modifier = Modifier
            .fillMaxWidth()
            .onPlaced { coordinates[0] = it }
            .clickable {
                val b = coordinates[0]?.takeIf { it.isAttached }?.boundsInRoot()
                val bounds =
                    b?.let { Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) } ?: Rect()
                launcher.launch(app.key, view, bounds)
            }
            .padding(horizontal = 32.dp, vertical = 10.dp)
    )
}
