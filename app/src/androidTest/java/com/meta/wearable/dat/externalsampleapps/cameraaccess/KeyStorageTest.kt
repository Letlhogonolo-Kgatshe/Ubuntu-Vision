package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.content.Context
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.KeystoreKey
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.SecretBox
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Checks the encrypted API keys inside the installed app, without changing them (read only, safe on the owner's
 * phone). Run with `am instrument -w -e class …KeyStorageTest`. Optional `-e expect name:sha256prefix,…` compares
 * each key with a hash taken before an upgrade, so nothing secret is ever printed.
 */
@RunWith(AndroidJUnit4::class)
class KeyStorageTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val getters: Map<String, () -> String> = mapOf(
        "geminiAPIKey" to { SettingsManager.geminiAPIKey },
        "claudeAPIKey" to { SettingsManager.claudeAPIKey },
        "openAIAPIKey" to { SettingsManager.openAIAPIKey },
        "tavilyAPIKey" to { SettingsManager.tavilyAPIKey },
        "openClawHookToken" to { SettingsManager.openClawHookToken },
        "openClawGatewayToken" to { SettingsManager.openClawGatewayToken },
    )

    @Test fun keystoreRoundTrip() {
        val box = SecretBox(KeystoreKey::get)
        val sealed = box.seal("round-trip check")
        assertEquals("round-trip check", box.open(sealed))
    }

    @Test fun savedKeysAreEncryptedAndReadable() {
        SettingsManager.init(context)
        val prefs = context.getSharedPreferences(SettingsManager.PREFS_NAME, Context.MODE_PRIVATE)
        val expected = InstrumentationRegistry.getArguments().getString("expect").orEmpty()
            .split(',').filter { ':' in it }.associate { it.substringBefore(':') to it.substringAfter(':') }

        for ((name, get) in getters) {
            val value = get()
            assertFalse("$name still stored in plain text", prefs.contains(name))
            assertFalse("$name can't be decrypted", SettingsManager.isKeyUnreadable(name))
            val hash = sha256(value).take(12)
            Log.i("KeyStorage", "$name: ${if (value.isEmpty()) "not set" else "set, ${value.length} chars"}, encrypted=${prefs.contains("secure.$name")}")
            expected[name]?.let { assertEquals("$name changed during the upgrade", it, hash) }
        }
        assertFalse("grokAPIKey still in plain text", prefs.contains("grokAPIKey"))
        assertFalse("hermesAPIKey still in plain text", prefs.contains("hermesAPIKey"))
    }

    private fun sha256(s: String) =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}
