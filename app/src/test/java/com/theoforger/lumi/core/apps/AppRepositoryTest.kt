package com.theoforger.lumi.core.apps

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppRepositoryTest {
    private fun app(pkg: String, label: String = pkg, serial: Long = 0) =
        AppInfo(AppKey(pkg, "$pkg.Main", serial), label, firstInstallTime = 1L)

    private class FakeSource(var apps: List<AppInfo>) : AppSource {
        private val events = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
        var loads = 0
        var blockLoads = false

        override fun loadAll(): List<AppInfo> {
            loads++
            return apps
        }

        // Like LauncherAppSource: one emission once tracking is active, then one per change.
        override fun changes(): Flow<Unit> = events.onSubscription { if (!blockLoads) emit(Unit) }

        fun change(newApps: List<AppInfo>) {
            apps = newApps
            check(events.tryEmit(Unit))
        }
    }

    private class FakeSnapshot(var stored: List<AppInfo>?) : AppSnapshotStore {
        var writes = 0

        override fun read() = stored

        override fun write(apps: List<AppInfo>) {
            writes++
            stored = apps
        }
    }

    // Note: runCurrent(), not advanceUntilIdle(): the latter ignores backgroundScope work.
    private fun TestScope.repository(source: AppSource, snapshot: AppSnapshotStore): AppRepository {
        val dispatcher = StandardTestDispatcher(testScheduler)
        return AppRepository(source, snapshot, backgroundScope, dispatcher)
    }

    @Test
    fun snapshotIsPublishedBeforeLiveLoad() = runTest {
        val cached = listOf(app("a.cached"))
        val source = FakeSource(listOf(app("b.live"))).apply { blockLoads = true }
        val repo = repository(source, FakeSnapshot(cached))

        repo.start()
        runCurrent()

        assertEquals(cached, repo.apps.value)
        assertEquals(0, source.loads)
    }

    @Test
    fun liveListReplacesSnapshotAndIsPersisted() = runTest {
        val snapshot = FakeSnapshot(listOf(app("a.cached")))
        val live = listOf(app("b.live"), app("a.live"))
        val repo = repository(FakeSource(live), snapshot)

        repo.start()
        runCurrent()

        val expected = live.sortedBy { it.key.packageName }
        assertEquals(expected, repo.apps.value)
        assertEquals(expected, snapshot.stored)
        assertEquals(1, snapshot.writes)
    }

    @Test
    fun unchangedListIsNotRewritten() = runTest {
        val apps = listOf(app("a"), app("b"))
        val snapshot = FakeSnapshot(apps)
        val repo = repository(FakeSource(apps.reversed()), snapshot)

        repo.start()
        runCurrent()

        assertEquals(apps, repo.apps.value)
        assertEquals(0, snapshot.writes)
    }

    @Test
    fun changeEventReloadsAndPersists() = runTest {
        val snapshot = FakeSnapshot(null)
        val source = FakeSource(listOf(app("a")))
        val repo = repository(source, snapshot)
        repo.start()
        runCurrent()

        val updated = listOf(app("a"), app("c", serial = 10))
        source.change(updated)
        runCurrent()

        assertEquals(updated, repo.apps.value)
        assertEquals(updated, snapshot.stored)
        assertEquals(2, snapshot.writes)
    }

    @Test
    fun noSnapshotStartsEmptyThenLoads() = runTest {
        val snapshot = FakeSnapshot(null)
        val repo = repository(FakeSource(listOf(app("a"))), snapshot)
        assertNull(snapshot.read())
        assertEquals(emptyList<AppInfo>(), repo.apps.value)

        repo.start()
        runCurrent()

        assertEquals(listOf(app("a")), repo.apps.value)
    }

    @Test
    fun startIsIdempotent() = runTest {
        val source = FakeSource(listOf(app("a")))
        val repo = repository(source, FakeSnapshot(null))
        repo.start()
        repo.start()
        runCurrent()
        assertEquals(1, source.loads)
    }
}
