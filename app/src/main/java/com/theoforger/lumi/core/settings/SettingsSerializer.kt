package com.theoforger.lumi.core.settings

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.theoforger.lumi.core.LumiJson
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** A migration rewrites the raw JSON of version `n` into the shape of version `n + 1`. */
internal typealias SettingsMigration = (JsonObject) -> JsonObject

internal object SettingsSchema {
    const val CURRENT_VERSION = 1

    /**
     * Migration hook, keyed by the version being migrated *from*. Example for a future v2:
     * `1 to { json -> JsonObject(json - "oldKey" + ("newKey" to json.getValue("oldKey"))) }`
     */
    val migrations: Map<Int, SettingsMigration> = emptyMap()
}

/** Brings a raw settings document up to [currentVersion], one step at a time. */
internal class SettingsMigrator(
    private val currentVersion: Int = SettingsSchema.CURRENT_VERSION,
    private val migrations: Map<Int, SettingsMigration> = SettingsSchema.migrations
) {
    fun migrate(json: JsonObject): JsonObject {
        // Files written before the version field existed are v1.
        var version = json[VERSION_KEY]?.jsonPrimitive?.intOrNull ?: 1
        var current = json
        while (version < currentVersion) {
            val step = migrations[version]
                ?: throw SerializationException("No settings migration from v$version")
            version += 1
            current = JsonObject(step(current) + (VERSION_KEY to JsonPrimitive(version)))
        }
        return current
    }

    private companion object {
        const val VERSION_KEY = "version"
    }
}

/**
 * DataStore serializer for [Settings]. Reads go through [SettingsMigrator] first. Files from a
 * *newer* schema (after a downgrade) are decoded best-effort: unknown keys are dropped, and the
 * result is stamped with the current version, since that is now the shape of the data.
 */
internal class SettingsSerializer(private val migrator: SettingsMigrator = SettingsMigrator()) : Serializer<Settings> {
    override val defaultValue: Settings = Settings()

    override suspend fun readFrom(input: InputStream): Settings {
        val text = input.readBytes().decodeToString()
        return try {
            val raw = LumiJson.parseToJsonElement(text).jsonObject
            LumiJson.decodeFromJsonElement(Settings.serializer(), migrator.migrate(raw))
                .copy(version = SettingsSchema.CURRENT_VERSION)
        } catch (e: SerializationException) {
            throw CorruptionException("Unreadable settings", e)
        } catch (e: IllegalArgumentException) {
            // Thrown by jsonObject when the document isn't an object.
            throw CorruptionException("Unreadable settings", e)
        }
    }

    override suspend fun writeTo(t: Settings, output: OutputStream) {
        output.write(LumiJson.encodeToString(Settings.serializer(), t).encodeToByteArray())
    }
}
