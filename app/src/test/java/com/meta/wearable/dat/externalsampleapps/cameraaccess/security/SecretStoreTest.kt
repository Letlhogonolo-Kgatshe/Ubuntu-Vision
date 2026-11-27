package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class SecretStoreTest {
    private fun aesKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private val key = aesKey()
    private val box = SecretBox { key }
    private val realKey = "AIza" + "x".repeat(35)

    @Test fun sealThenOpenGivesTheSameText() {
        listOf(realKey, "", "sk-ant-ünïcode ✓ key", "a".repeat(500)).forEach {
            val sealed = box.seal(it)
            assertTrue(sealed.startsWith(SecretBox.PREFIX))
            assertFalse("plain text must not show in the sealed value", it.isNotEmpty() && sealed.contains(it))
            assertEquals(it, box.open(sealed))
        }
    }

    @Test fun sameTextSealsDifferentlyEachTime() {
        assertNotEquals(box.seal(realKey), box.seal(realKey))
    }

    @Test fun wrongKeyOrDamagedTextOpensToNull() {
        val sealed = box.seal(realKey)
        assertNull(SecretBox { aesKey() }.open(sealed))
        assertNull(box.open(sealed.dropLast(4) + "AAAA"))
        assertNull(box.open("not sealed"))
        assertNull(box.open("v1:%%%:%%%"))
    }

    @Test fun migrationEncryptsPlainKeysAndDeletesThePlainCopy() {
        val prefs = FakePrefs(mutableMapOf("geminiAPIKey" to realKey, "themeMode" to "dark"))
        val store = SecretStore(prefs, box)
        store.migrate(listOf("geminiAPIKey", "claudeAPIKey"))

        assertFalse(prefs.contains("geminiAPIKey"))
        val sealed = prefs.getString(SecretStore.secureName("geminiAPIKey"), null)!!
        assertFalse(sealed.contains(realKey))
        assertEquals(realKey, store.get("geminiAPIKey"))
        assertNull("never saved", store.get("claudeAPIKey"))
        assertEquals("dark", prefs.getString("themeMode", null))

        // A fresh start (new process) reads it back from the sealed copy; running the migration again is harmless.
        val again = SecretStore(prefs, box)
        again.migrate(listOf("geminiAPIKey"))
        assertEquals(realKey, again.get("geminiAPIKey"))
    }

    @Test fun ifEncryptionFailsThePlainKeyIsKept() {
        val prefs = FakePrefs(mutableMapOf("geminiAPIKey" to realKey))
        val broken = SecretBox { throw IllegalStateException("keystore unavailable") }
        val store = SecretStore(prefs, broken)
        store.migrate(listOf("geminiAPIKey"))
        assertEquals(realKey, prefs.getString("geminiAPIKey", null))
        assertEquals(realKey, store.get("geminiAPIKey"))
    }

    @Test fun lostKeystoreKeyReadsAsEmptyAndAsksAgain() {
        val prefs = FakePrefs(mutableMapOf())
        SecretStore(prefs, box).set("claudeAPIKey", "sk-ant-secret-value-123")

        // New device / reset Keystore: a different key.
        val problems = mutableListOf<String>()
        val store = SecretStore(prefs, SecretBox { aesKey() }) { problems += it }
        assertEquals("", store.get("claudeAPIKey"))
        assertTrue(store.isUnreadable("claudeAPIKey"))
        assertTrue(problems.none { it.contains("sk-ant") })

        store.set("claudeAPIKey", "sk-ant-new-value-456")
        assertFalse(store.isUnreadable("claudeAPIKey"))
        assertEquals("sk-ant-new-value-456", store.get("claudeAPIKey"))
    }

    @Test fun setStoresOnlySealedTextAndBlankStaysBlank() {
        val prefs = FakePrefs(mutableMapOf())
        val store = SecretStore(prefs, box)
        store.set("tavilyAPIKey", "tvly-abcdefghijklmnop")
        assertTrue(prefs.all.values.none { it.toString().contains("tvly-") })
        assertEquals("tvly-abcdefghijklmnop", SecretStore(prefs, box).get("tavilyAPIKey"))
        store.set("tavilyAPIKey", "")
        assertEquals("", SecretStore(prefs, box).get("tavilyAPIKey"))
    }

    /** In-memory SharedPreferences, enough for SecretStore. */
    private class FakePrefs(private val map: MutableMap<String, Any?>) : SharedPreferences {
        override fun getAll(): MutableMap<String, *> = map
        override fun getString(key: String?, defValue: String?) = map[key] as String? ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?) = defValues
        override fun getInt(key: String?, defValue: Int) = defValue
        override fun getLong(key: String?, defValue: Long) = defValue
        override fun getFloat(key: String?, defValue: Float) = defValue
        override fun getBoolean(key: String?, defValue: Boolean) = defValue
        override fun contains(key: String?) = map.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            val puts = mutableMapOf<String, Any?>()
            val removes = mutableSetOf<String>()
            var clear = false
            override fun putString(key: String, value: String?) = apply { puts[key] = value }
            override fun putStringSet(key: String, values: MutableSet<String>?) = apply { puts[key] = values }
            override fun putInt(key: String, value: Int) = apply { puts[key] = value }
            override fun putLong(key: String, value: Long) = apply { puts[key] = value }
            override fun putFloat(key: String, value: Float) = apply { puts[key] = value }
            override fun putBoolean(key: String, value: Boolean) = apply { puts[key] = value }
            override fun remove(key: String) = apply { removes += key }
            override fun clear() = apply { clear = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clear) map.clear()
                removes.forEach { map.remove(it) }
                map.putAll(puts)
            }
        }
    }
}
