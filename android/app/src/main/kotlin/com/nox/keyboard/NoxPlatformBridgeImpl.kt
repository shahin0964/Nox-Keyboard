package com.nox.keyboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nox.keyboard.core.bridge.NoxBridgeHandler
import com.nox.keyboard.core.config.NoxEnvironmentConfig
import com.nox.keyboard.core.config.NoxIdentity
import com.nox.keyboard.core.storage.noxDataStore
import kotlinx.coroutines.flow.first

/**
 * Real Android implementation of the Flutter <-> Native Platform Channel contract.
 * Uses Android's InputMethodManager and Settings APIs directly (zero mock/fake values).
 */
class NoxPlatformBridgeImpl(
    private val context: Context,
    private val environmentConfig: NoxEnvironmentConfig,
) : NoxBridgeHandler {

    private val expectedImeId: String =
        "${NoxIdentity.PACKAGE_NAME}/${NoxIdentity.IME_SERVICE_CLASS}"

    override fun getAppIdentity(): Map<String, Any> = mapOf(
        "applicationName" to NoxIdentity.APPLICATION_NAME,
        "packageName" to NoxIdentity.PACKAGE_NAME,
        "organization" to NoxIdentity.ORGANIZATION,
        "imeServiceClass" to NoxIdentity.IME_SERVICE_CLASS,
    )

    override fun getEnvironmentConfig(): Map<String, Any> = mapOf(
        "environment" to environmentConfig.environment.id,
        "versionName" to environmentConfig.versionName,
        "versionCode" to environmentConfig.versionCode,
        "apiBaseUrl" to environmentConfig.apiBaseUrl,
        "enableVerboseLogging" to environmentConfig.enableVerboseLogging,
        "isDebugBuild" to environmentConfig.isDebugBuild,
    )

    override fun getImeRegistrationStatus(): Map<String, Any> {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val isEnabled = imm?.enabledInputMethodList?.any { info ->
            info.packageName == NoxIdentity.PACKAGE_NAME
        } ?: false

        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD,
        )
        val isSelected = defaultIme == expectedImeId ||
            (defaultIme?.startsWith("${NoxIdentity.PACKAGE_NAME}/") == true)

        return mapOf(
            "isEnabledInSystem" to isEnabled,
            "isSelectedAsDefault" to isSelected,
            "imeId" to expectedImeId,
        )
    }

    override fun openSystemImeSettings(): Boolean {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    override fun openInputMethodPicker(): Boolean {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return false
        imm.showInputMethodPicker()
        return true
    }

    override suspend fun getSettingsSnapshot(): Map<String, Any> {
        val prefs = context.noxDataStore.data.first()
        val result = LinkedHashMap<String, Any>()
        prefs.asMap().forEach { (key, value) ->
            result[key.name] = value
        }
        return result
    }

    override suspend fun updateSetting(key: String, value: Any): Boolean {
        if (key.isBlank()) return false
        return runCatching {
            context.noxDataStore.edit { prefs ->
                when (value) {
                    is Boolean -> prefs[booleanPreferencesKey(key)] = value
                    is Int -> prefs[intPreferencesKey(key)] = value
                    is Double -> prefs[floatPreferencesKey(key)] = value.toFloat()
                    is Float -> prefs[floatPreferencesKey(key)] = value
                    is String -> prefs[stringPreferencesKey(key)] = value
                    else -> return@edit
                }
            }
            true
        }.getOrDefault(false)
    }

    override suspend fun clearLearnedData(): Boolean {
        // Signals native IME via DataStore timestamp so running service clears learned data immediately
        return updateSetting("learned_data_cleared_at", System.currentTimeMillis().toString())
    }
}
