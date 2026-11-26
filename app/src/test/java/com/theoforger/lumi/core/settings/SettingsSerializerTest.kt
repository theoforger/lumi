package com.theoforger.lumi.core.settings

import androidx.datastore.core.CorruptionException
import com.theoforger.lumi.core.haptics.HapticsLevel
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SettingsSerializerTest {
    private suspend fun SettingsSerializer.read(json: String) = readFrom(ByteArrayInputStream(json.encodeToByteArray()))

    private suspend fun SettingsSerializer.write(settings: Settings) =
        ByteArrayOutputStream().also { writeTo(settings, it) }.toByteArray().decodeToString()

    @Test
    fun roundTrips() = runTest {
        val serializer = SettingsSerializer()
        val settings = Settings(haptics = HapticsLevel.Subtle, firstRunAt = 123L)
        assertEquals(settings, serializer.read(serializer.write(settings)))
    }

    @Test
    fun missingFieldsTakeDefaults() = runTest {
        assertEquals(Settings(), SettingsSerializer().read("{}"))
    }

    @Test
    fun unknownKeysAreIgnored() = runTest {
        assertEquals(
            Settings(firstRunAt = 7),
            SettingsSerializer().read("""{"version":1,"firstRunAt":7,"fromTheFuture":1}""")
        )
    }

    @Test
    fun newerVersionIsReadBestEffortAndStampedCurrent() = runTest {
        val read = SettingsSerializer().read("""{"version":99,"haptics":"Off"}""")
        assertEquals(Settings(haptics = HapticsLevel.Off), read)
        assertEquals(SettingsSchema.CURRENT_VERSION, read.version)
    }

    @Test
    fun garbageIsReportedAsCorruption() = runTest {
        val serializer = SettingsSerializer()
        for (bad in listOf("not json", "[]", """{"haptics":"Loud"}""", """{"firstRunAt":"soon"}""")) {
            assertThrows(CorruptionException::class.java) { kotlinx.coroutines.runBlocking { serializer.read(bad) } }
        }
    }

    @Test
    fun migrationsRunInOrder() {
        // v1 stored "hapticsOn": Boolean; v2 renamed it to "haptics"; v3 added "firstRunAt".
        val migrator = SettingsMigrator(
            currentVersion = 3,
            migrations = mapOf(
                1 to { json ->
                    val on = json["hapticsOn"]?.jsonPrimitive?.content == "true"
                    JsonObject(json - "hapticsOn" + ("haptics" to JsonPrimitive(if (on) "Full" else "Off")))
                },
                2 to { json -> JsonObject(json + ("firstRunAt" to JsonPrimitive(1))) }
            )
        )
        val migrated = migrator.migrate(JsonObject(mapOf("hapticsOn" to JsonPrimitive(true))))
        assertEquals(3, migrated.getValue("version").jsonPrimitive.int)
        assertEquals("Full", migrated.getValue("haptics").jsonPrimitive.content)
        assertEquals(1, migrated.getValue("firstRunAt").jsonPrimitive.int)
    }

    @Test
    fun migrationOnlyRunsFromStoredVersion() {
        var ran = 0
        val migrator = SettingsMigrator(
            currentVersion = 2,
            migrations = mapOf(
                1 to { json ->
                    ran++
                    json
                }
            )
        )
        migrator.migrate(JsonObject(mapOf("version" to JsonPrimitive(2))))
        assertEquals(0, ran)
        migrator.migrate(JsonObject(mapOf("version" to JsonPrimitive(1))))
        assertEquals(1, ran)
    }

    @Test
    fun missingMigrationIsCorruption() = runTest {
        val serializer = SettingsSerializer(SettingsMigrator(currentVersion = 2, migrations = emptyMap()))
        assertThrows(CorruptionException::class.java) {
            kotlinx.coroutines.runBlocking { serializer.read("""{"version":1}""") }
        }
    }
}
