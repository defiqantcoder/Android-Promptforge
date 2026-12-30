package com.promptforge.android.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

fun interface ApiKeyProvider {
    fun loadApiKey(): Result<String>
}

/**
 * Hardware-backed Android Keystore vault for the Gemini API key.
 *
 * Security invariants:
 * 1. The raw Gemini API key is encrypted with an AES-256-GCM key held inside `AndroidKeyStore`.
 * 2. Only `[ivLength][iv][ciphertext+authTag]` is written to `noBackupFilesDir/api_key_vault.bin`.
 * 3. The decrypted key is `internal` and only read inside [GeminiClient] — never exposed to UI state or logs.
 */
class ApiKeyVault(context: Context) : ApiKeyProvider {
    private val appContext = context.applicationContext
    private val vaultFile = File(appContext.noBackupFilesDir, VAULT_FILE_NAME)
    private val pocketPalTokenFile = File(appContext.noBackupFilesDir, POCKETPAL_TOKEN_FILE_NAME)
    private val lock = Any()

    fun setApiKey(rawKey: String): Result<Unit> = synchronized(lock) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("API key cannot be empty."))
        }
        if (trimmed.length < MIN_KEY_LENGTH) {
            return Result.failure(
                IllegalArgumentException("API key looks too short. Please paste a valid Gemini API key."),
            )
        }
        return writeSecretToFile(vaultFile, trimmed, "Failed to encrypt and save API key to Android Keystore.")
    }

    fun hasApiKey(): Boolean = synchronized(lock) {
        loadApiKey().isSuccess
    }

    fun deleteApiKey(): Result<Unit> = synchronized(lock) {
        runCatching {
            if (vaultFile.exists() && !vaultFile.delete()) {
                error("Could not delete encrypted vault file")
            }
            if (!pocketPalTokenFile.exists()) {
                val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                if (ks.containsAlias(KEY_ALIAS)) {
                    ks.deleteEntry(KEY_ALIAS)
                }
            }
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = {
                Result.failure(IllegalStateException("Failed to remove the API key from Android Keystore."))
            },
        )
    }

    override fun loadApiKey(): Result<String> = synchronized(lock) {
        readSecretFromFile(vaultFile, MISSING_KEY_MSG)
    }

    fun setPocketPalToken(rawToken: String): Result<Unit> = synchronized(lock) {
        val trimmed = rawToken.trim()
        if (trimmed.isEmpty()) {
            return deletePocketPalToken()
        }
        return writeSecretToFile(
            pocketPalTokenFile,
            trimmed,
            "Failed to encrypt and save PocketPal token to Android Keystore.",
        )
    }

    fun hasPocketPalToken(): Boolean = synchronized(lock) {
        loadPocketPalToken().isSuccess
    }

    fun deletePocketPalToken(): Result<Unit> = synchronized(lock) {
        runCatching {
            if (pocketPalTokenFile.exists() && !pocketPalTokenFile.delete()) {
                error("Could not delete encrypted PocketPal token file")
            }
            if (!vaultFile.exists()) {
                val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                if (ks.containsAlias(KEY_ALIAS)) {
                    ks.deleteEntry(KEY_ALIAS)
                }
            }
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = {
                Result.failure(IllegalStateException("Failed to remove the PocketPal token from Android Keystore."))
            },
        )
    }

    fun loadPocketPalToken(): Result<String> = synchronized(lock) {
        readSecretFromFile(pocketPalTokenFile, MISSING_POCKETPAL_TOKEN_MSG)
    }

    private fun writeSecretToFile(targetFile: File, secret: String, errorMessage: String): Result<Unit> {
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            require(iv.isNotEmpty() && iv.size <= 32) { "Unexpected GCM IV size" }
            val encrypted = cipher.doFinal(secret.encodeToByteArray())

            val payload = ByteArray(1 + iv.size + encrypted.size)
            payload[0] = iv.size.toByte()
            System.arraycopy(iv, 0, payload, 1, iv.size)
            System.arraycopy(encrypted, 0, payload, 1 + iv.size, encrypted.size)

            val parent = targetFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val tmpFile = File(parent, ".${targetFile.name}.tmp")
            try {
                FileOutputStream(tmpFile).use { fos ->
                    fos.write(payload)
                    fos.fd.sync()
                }
                if (!tmpFile.renameTo(targetFile)) {
                    targetFile.writeBytes(payload)
                    tmpFile.delete()
                }
            } finally {
                if (tmpFile.exists()) {
                    tmpFile.delete()
                }
            }
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { Result.failure(IllegalStateException(errorMessage)) },
        )
    }

    private fun readSecretFromFile(targetFile: File, missingMessage: String): Result<String> {
        if (!targetFile.exists()) {
            return Result.failure(IllegalStateException(missingMessage))
        }
        return runCatching {
            val bytes = targetFile.readBytes()
            require(bytes.size > 16) { "Corrupt vault payload" }
            val ivSize = bytes[0].toInt() and 0xFF
            require(ivSize in 12..32 && bytes.size > 1 + ivSize) { "Invalid GCM IV header" }
            val iv = bytes.copyOfRange(1, 1 + ivSize)
            val cipherText = bytes.copyOfRange(1 + ivSize, bytes.size)

            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val entry = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
                ?: error("Missing Keystore key entry")

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, entry.secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plain = cipher.doFinal(cipherText).decodeToString().trim()
            plain.ifEmpty { error("Blank secret") }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(IllegalStateException(missingMessage)) },
        )
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "PromptForgeGeminiVaultKey_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val VAULT_FILE_NAME = "api_key_vault.bin"
        private const val POCKETPAL_TOKEN_FILE_NAME = "pocketpal_token_vault.bin"
        private const val MIN_KEY_LENGTH = 12
        const val MISSING_KEY_MSG =
            "Gemini API key is not configured. Open Settings to save your key in Android Keystore."
        const val MISSING_POCKETPAL_TOKEN_MSG =
            "PocketPal AI bearer token is not configured."
    }
}
