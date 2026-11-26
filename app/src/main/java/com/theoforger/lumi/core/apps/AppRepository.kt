package com.theoforger.lumi.core.apps

import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

/**
 * The reactive list of launchable apps.
 *
 * On [start] the on-disk snapshot is published first (instant cold start), then the live list is
 * loaded from [AppSource] and replaces it, and every later change reloads again. Whenever the live
 * list differs from what's on disk, the snapshot is rewritten.
 *
 * Order is deterministic (by key) so equality checks are meaningful. Display order (locale-aware
 * collation) is the UI's job.
 */
class AppRepository(
    private val source: AppSource,
    private val snapshotStore: AppSnapshotStore,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher
) {
    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private var started = false
    private var persisted: List<AppInfo>? = null

    /** Idempotent. */
    fun start() {
        if (started) return
        started = true
        scope.launch(ioDispatcher) {
            val cached = snapshotStore.read()
            persisted = cached
            // Never let a stale snapshot overwrite live data that somehow arrived first.
            if (cached != null) _apps.compareAndSet(emptyList(), cached)
            source.changes().conflate().collect { reconcile() }
        }
    }

    private fun reconcile() {
        val live = source.loadAll().sortedWith(KeyOrder)
        _apps.value = live
        if (live != persisted) {
            try {
                snapshotStore.write(live)
                persisted = live
            } catch (_: IOException) {
                // Only a cache; the next change will try again.
            }
        }
    }

    private companion object {
        val KeyOrder: Comparator<AppInfo> = compareBy(
            { it.key.userSerial },
            { it.key.packageName },
            { it.key.activity }
        )
    }
}
