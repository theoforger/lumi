package com.theoforger.lumi.core.apps

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileAppSnapshotStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val apps = listOf(
        AppInfo(AppKey("com.example.mail", "com.example.mail.Main", 0), "Mail", 1_700_000_000_000),
        AppInfo(AppKey("org.ü.café", ".Main", 10), "Café ☕", 42, isMainProfile = false)
    )

    private fun store(file: File = File(tmp.root, "snapshot.json")) = FileAppSnapshotStore(file)

    @Test
    fun roundTrips() {
        val store = store()
        store.write(apps)
        assertEquals(apps, store.read())
    }

    @Test
    fun missingFileReadsAsNull() {
        assertNull(store().read())
    }

    @Test
    fun corruptFileReadsAsNull() {
        val file = tmp.newFile("snapshot.json").apply { writeText("{\"format\":1,\"apps\":[{\"key\":") }
        assertNull(store(file).read())
    }

    @Test
    fun nonObjectFileReadsAsNull() {
        val file = tmp.newFile("snapshot.json").apply { writeText("[1,2,3]") }
        assertNull(store(file).read())
    }

    @Test
    fun otherFormatVersionIsIgnored() {
        val file = tmp.newFile("snapshot.json").apply { writeText("{\"format\":999,\"apps\":[]}") }
        assertNull(store(file).read())
    }

    @Test
    fun overwritesAndLeavesNoTempFile() {
        val file = File(tmp.root, "nested/dir/snapshot.json")
        val store = store(file)
        store.write(apps)
        store.write(apps.take(1))
        assertEquals(apps.take(1), store.read())
        assertFalse(File(file.parentFile, "snapshot.json.tmp").exists())
    }

    @Test
    fun ignoresUnknownFields() {
        val file = tmp.newFile("snapshot.json").apply {
            writeText(
                """{"format":1,"future":true,"apps":[{"key":{"packageName":"p","activity":"a","userSerial":0},""" +
                    """"label":"L","firstInstallTime":5,"iconHint":"x"}]}"""
            )
        }
        assertEquals(listOf(AppInfo(AppKey("p", "a", 0), "L", 5)), store(file).read())
    }
}
