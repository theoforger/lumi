package com.theoforger.lumi.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

/** The only way the rest of the app reads or writes [Settings]. */
class SettingsStore(private val dataStore: DataStore<Settings>) {
    val settings: Flow<Settings> = dataStore.data

    suspend fun update(transform: (Settings) -> Settings) {
        dataStore.updateData { transform(it) }
    }

    /** Records the first-run baseline once; later calls are no-ops. */
    suspend fun recordFirstRunIfNeeded(nowMillis: Long) = update {
        if (it.firstRunAt == 0L) it.copy(firstRunAt = nowMillis) else it
    }

    companion object {
        fun create(context: Context, scope: CoroutineScope): SettingsStore = SettingsStore(
            DataStoreFactory.create(
                serializer = SettingsSerializer(),
                // A corrupt file must never brick the launcher: fall back to defaults.
                corruptionHandler = ReplaceFileCorruptionHandler { Settings() },
                scope = scope,
                produceFile = { File(context.filesDir, "datastore/settings.json") }
            )
        )
    }
}
