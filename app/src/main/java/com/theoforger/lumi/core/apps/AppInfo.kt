package com.theoforger.lumi.core.apps

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * Stable identity of a launchable activity. [userSerial] is the profile's serial number (from
 * `UserManager.getSerialNumberForUser`), which, unlike `UserHandle`, survives reboots.
 */
@Immutable
@Serializable
data class AppKey(val packageName: String, val activity: String, val userSerial: Long)

/** One launchable activity, as shown in the app list and persisted in the snapshot. */
@Immutable
@Serializable
data class AppInfo(
    val key: AppKey,
    val label: String,
    /** `PackageInfo.firstInstallTime`, epoch millis. */
    val firstInstallTime: Long,
    /** `false` for work-profile (and other secondary-profile) apps. */
    val isMainProfile: Boolean = true
)
