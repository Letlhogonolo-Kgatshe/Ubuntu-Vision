package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import android.content.SharedPreferences
import java.util.concurrent.ConcurrentHashMap

/**
 * API keys and tokens in the app's preferences, encrypted with [SecretBox]. A value saved as `name` (plain text,
 * from older versions) is moved to `secure.name` (sealed) by [migrate] and the plain copy deleted.
 *
 * Fails safe: if a sealed value can't be opened, [get] returns "" (the user types the key again) and
 * [isUnreadable] says so; if sealing fails, the plain copy is left alone (migration) or the new value is kept in
 * memory only (set), so nothing crashes and no key is lost by this class. [report] gets names only, never values.
 */
class SecretStore(
    private val prefs: SharedPreferences,
    private val box: SecretBox,
    private val report: (String) -> Unit = {},
) {
    private val cache = ConcurrentHashMap<String, String>()
    private val unreadable = ConcurrentHashMap.newKeySet<String>()

    /** Encrypts any plain copies of [names] left by older versions, then deletes the plain copies. */
    fun migrate(names: Collection<String>) {
        for (name in names) {
            if (!prefs.contains(name)) continue
            val plain = runCatching { prefs.getString(name, null) }.getOrNull()
            if (plain == null) continue
            if (prefs.contains(secureName(name))) {
                // Already moved (an earlier run stopped before deleting): the sealed copy wins if it opens.
                if (box.open(prefs.getString(secureName(name), null) ?: "") != null) {
                    prefs.edit().remove(name).commit()
                    continue
                }
            }
            val sealed = runCatching { box.seal(plain) }.getOrNull()
            if (sealed == null || box.open(sealed) != plain) {
                report("Couldn't encrypt $name; left as it was")
                continue
            }
            // commit(), not apply(): the plain copy goes only once the sealed one is safely written.
            if (prefs.edit().putString(secureName(name), sealed).commit()) {
                prefs.edit().remove(name).commit()
                cache[name] = plain
            }
        }
    }

    /** The value, "" if it was saved but can't be read any more, or null if it was never saved. */
    fun get(name: String): String? {
        cache[name]?.let { return it }
        val sealed = prefs.getString(secureName(name), null)
        if (sealed != null) {
            val plain = box.open(sealed)
            if (plain == null) {
                if (unreadable.add(name)) report("Saved $name can't be decrypted; treating it as empty")
                return ""
            }
            cache[name] = plain
            return plain
        }
        // A plain copy only survives if migration couldn't encrypt it.
        return prefs.getString(name, null)
    }

    fun set(name: String, value: String) {
        cache[name] = value
        unreadable.remove(name)
        val sealed = runCatching { box.seal(value) }.getOrNull()
        if (sealed != null) {
            prefs.edit().putString(secureName(name), sealed).remove(name).apply()
        } else {
            // Never fall back to plain text: keep it for this session and drop any stale saved copy.
            prefs.edit().remove(secureName(name)).remove(name).apply()
            report("Couldn't encrypt $name; kept for this session only")
        }
    }

    /** True when a saved value couldn't be decrypted (the Settings screen asks for it again). */
    fun isUnreadable(name: String) = name in unreadable

    /** After the preferences were wiped (Settings > Reset). */
    fun forget() {
        cache.clear()
        unreadable.clear()
    }

    companion object {
        fun secureName(name: String) = "secure.$name"
    }
}
