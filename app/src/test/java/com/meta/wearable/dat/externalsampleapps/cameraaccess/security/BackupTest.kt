package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Random

/** "Back up my data" / "Restore from a backup": the encryption, the file format and what goes in. */
class BackupTest {
    @get:Rule val tmp = TemporaryFolder()

    /** Few iterations so the tests are quick; the phone uses [BackupCrypto.DEFAULT_ITERATIONS]. */
    private val iters = 1_000
    private val pass = "correct horse battery staple".toCharArray()
    private val secrets = listOf("geminiAPIKey", "claudeAPIKey", "grokAPIKey")

    private fun seal(plain: ByteArray, p: CharArray = pass): ByteArray {
        val out = ByteArrayOutputStream()
        BackupCrypto.encrypt(out, p, iters).use { it.write(plain) }
        return out.toByteArray()
    }

    private fun open(file: ByteArray, p: CharArray = pass) = BackupCrypto.decrypt(ByteArrayInputStream(file), p).use { it.readBytes() }

    private inline fun <reified T : Throwable> assertThrows(block: () -> Unit) {
        try {
            block()
            fail("expected ${T::class.java.simpleName}")
        } catch (e: Throwable) {
            if (e !is T) throw AssertionError("expected ${T::class.java.simpleName}, got $e", e)
        }
    }

    // ---- crypto ----

    @Test fun roundTripsSmallEmptyAndMultiChunk() {
        val rnd = Random(1)
        for (size in listOf(0, 1, 100, BackupCrypto.CHUNK - 1, BackupCrypto.CHUNK, BackupCrypto.CHUNK + 1, 3 * BackupCrypto.CHUNK + 17)) {
            val data = ByteArray(size).also(rnd::nextBytes)
            assertArrayEquals("size $size", data, open(seal(data)))
        }
    }

    @Test fun sameDataEncryptsDifferentlyEachTime() {
        val data = "hello".toByteArray()
        assertFalse(seal(data).contentEquals(seal(data))) // fresh salt and nonce
    }

    @Test fun wrongPassphraseFailsBeforeAnythingIsRead() {
        val file = seal("secret memories".toByteArray())
        assertThrows<BackupCrypto.WrongPassphrase> { BackupCrypto.decrypt(ByteArrayInputStream(file), "wrong passphrase!".toCharArray()) }
    }

    @Test fun tamperedOrTruncatedFilesAreDamaged() {
        val data = ByteArray(2 * BackupCrypto.CHUNK + 5).also(Random(2)::nextBytes)
        val file = seal(data)
        // A flipped byte in the body.
        val flipped = file.copyOf().also { it[BackupCrypto.HEADER_LEN + 100] = (it[BackupCrypto.HEADER_LEN + 100].toInt() xor 1).toByte() }
        assertThrows<BackupCrypto.Damaged> { open(flipped) }
        // Cut off at a chunk boundary (the last chunk dropped) and mid-chunk.
        val firstTwo = BackupCrypto.HEADER_LEN + 2 * (4 + BackupCrypto.CHUNK + 16)
        assertThrows<BackupCrypto.Damaged> { open(file.copyOf(firstTwo)) }
        assertThrows<BackupCrypto.Damaged> { open(file.copyOf(file.size - 3)) }
        // Junk after the end.
        assertThrows<BackupCrypto.Damaged> { open(file + byteArrayOf(0)) }
        // A changed header (iterations) changes the key, so it reads as a wrong passphrase, never as data.
        val hdr = file.copyOf().also { it[10] = (it[10].toInt() xor 1).toByte() }
        assertThrows<java.io.IOException> { open(hdr) }
    }

    @Test fun headerIsVersioned() {
        val file = seal("x".toByteArray())
        assertEquals("OVBK", String(file.copyOf(4)))
        val h = BackupCrypto.readHeader(ByteArrayInputStream(file))
        assertEquals(BackupCrypto.VERSION, h.version)
        assertEquals(BackupCrypto.KDF_PBKDF2_SHA256, h.kdf)
        assertEquals(iters, h.iterations)
        // A newer format is refused with its own message, not as a wrong passphrase.
        val newer = file.copyOf().also { it[4] = 0; it[5] = (BackupCrypto.VERSION + 1).toByte() }
        assertThrows<BackupCrypto.TooNew> { BackupCrypto.decrypt(ByteArrayInputStream(newer), pass) }
        // Something that isn't a backup at all.
        assertThrows<BackupCrypto.NotABackup> { BackupCrypto.readHeader(ByteArrayInputStream("PK\u0003\u0004hello".toByteArray())) }
        assertThrows<BackupCrypto.NotABackup> { BackupCrypto.readHeader(ByteArrayInputStream(ByteArray(0))) }
        // A crafted file asking for billions of iterations is refused, not run.
        val slow = file.copyOf().also { it[7] = 0x7f }
        assertThrows<BackupCrypto.Damaged> { BackupCrypto.readHeader(ByteArrayInputStream(slow)) }
    }

    @Test fun strengthHint() {
        assertEquals(BackupCrypto.Strength.TOO_SHORT, BackupCrypto.strength("abc123"))
        assertEquals(BackupCrypto.Strength.WEAK, BackupCrypto.strength("aaaaaaaaaa"))
        assertEquals(BackupCrypto.Strength.WEAK, BackupCrypto.strength("password"))
        assertEquals(BackupCrypto.Strength.OK, BackupCrypto.strength("sunflower22x"))
        assertEquals(BackupCrypto.Strength.STRONG, BackupCrypto.strength("correct horse battery staple"))
    }

    // ---- contents ----

    private fun put(root: File, path: String, text: String = "data") = File(root, path).apply { parentFile!!.mkdirs(); writeText(text) }

    private val settingsXml = """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="secure.geminiAPIKey">v1:sealed-gemini</string>
    <string name="grokAPIKey">plain-old-grok</string>
    <string name="emergencyContact">+27 82 000 0000</string>
    <boolean name="appLockEnabled" value="true" />
    <int name="textScale" value="3" />
</map>
"""

    /** Laid out like the phone's data folder. */
    private fun fakePhone(name: String = "data"): File {
        val data = tmp.newFolder(name)
        listOf(
            "files/conversations.json", "files/memory.json", "files/known_faces.json", "files/notes.json",
            "files/meetings.json", "files/meals.json", "files/meals/1.jpg", "files/nudges.json",
            "files/photos/a.jpg", "files/documents/id.pdf", "files/sos/clip.m4a",
            "shared_prefs/alerts.xml", "shared_prefs/plan.xml", "shared_prefs/home.xml", "shared_prefs/grocery.xml",
            // not in a backup:
            "files/translate/nllb/model.bin", "files/voices/kokoro-en/model.onnx", "files/gemma/gemma.task",
            "shared_prefs/offline_brain.xml", "shared_prefs/trip.xml", "shared_prefs/debug_fab.xml",
            "shared_prefs/acdc-shared-pref-encrypted.xml", "shared_prefs/com.google.mlkit.internal.xml",
            "shared_prefs/android.app.ActivityThread.IDS.xml", "files/phenotype_storage_info", "files/profileInstalled",
            "cache/images/x.jpg", "code_cache/a", "databases/x.db", "no_backup/gemma-cache/prog.bin", "app_dxmaker_cache/a",
        ).forEach { put(data, it, "$name:$it") }
        put(data, BackupContents.SETTINGS_FILE, settingsXml)
        return data
    }

    @Test fun contentsListIsTheOwnersDataOnly() {
        val data = fakePhone()
        val list = BackupContents.list(data)
        assertEquals(
            listOf(
                "files/conversations.json", "files/documents/id.pdf", "files/known_faces.json", "files/meals.json",
                "files/meals/1.jpg", "files/meetings.json", "files/memory.json", "files/notes.json", "files/nudges.json",
                "files/photos/a.jpg", "files/sos/clip.m4a",
                "shared_prefs/alerts.xml", "shared_prefs/grocery.xml", "shared_prefs/home.xml",
                "shared_prefs/openvision_settings.xml", "shared_prefs/plan.xml",
            ).sorted(),
            list,
        )
        // Never a pack, whatever the zip says.
        DataWipe.PACKS.forEach { assertFalse(it, BackupContents.inScope(it)); assertFalse(BackupContents.inScope("$it/x")) }
        listOf("../evil", "files/../../evil", "/etc/passwd", "files//x", "lib/libx.so", "databases/x.db").forEach {
            assertFalse(it, BackupContents.inScope(it))
        }
    }

    private fun backup(data: File, keys: Map<String, String>?): ByteArray {
        val out = ByteArrayOutputStream()
        BackupContents.write(data, BackupCrypto.encrypt(out, pass, iters), "1.0 (1)", 1_700_000_000_000, keys, secrets)
        return out.toByteArray()
    }

    @Test fun backupLeavesKeysOutUnlessAsked() {
        val data = fakePhone()
        val staging = File(tmp.root, "staging")
        val u = BackupContents.unpack(BackupCrypto.decrypt(ByteArrayInputStream(backup(data, null)), pass), staging)
        assertFalse(u.manifest.includesKeys)
        assertTrue(u.keys.isEmpty())
        val xml = File(staging, BackupContents.SETTINGS_FILE).readText()
        assertFalse(xml, xml.contains("secure.geminiAPIKey") || xml.contains("sealed-gemini"))
        assertFalse(xml.contains("plain-old-grok"))
        assertTrue(xml.contains("emergencyContact") && xml.contains("+27 82 000 0000"))
        assertTrue(xml.contains("appLockEnabled") && xml.contains("textScale"))
        assertEquals(16, u.manifest.fileCount)
        assertEquals(BackupContents.list(data), BackupContents.list(staging))
        assertEquals("data:files/photos/a.jpg", File(staging, "files/photos/a.jpg").readText())

        val withKeys = BackupContents.unpack(
            BackupCrypto.decrypt(ByteArrayInputStream(backup(data, mapOf("geminiAPIKey" to "AIza-test"))), pass),
            File(tmp.root, "staging2"),
        )
        assertTrue(withKeys.manifest.includesKeys)
        assertEquals(mapOf("geminiAPIKey" to "AIza-test"), withKeys.keys)
    }

    @Test fun restoreReplacesDataKeepsPacksAndPhoneOnlyFiles() {
        val old = fakePhone("old")
        val file = backup(old, null)
        // A different phone (or later state): other data, its own sealed key and pairing.
        val now = fakePhone("now")
        put(now, "files/photos/new-since.jpg")
        val staging = File(now, "restore_staging")
        BackupContents.unpack(BackupCrypto.decrypt(ByteArrayInputStream(file), pass), staging)
        val keep = BackupContents.prefStrings(File(now, BackupContents.SETTINGS_FILE).readBytes()) { it.startsWith("secure.") }
        assertEquals(mapOf("secure.geminiAPIKey" to "v1:sealed-gemini"), keep)
        val failed = BackupContents.replace(now, staging, keep + mapOf("secure.claudeAPIKey" to "v1:sealed-claude"))
        assertTrue(failed.toString(), failed.isEmpty())

        assertEquals("old:files/memory.json", File(now, "files/memory.json").readText())
        assertFalse(File(now, "files/photos/new-since.jpg").exists())
        assertFalse(staging.exists())
        // Packs, pairing, caches and the trip stay as they were on this phone.
        assertEquals("now:files/gemma/gemma.task", File(now, "files/gemma/gemma.task").readText())
        assertEquals("now:shared_prefs/acdc-shared-pref-encrypted.xml", File(now, "shared_prefs/acdc-shared-pref-encrypted.xml").readText())
        assertEquals("now:shared_prefs/trip.xml", File(now, "shared_prefs/trip.xml").readText())
        // Settings from the backup, with this phone's sealed keys (and the backup's) put back in.
        val prefs = BackupContents.prefStrings(File(now, BackupContents.SETTINGS_FILE).readBytes()) { true }
        assertEquals("+27 82 000 0000", prefs["emergencyContact"])
        assertEquals("v1:sealed-gemini", prefs["secure.geminiAPIKey"])
        assertEquals("v1:sealed-claude", prefs["secure.claudeAPIKey"])
        assertTrue(File(now, BackupContents.SETTINGS_FILE).readText().contains("appLockEnabled"))
    }

    @Test fun wrongPassphraseLeavesNothingBehind() {
        val data = fakePhone()
        val staging = File(tmp.root, "staging")
        assertThrows<BackupCrypto.WrongPassphrase> {
            BackupContents.unpack(BackupCrypto.decrypt(ByteArrayInputStream(backup(data, null)), "not it at all".toCharArray()), staging)
        }
        assertFalse(staging.exists())
    }

    @Test fun zipWithAFileOutsideTheScopeIsRefused() {
        val bytes = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(BackupCrypto.encrypt(bytes, pass, iters)).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry(BackupContents.MANIFEST))
            zip.write("format=openvision-backup\ncontentVersion=1\nfiles=1\n".toByteArray())
            zip.putNextEntry(java.util.zip.ZipEntry("data/files/../../shared_prefs/evil.xml"))
            zip.write("x".toByteArray())
        }
        val staging = File(tmp.root, "staging")
        assertThrows<BackupContents.BadContents> {
            BackupContents.unpack(BackupCrypto.decrypt(ByteArrayInputStream(bytes.toByteArray()), pass), staging)
        }
        assertFalse(File(tmp.root, "shared_prefs/evil.xml").exists())
    }

    @Test fun newerContentVersionIsRefused() {
        val bytes = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(BackupCrypto.encrypt(bytes, pass, iters)).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry(BackupContents.MANIFEST))
            zip.write("format=openvision-backup\ncontentVersion=99\nfiles=0\n".toByteArray())
        }
        assertThrows<BackupCrypto.TooNew> {
            BackupContents.unpack(BackupCrypto.decrypt(ByteArrayInputStream(bytes.toByteArray()), pass), File(tmp.root, "s"))
        }
    }
}
