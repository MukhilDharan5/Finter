package com.finter.app.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

data class EncryptedPayload(
    val ciphertextBase64: String,
    val ivBase64: String,
)

enum class HardwareBacking {
    STRONGBOX,
    TRUSTED_ENVIRONMENT,
    SOFTWARE_OR_UNKNOWN,
}

data class VaultSecurityInfo(
    val databaseCipherSuite: String,
    val keyWrapAlgorithm: String,
    val hardwareBacking: HardwareBacking,
    val databaseSizeBytes: Long,
    val keyAlias: String,
)

/**
 * Manages the Android Keystore AES-256-GCM wrapping key and the randomly generated
 * 256-bit SQLCipher database master key stored wrapped at rest.
 */
class KeystoreKeyManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        ensureMasterKeyExists()
    }

    fun getOrCreateDatabaseKey(): ByteArray {
        val existingCipher = prefs.getString(KEY_DB_CIPHERTEXT, null)
        val existingIv = prefs.getString(KEY_DB_IV, null)

        if (existingCipher != null && existingIv != null) {
            return decryptBytes(EncryptedPayload(existingCipher, existingIv))
        }

        val rawKey = ByteArray(DATABASE_KEY_BYTES).apply {
            SecureRandom().nextBytes(this)
        }
        val wrapped = encryptBytes(rawKey)
        prefs.edit()
            .putString(KEY_DB_CIPHERTEXT, wrapped.ciphertextBase64)
            .putString(KEY_DB_IV, wrapped.ivBase64)
            .apply()
        return rawKey
    }

    fun encryptBytes(plainBytes: ByteArray): EncryptedPayload {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, getMasterKey())
        }
        val ivBytes = cipher.iv
        val encryptedBytes = cipher.doFinal(plainBytes)
        return EncryptedPayload(
            ciphertextBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(ivBytes, Base64.NO_WRAP),
        )
    }

    fun decryptBytes(payload: EncryptedPayload): ByteArray {
        val ciphertextBytes = Base64.decode(payload.ciphertextBase64, Base64.NO_WRAP)
        val ivBytes = Base64.decode(payload.ivBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, getMasterKey(), GCMParameterSpec(GCM_TAG_BITS, ivBytes))
        }
        return cipher.doFinal(ciphertextBytes)
    }

    fun getSecurityInfo(databaseName: String): VaultSecurityInfo {
        val dbFile: File = appContext.getDatabasePath(databaseName)
        val dbSize = if (dbFile.exists()) dbFile.length() else 0L
        return VaultSecurityInfo(
            databaseCipherSuite = "SQLCipher 4 (AES-256-CBC + HMAC-SHA512)",
            keyWrapAlgorithm = "Android Keystore AES-256-GCM",
            hardwareBacking = inspectHardwareBacking(),
            databaseSizeBytes = dbSize,
            keyAlias = MASTER_KEY_ALIAS,
        )
    }

    private fun inspectHardwareBacking(): HardwareBacking {
        return try {
            val secretKey = getMasterKey()
            val factory = SecretKeyFactory.getInstance(secretKey.algorithm, KEYSTORE_PROVIDER)
            val keyInfo = factory.getKeySpec(secretKey, KeyInfo::class.java) as KeyInfo
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                when (keyInfo.securityLevel) {
                    KeyProperties.SECURITY_LEVEL_STRONGBOX -> HardwareBacking.STRONGBOX
                    KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT,
                    KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE -> HardwareBacking.TRUSTED_ENVIRONMENT
                    else -> HardwareBacking.SOFTWARE_OR_UNKNOWN
                }
            } else {
                @Suppress("DEPRECATION")
                if (keyInfo.isInsideSecureHardware) {
                    HardwareBacking.TRUSTED_ENVIRONMENT
                } else {
                    HardwareBacking.SOFTWARE_OR_UNKNOWN
                }
            }
        } catch (_: Exception) {
            HardwareBacking.SOFTWARE_OR_UNKNOWN
        }
    }

    private fun ensureMasterKeyExists() {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (keyStore.containsAlias(MASTER_KEY_ALIAS)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                generateMasterKey(useStrongBox = true)
                return
            } catch (_: StrongBoxUnavailableException) {
                // Fall back to TEE-backed Keystore when dedicated StrongBox HSM is absent.
            } catch (_: Exception) {
                // Some OEMs throw ProviderException instead of StrongBoxUnavailableException.
            }
        }
        generateMasterKey(useStrongBox = false)
    }

    private fun generateMasterKey(useStrongBox: Boolean) {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val specBuilder = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)

        if (useStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            specBuilder.setIsStrongBoxBacked(true)
        }

        keyGenerator.init(specBuilder.build())
        keyGenerator.generateKey()
    }

    private fun getMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        return keyStore.getKey(MASTER_KEY_ALIAS, null) as SecretKey
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "FinterDatabaseWrapKey_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val DATABASE_KEY_BYTES = 32
        private const val PREFS_NAME = "finter_vault_keystore"
        private const val KEY_DB_CIPHERTEXT = "wrapped_db_key_ct"
        private const val KEY_DB_IV = "wrapped_db_key_iv"
    }
}
