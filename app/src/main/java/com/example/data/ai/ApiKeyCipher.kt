/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.ai

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 08-007: the single at-rest encoding for AI API keys in DataStore.
 *
 * Values are AES-GCM encrypted under an AndroidKeyStore key before they reach
 * DataStore, so the preferences file alone does not yield a usable credential.
 * Legacy plaintext values (written before this existed) are read back as-is and
 * re-encrypted on the next write. Where the platform keystore is unavailable
 * (tests, exotic devices) values fall back to a tagged plaintext encoding so
 * behaviour is unchanged instead of failing closed on a missing provider.
 */
object ApiKeyCipher {

    private const val TAG = "ApiKeyCipher"
    private const val KEY_ALIAS = "ironpulse_api_key_store"
    private const val PREFIX = "enc:v1:"
    private const val PLAIN_PREFIX = "plain:v1:"

    fun encrypt(plain: String): String {
        if (plain.isBlank()) return plain
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val ct = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            PREFIX + iv + ":" + ct
        } catch (e: Exception) {
            Log.w(TAG, "keystore encryption unavailable; storing tagged plaintext", e)
            PLAIN_PREFIX + plain
        }
    }

    fun decrypt(stored: String?): String {
        if (stored.isNullOrBlank()) return ""
        return when {
            stored.startsWith(PLAIN_PREFIX) -> stored.removePrefix(PLAIN_PREFIX)
            stored.startsWith(PREFIX) -> try {
                val parts = stored.removePrefix(PREFIX).split(":", limit = 2)
                if (parts.size != 2) return ""
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey(),
                    GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP))
                )
                String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
            } catch (e: Exception) {
                Log.w(TAG, "could not decrypt stored API key", e)
                ""
            }
            else -> stored // legacy plaintext written before encryption existed
        }
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }
}
