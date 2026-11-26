package com.theoforger.lumi.core.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Whether the system wallpaper wants dark text on top of it. Starts as `false` (light text, the
 * right call for most wallpapers) and is corrected off the main thread, then follows wallpaper
 * changes.
 */
class WallpaperTextColor(
    context: Context,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher
) {
    private val wallpaperManager = WallpaperManager.getInstance(context)
    private val _darkText = MutableStateFlow(false)
    val darkText: StateFlow<Boolean> = _darkText.asStateFlow()

    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch(ioDispatcher) {
            update(wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
        }
        wallpaperManager.addOnColorsChangedListener(
            { colors, which -> if (which and WallpaperManager.FLAG_SYSTEM != 0) update(colors) },
            Handler(Looper.getMainLooper())
        )
    }

    private fun update(colors: WallpaperColors?) {
        _darkText.value = colors != null && supportsDarkText(colors)
    }

    private fun supportsDarkText(colors: WallpaperColors): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
        } else {
            // colorHints is hidden before API 31; approximate from the dominant colour.
            Color.luminance(colors.primaryColor.toArgb()) > DARK_TEXT_LUMINANCE
        }

    private companion object {
        const val DARK_TEXT_LUMINANCE = 0.6f
    }
}
