package com.oneorigin.originagent.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts credentials at rest. Production uses a non-exportable Android Keystore key;
 * tests use an explicit pass-through so they never touch platform crypto.
 */
interface SecretCipher {
    fun encrypt(plain: String): String
    fun decrypt(stored: String): String?
}

/**
 * AES-256-GCM with a key that never leaves the Android Keystore. Values are stored as
 * `v1:<base64(iv + ciphertext + tag)>`. Legacy plaintext values are accepted on read and
 * are re-encrypted the next time the credential is saved.
 */
object KeystoreSecretCipher : SecretCipher {
    private const val PREFIX = "v1:"
    private const val KEY_ALIAS = "origin.remote.api-keys.v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private val lock = Any()

    override fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        synchronized(lock) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val payload = ByteArray(1 + iv.size + encrypted.size)
            payload[0] = iv.size.toByte()
            iv.copyInto(payload, 1)
            encrypted.copyInto(payload, 1 + iv.size)
            return PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
        }
    }

    override fun decrypt(stored: String): String? {
        if (stored.isEmpty()) return ""
        // Older builds stored credentials in plain text. Read them once; the next save
        // rewrites the value with encryption.
        if (!stored.startsWith(PREFIX)) return stored
        return runCatching {
            synchronized(lock) {
                val payload = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
                if (payload.isEmpty()) return ""
                val ivLength = payload[0].toInt() and 0xFF
                require(ivLength in 1..payload.size - 2) { "Malformed encrypted credential" }
                val iv = payload.copyOfRange(1, 1 + ivLength)
                val body = payload.copyOfRange(1 + ivLength, payload.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
                String(cipher.doFinal(body), Charsets.UTF_8)
            }
        }.getOrNull()
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .setUserAuthenticationRequired(false)
                .build()
        )
        return generator.generateKey()
    }
}

/**
 * Explicitly for JVM tests only. It stores values unchanged so the real store and registry
 * can be exercised without Android Keystore. Never wire this into production.
 */
object PassThroughSecretCipher : SecretCipher {
    override fun encrypt(plain: String): String = plain
    override fun decrypt(stored: String): String? = stored
}
