package com.theoforger.lumi.core.apps

import com.theoforger.lumi.core.LumiJson
import java.io.File
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException

/** On-disk cache of the app list, so the first frame after a cold start doesn't wait on PackageManager. */
interface AppSnapshotStore {
    /** The last snapshot, or `null` if there is none or it can't be read. Blocking. */
    fun read(): List<AppInfo>?

    /** Replaces the snapshot. Blocking. */
    fun write(apps: List<AppInfo>)
}

/**
 * JSON file snapshot. It's only a cache: any read problem (missing, corrupt, old format) yields
 * `null` and the repository falls back to a live load. Writes go to a temp file and are renamed
 * into place so a crash mid-write can't leave a truncated file.
 */
class FileAppSnapshotStore(private val file: File) : AppSnapshotStore {
    @Serializable
    private class Snapshot(val format: Int, val apps: List<AppInfo>)

    override fun read(): List<AppInfo>? = try {
        if (!file.exists()) {
            null
        } else {
            LumiJson.decodeFromString(Snapshot.serializer(), file.readText())
                .takeIf { it.format == FORMAT }
                ?.apps
        }
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    override fun write(apps: List<AppInfo>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(LumiJson.encodeToString(Snapshot.serializer(), Snapshot(FORMAT, apps)))
        if (!tmp.renameTo(file)) {
            file.delete()
            if (!tmp.renameTo(file)) throw IOException("Couldn't replace $file")
        }
    }

    private companion object {
        /** Bump when [AppInfo] changes incompatibly; old snapshots are then simply ignored. */
        const val FORMAT = 1
    }
}
