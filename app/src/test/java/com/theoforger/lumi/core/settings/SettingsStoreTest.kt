package com.theoforger.lumi.core.settings

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.theoforger.lumi.core.haptics.HapticsLevel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.store(file: File = File(tmp.root, "settings.json"), scope: CoroutineScope = backgroundScope) =
        SettingsStore(
            DataStoreFactory.create(
                serializer = SettingsSerializer(),
                corruptionHandler = ReplaceFileCorruptionHandler { Settings() },
                scope = scope,
                produceFile = { file }
            )
        )

    @Test
    fun firstRunBaselineIsRecordedOnce() = runTest {
        val store = store()
        store.recordFirstRunIfNeeded(1_000)
        store.recordFirstRunIfNeeded(2_000)
        assertEquals(1_000L, store.settings.first().firstRunAt)
    }

    @Test
    fun updatesPersistAcrossInstances() = runTest {
        val file = File(tmp.root, "persist.json")
        // Only one DataStore may own a file at a time, so close the first before reopening.
        val firstScope = CoroutineScope(backgroundScope.coroutineContext + Job())
        store(file, firstScope).update { it.copy(haptics = HapticsLevel.Off) }
        firstScope.coroutineContext.job.cancelAndJoin()
        assertEquals(HapticsLevel.Off, store(file).settings.first().haptics)
    }

    @Test
    fun corruptFileFallsBackToDefaults() = runTest {
        val file = tmp.newFile("corrupt.json").apply { writeText("{{{") }
        assertEquals(Settings(), store(file).settings.first())
    }
}
