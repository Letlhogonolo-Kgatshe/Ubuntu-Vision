package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * The app's AES-256 key in the Android Keystore, used to encrypt API keys and tokens in Settings.
 * Created on first use. If the Keystore can't give it back (for example after the phone's data was moved to a
 * new device), the old key is useless anyway, so it is replaced; whatever was sealed with it reads as empty and
 * the owner types the key in again.
 */
object KeystoreKey {
    private const val STORE = "AndroidKeyStore"
    private const val ALIAS = "openvision_settings_secrets"

    @Volatile private var cached: SecretKey? = null

    fun get(): SecretKey = cached ?: synchronized(this) { cached ?: load().also { cached = it } }

    /** "Delete all my data": removes the key, so anything sealed with it can never be opened again. */
    fun delete() = synchronized(this) {
        cached = null
        runCatching { KeyStore.getInstance(STORE).apply { load(null) }.deleteEntry(ALIAS) }.isSuccess
    }

    private fun load(): SecretKey {
        val ks = KeyStore.getInstance(STORE).apply { load(null) }
        try {
            (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        } catch (e: UnrecoverableKeyException) {
            ks.deleteEntry(ALIAS)
        }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }
}
