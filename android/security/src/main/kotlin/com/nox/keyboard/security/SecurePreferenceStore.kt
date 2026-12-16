package com.nox.keyboard.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Hardware-backed encrypted preference store for sensitive client credentials
 * (such as short-lived session auth tokens or optional media provider keys).
 * Uses Android Keystore MasterKey (AES256-GCM) via AndroidX Security Crypto.
 */
class SecurePreferenceStore(
    context: Context,
    fileName: String = DEFAULT_FILE_NAME,
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context.applicationContext,
            fileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getString(key: String): String? = prefs.getString(key, null)

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val DEFAULT_FILE_NAME = "nox_secure_prefs"
        const val KEY_SESSION_ACCESS_TOKEN = "session_access_token"
        const val KEY_SESSION_REFRESH_TOKEN = "session_refresh_token"
        const val KEY_MEDIA_API_KEY = "media_provider_api_key"
    }
}
