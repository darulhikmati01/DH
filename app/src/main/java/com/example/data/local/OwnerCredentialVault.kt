package com.example.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed (where supported) Android Keystore AES-256-GCM vault used strictly
 * so the single School Owner can inspect Owner-issued member credentials on-device
 * without ever storing plaintext passwords in Room, SharedPreferences, logs, or Firestore.
 *
 * Login verification ALWAYS continues to use salted PBKDF2-HMAC-SHA256 in [PasswordHasher].
 */
object OwnerCredentialVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "dh01_owner_credential_vault_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH_BYTES = 12
    private const val FORMAT_PREFIX = "v1:"

    @Volatile
    private var cachedKey: SecretKey? = null

    private fun getOrCreateKey(): SecretKey {
        cachedKey?.let { return it }
        synchronized(this) {
            cachedKey?.let { return it }
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                cachedKey = existing
                return existing
            }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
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
            return generator.generateKey().also { cachedKey = it }
        }
    }

    /**
     * Encrypts a password into an authenticated AES-GCM envelope string (`v1:<iv>:<ciphertext>`).
     * Returns empty string on failure — never falls back to plaintext storage.
     */
    fun encryptForOwner(plainPassword: String): String {
        if (plainPassword.isEmpty()) return ""
        return try {
            encryptWithKey(plainPassword, getOrCreateKey(), useKeystoreIv = true)
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Decrypts a previously vaulted password envelope. Returns null if absent or undecryptable.
     */
    fun decryptForOwner(encryptedEnvelope: String): String? {
        if (encryptedEnvelope.isBlank()) return null
        return try {
            decryptWithKey(encryptedEnvelope, getOrCreateKey())
        } catch (_: Exception) {
            null
        }
    }

    internal fun encryptWithKey(
        plainPassword: String,
        key: SecretKey,
        useKeystoreIv: Boolean = false
    ): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        if (useKeystoreIv) {
            // Android Keystore requires provider-generated IV when randomizedEncryptionRequired = true
            cipher.init(Cipher.ENCRYPT_MODE, key)
        } else {
            val iv = ByteArray(IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        val ivBytes = cipher.iv
        val cipherBytes = cipher.doFinal(plainPassword.toByteArray(Charsets.UTF_8))
        val ivB64 = encodeBase64(ivBytes)
        val ctB64 = encodeBase64(cipherBytes)
        return "$FORMAT_PREFIX$ivB64:$ctB64"
    }

    internal fun decryptWithKey(encryptedEnvelope: String, key: SecretKey): String? {
        if (!encryptedEnvelope.startsWith(FORMAT_PREFIX)) return null
        val payload = encryptedEnvelope.removePrefix(FORMAT_PREFIX)
        val sepIndex = payload.indexOf(':')
        if (sepIndex <= 0 || sepIndex >= payload.lastIndex) return null
        val ivBytes = decodeBase64(payload.substring(0, sepIndex))
        val cipherBytes = decodeBase64(payload.substring(sepIndex + 1))
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, ivBytes))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun encodeBase64(bytes: ByteArray): String =
        try {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: RuntimeException) {
            // Fallback for pure JVM unit tests where android.util.Base64 is not mocked
            kotlin.io.encoding.Base64.Default.encode(bytes)
        }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun decodeBase64(encoded: String): ByteArray =
        try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (_: RuntimeException) {
            kotlin.io.encoding.Base64.Default.decode(encoded)
        }
}
