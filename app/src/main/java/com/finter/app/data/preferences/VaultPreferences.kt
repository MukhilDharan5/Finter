package com.finter.app.data.preferences

import android.content.Context
import com.finter.app.security.EncryptedPayload
import com.finter.app.security.KeystoreKeyManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class VaultSettings(
    val currencyCode: String = "USD",
    val biometricLockEnabled: Boolean = false,
    val screenPrivacyEnabled: Boolean = true,
    val instantLogOnCategoryTap: Boolean = false,
)

/**
 * Stores user preferences encrypted via Android Keystore AES-256-GCM so even
 * vault configuration metadata stays protected at rest.
 */
class VaultPreferences(
    context: Context,
    private val keyManager: KeystoreKeyManager,
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<VaultSettings> = _settings.asStateFlow()

    fun update(transform: (VaultSettings) -> VaultSettings) {
        val updated = transform(_settings.value)
        saveSettings(updated)
        _settings.value = updated
    }

    private fun loadSettings(): VaultSettings {
        val ct = prefs.getString(KEY_SETTINGS_CT, null) ?: return VaultSettings()
        val iv = prefs.getString(KEY_SETTINGS_IV, null) ?: return VaultSettings()

        return try {
            val decrypted = keyManager.decryptBytes(EncryptedPayload(ct, iv))
            val json = JSONObject(decrypted.toString(Charsets.UTF_8))
            VaultSettings(
                currencyCode = json.optString("currencyCode", "USD"),
                biometricLockEnabled = json.optBoolean("biometricLockEnabled", false),
                screenPrivacyEnabled = json.optBoolean("screenPrivacyEnabled", true),
                instantLogOnCategoryTap = json.optBoolean("instantLogOnCategoryTap", false),
            )
        } catch (_: Exception) {
            VaultSettings()
        }
    }

    private fun saveSettings(settings: VaultSettings) {
        val json = JSONObject().apply {
            put("currencyCode", settings.currencyCode)
            put("biometricLockEnabled", settings.biometricLockEnabled)
            put("screenPrivacyEnabled", settings.screenPrivacyEnabled)
            put("instantLogOnCategoryTap", settings.instantLogOnCategoryTap)
        }
        val plainBytes = json.toString().toByteArray(Charsets.UTF_8)
        val encrypted = keyManager.encryptBytes(plainBytes)
        plainBytes.fill(0)

        prefs.edit()
            .putString(KEY_SETTINGS_CT, encrypted.ciphertextBase64)
            .putString(KEY_SETTINGS_IV, encrypted.ivBase64)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "finter_encrypted_prefs"
        private const val KEY_SETTINGS_CT = "settings_ct"
        private const val KEY_SETTINGS_IV = "settings_iv"
    }
}
