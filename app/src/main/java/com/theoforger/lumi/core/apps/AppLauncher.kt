package com.theoforger.lumi.core.apps

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.UserManager
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf

/** Launches apps through `LauncherApps` so work-profile apps start in the right profile. */
class AppLauncher(private val launcherApps: LauncherApps, private val userManager: UserManager) {
    /**
     * Starts [key]'s activity with a clip-reveal from [bounds] (in [sourceView]'s coordinates,
     * e.g. Compose `boundsInRoot()` with `LocalView`). Returns `false` if it couldn't start (app
     * just removed, profile gone or paused).
     */
    fun launch(key: AppKey, sourceView: View, bounds: Rect): Boolean {
        val user = userManager.getUserForSerialNumber(key.userSerial) ?: return false
        val onScreen = IntArray(2).also(sourceView::getLocationOnScreen)
        val screenBounds = Rect(bounds).apply { offset(onScreen[0], onScreen[1]) }
        val options = ActivityOptions.makeClipRevealAnimation(
            sourceView,
            bounds.left,
            bounds.top,
            bounds.width(),
            bounds.height()
        ).toBundle()
        return try {
            launcherApps.startMainActivity(
                ComponentName(key.packageName, key.activity),
                user,
                screenBounds,
                options
            )
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }
}

val LocalAppLauncher = staticCompositionLocalOf<AppLauncher> { error("No AppLauncher provided") }
