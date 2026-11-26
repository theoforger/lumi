package com.theoforger.lumi.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Text colours over the wallpaper. There are no surfaces: text sits directly on the wallpaper. */
@Immutable
data class LumiColors(val content: Color, val contentSecondary: Color)

/** Text-first type scale. System font throughout. */
@Immutable
data class LumiTypography(
    /** The home clock. */
    val display: TextStyle,
    /** Page titles, jump-grid letters. */
    val headline: TextStyle,
    /** Favorites and app-list labels. */
    val title: TextStyle,
    val body: TextStyle,
    /** Section headers, secondary info. */
    val label: TextStyle
)

private val LightText = Color(0xFFFFFFFF)
private val LightTextSecondary = Color(0xB3FFFFFF)
private val DarkText = Color(0xDE000000)
private val DarkTextSecondary = Color(0x99000000)

private val DefaultTypography = LumiTypography(
    display = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Light,
        fontSize = 64.sp,
        letterSpacing = (-0.02).em
    ),
    headline = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 32.sp),
    title = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 22.sp),
    body = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    label = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        letterSpacing = 0.04.em
    )
)

private val LocalLumiColors = staticCompositionLocalOf { LumiColors(LightText, LightTextSecondary) }
private val LocalLumiTypography = staticCompositionLocalOf { DefaultTypography }

object LumiTheme {
    val colors: LumiColors
        @Composable @ReadOnlyComposable
        get() = LocalLumiColors.current

    val typography: LumiTypography
        @Composable @ReadOnlyComposable
        get() = LocalLumiTypography.current

    val motion: Motion
        @Composable @ReadOnlyComposable
        get() = LocalMotion.current
}

/**
 * @param darkText from [WallpaperTextColor]; the colour change animates.
 */
@Composable
fun LumiTheme(darkText: Boolean, motion: Motion, content: @Composable () -> Unit) {
    val primary by animateColorAsState(if (darkText) DarkText else LightText, motion.standard(), label = "text")
    val secondary by animateColorAsState(
        if (darkText) DarkTextSecondary else LightTextSecondary,
        motion.standard(),
        label = "textSecondary"
    )
    CompositionLocalProvider(
        LocalLumiColors provides LumiColors(primary, secondary),
        LocalLumiTypography provides DefaultTypography,
        LocalMotion provides motion,
        content = content
    )
}

/** [BasicText] with the theme's text colour. */
@Composable
fun LumiText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LumiTheme.colors.content,
    maxLines: Int = Int.MAX_VALUE
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style,
        color = { color },
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis
    )
}
