package com.theoforger.lumi.core.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/** Where the live app list comes from. Abstracted so [AppRepository] is unit-testable. */
interface AppSource {
    /** Every launchable activity across all profiles. Blocking; call off the main thread. */
    fun loadAll(): List<AppInfo>

    /**
     * Emits once as soon as change tracking is active, then on every install, removal or
     * update. Emissions carry no data: the consumer reloads.
     */
    fun changes(): Flow<Unit>
}

/** [AppSource] backed by `LauncherApps`, covering every profile from `UserManager`. */
class LauncherAppSource(context: Context) : AppSource {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    override fun loadAll(): List<AppInfo> {
        val me = Process.myUserHandle()
        return userManager.userProfiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            activitiesFor(user).map { info ->
                AppInfo(
                    key = AppKey(info.componentName.packageName, info.componentName.className, serial),
                    label = info.label.toString(),
                    firstInstallTime = info.firstInstallTime,
                    isMainProfile = user == me
                )
            }
        }
    }

    // A profile can disappear or lock between listing and querying it.
    private fun activitiesFor(user: UserHandle) = try {
        launcherApps.getActivityList(null, user)
    } catch (_: SecurityException) {
        emptyList()
    } catch (_: IllegalStateException) {
        emptyList()
    }

    override fun changes(): Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        trySend(Unit)
        awaitClose { launcherApps.unregisterCallback(callback) }
    }.conflate()
}
