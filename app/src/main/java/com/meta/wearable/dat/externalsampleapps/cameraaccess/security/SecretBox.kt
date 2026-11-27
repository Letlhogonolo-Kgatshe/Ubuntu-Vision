package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Seals short strings (API keys, tokens) with AES-GCM. On the phone the key comes from the Android Keystore
 * ([KeystoreKey]), so it never leaves the secure hardware; in unit tests any AES key works.
 *
 * Sealed text looks like `v1:<iv base64>:<ciphertext+tag base64>`. [open] returns null for anything it can't
 * decrypt (wrong or lost key, damaged text) instead of throwing.
 */
class SecretBox(private val key: () -> SecretKey) {

    fun seal(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        // No IV passed in: the provider picks a fresh random one each time (the Keystore insists on that).
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val sealed = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + B64.encodeToString(cipher.iv) + ":" + B64.encodeToString(sealed)
    }

    fun open(sealed: String): String? = runCatching {
        require(sealed.startsWith(PREFIX))
        val parts = sealed.removePrefix(PREFIX).split(':')
        require(parts.size == 2)
        val iv = B64D.decode(parts[0])
        val body = B64D.decode(parts[1])
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
        String(cipher.doFinal(body), Charsets.UTF_8)
    }.getOrNull()

    companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val PREFIX = "v1:"
        private const val TAG_BITS = 128
        private val B64 = Base64.getEncoder()
        private val B64D = Base64.getDecoder()
    }
}
