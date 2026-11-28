package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** "Delete all my data", on a fake app data folder laid out like the phone's. */
class DataWipeTest {
    @get:Rule val tmp = TemporaryFolder()

    private lateinit var data: File
    private lateinit var ext: File

    private fun put(root: File, path: String, bytes: Int = 10) =
        File(root, path).apply { parentFile!!.mkdirs(); writeBytes(ByteArray(bytes)) }

    /** Every store the app has today, plus the packs. */
    private fun fakePhone() {
        data = tmp.newFolder("data")
        ext = tmp.newFolder("ext")
        listOf(
            "files/conversations.json", "files/activity_log.json", "files/memory.json", "files/known_faces.json", "files/notes.json",
            "files/meetings.json", "files/meals.json", "files/meals/1.jpg", "files/nudges.json",
            "files/photos/a.jpg", "files/documents/id.pdf", "files/sos/clip.m4a",
            "shared_prefs/openvision_settings.xml", "shared_prefs/alerts.xml", "shared_prefs/plan.xml",
            "shared_prefs/trip.xml", "shared_prefs/grocery.xml", "shared_prefs/debug_fab.xml",
            "cache/images/meal_capture.jpg", "databases/some.db", "app_webview/Cookies", "code_cache/x",
            "no_backup/other",
        ).forEach { put(data, it) }
        put(data, "files/translate/nllb/model.bin", 1_000)
        put(data, "files/voices/kokoro-en/model.onnx", 300)
        put(data, "files/gemma/gemma.litertlm", 2_000)
        put(data, "no_backup/gemma-cache/prog.bin", 500)
        put(data, "shared_prefs/offline_brain.xml", 5)
        put(ext, "files/translate-import/pack.zip", 50)
        put(ext, "files/exported.txt")
        put(ext, "cache/tmp.bin")
    }

    private fun extFiles() = File(ext, "files")
    private fun wipe(keepPacks: Boolean) =
        DataWipe.wipe(data, listOf(extFiles(), File(ext, "cache")), keepPacks, extFiles())

    @Test fun keepingPacksDeletesEveryPersonalStore() {
        fakePhone()
        val r = wipe(keepPacks = true)
        assertTrue(r.ok)
        assertEquals(emptyList<String>(), DataWipe.leftovers(data))
        listOf("files/translate/nllb/model.bin", "files/voices/kokoro-en/model.onnx", "files/gemma/gemma.litertlm",
            "no_backup/gemma-cache/prog.bin", "shared_prefs/offline_brain.xml").forEach {
            assertTrue("$it kept", File(data, it).exists())
        }
        assertFalse(File(data, "files/memory.json").exists())
        assertFalse(File(data, "files/photos").exists())
        assertFalse(File(data, "shared_prefs/openvision_settings.xml").exists())
        assertFalse(File(data, "databases").exists())
        assertFalse(File(data, "no_backup/other").exists())
        assertTrue(File(extFiles(), "translate-import/pack.zip").exists())
        assertFalse(File(extFiles(), "exported.txt").exists())
        assertFalse(File(ext, "cache/tmp.bin").exists())
    }

    @Test fun removingPacksTooLeavesNothing() {
        fakePhone()
        assertTrue(wipe(keepPacks = false).ok)
        assertEquals(emptyList<String>(), data.listFiles()!!.map { it.name })
        assertEquals(emptyList<String>(), extFiles().listFiles()!!.map { it.name })
    }

    @Test fun storesAddedLaterAreDeletedToo() {
        fakePhone()
        put(data, "files/some_future_store.json")
        put(data, "shared_prefs/new_feature.xml")
        wipe(keepPacks = true)
        assertFalse(File(data, "files/some_future_store.json").exists())
        assertFalse(File(data, "shared_prefs/new_feature.xml").exists())
    }

    @Test fun packSizeCountsOnlyPacks() {
        fakePhone()
        assertEquals(1_000L + 300 + 2_000 + 500 + 5 + 50, DataWipe.packBytes(data, extFiles()))
    }

    @Test fun nativeLibraryLinkIsLeftAlone() {
        fakePhone()
        put(data, "lib/libfoo.so")
        wipe(keepPacks = false)
        assertTrue(File(data, "lib/libfoo.so").exists())
    }

    @Test fun wipingTwiceIsHarmless() {
        fakePhone()
        wipe(keepPacks = true)
        val again = wipe(keepPacks = true)
        assertTrue(again.ok)
        assertEquals(0, again.deleted)
    }

    @Test fun missingFoldersAreFine() {
        data = tmp.newFolder("empty")
        val r = DataWipe.wipe(data, listOf(File(data, "nope")), keepPacks = true, externalFilesDir = null)
        assertTrue(r.ok)
        assertEquals(0L, DataWipe.packBytes(data, null))
    }

    @Test fun sizesReadNaturally() {
        assertEquals("2.6 GB", DataWipe.formatBytes(2_600_000_000))
        assertEquals("513 MB", DataWipe.formatBytes(513_400_000))
        assertEquals("12 KB", DataWipe.formatBytes(12_345))
    }
}
