package com.hermes.nativeagent.data.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed AES-256-GCM secret store sealed by Android Keystore.
 * API keys and tokens are encrypted before being stored in private SharedPreferences.
 */
class KeystoreVault(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedKeyStore: KeyStore? = null

    private fun openKeyStore(): KeyStore? {
        cachedKeyStore?.let { return it }
        return synchronized(this) {
            cachedKeyStore ?: runCatching {
                KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            }.getOrNull()?.also { cachedKeyStore = it }
        }
    }

    private fun getOrCreateKey(forceRegenerate: Boolean = false): SecretKey? {
        return runCatching {
            val ks = openKeyStore() ?: return null
            if (forceRegenerate) {
                runCatching { ks.deleteEntry(KEY_ALIAS) }
            } else {
                val existing = runCatching { ks.getKey(KEY_ALIAS, null) }.getOrNull()
                if (existing is SecretKey) return existing
            }

            val generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            generator.init(spec)
            generator.generateKey()
        }.getOrNull()
    }

    fun putSecret(key: String, value: String) {
        if (key.isBlank()) return
        if (value.isBlank()) {
            removeSecret(key)
            return
        }
        val stored = encryptAndStore(key, value, forceRegenerate = false)
        if (!stored) {
            // Retry once with a fresh Keystore key if the previous key became permanently invalidated
            cachedKeyStore = null
            encryptAndStore(key, value, forceRegenerate = true)
        }
    }

    private fun encryptAndStore(key: String, value: String, forceRegenerate: Boolean): Boolean {
        return runCatching {
            val secretKey = getOrCreateKey(forceRegenerate) ?: return false
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val encoded = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            prefs.edit().putString(key, encoded).apply()
            true
        }.getOrDefault(false)
    }

    fun getSecret(key: String): String {
        if (key.isBlank()) return ""
        val raw = runCatching { prefs.getString(key, null) }.getOrNull() ?: return ""
        val parts = raw.split(":", limit = 2)
        if (parts.size != 2) return ""
        return runCatching {
            val secretKey = getOrCreateKey() ?: return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun hasSecret(key: String): Boolean = getSecret(key).isNotBlank()

    fun removeSecret(key: String) {
        runCatching { prefs.edit().remove(key).apply() }
    }

    fun clearAll() {
        runCatching { prefs.edit().clear().apply() }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "hermes_native_vault_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "hermes_vault_encrypted"
    }
}
