package com.nox.keyboard.core.bridge

import kotlinx.serialization.Serializable

/**
 * Shared Platform Channel contract between Android Native and the Flutter Companion App.
 * Every channel name and method name here must match `flutter_app/lib/core/bridge/nox_platform_channel.dart`.
 */
object NoxBridgeContract {
    const val METHOD_CHANNEL_NAME: String = "com.nox.keyboard/bridge"
    const val EVENT_CHANNEL_NAME: String = "com.nox.keyboard/events"

    object Methods {
        const val GET_APP_IDENTITY: String = "getAppIdentity"
        const val GET_ENVIRONMENT_CONFIG: String = "getEnvironmentConfig"
        const val GET_IME_REGISTRATION_STATUS: String = "getImeRegistrationStatus"
        const val OPEN_SYSTEM_IME_SETTINGS: String = "openSystemImeSettings"
        const val OPEN_INPUT_METHOD_PICKER: String = "openInputMethodPicker"

        // Patch 11 Companion App live settings & management methods
        const val GET_SETTINGS_SNAPSHOT: String = "getSettingsSnapshot"
        const val UPDATE_SETTING: String = "updateSetting"
        const val CLEAR_LEARNED_DATA: String = "clearLearnedData"
        const val GET_LANGUAGE_STATE: String = "getLanguageState"
        const val SET_ACTIVE_LANGUAGE: String = "setActiveLanguage"
        const val GET_THEME_STATE: String = "getThemeState"
        const val APPLY_THEME: String = "applyTheme"
    }
}

@Serializable
data class ImeRegistrationStatus(
    val isEnabledInSystem: Boolean,
    val isSelectedAsDefault: Boolean,
    val imeId: String,
)

/**
 * Native handler interface implemented in `:app` and bound to Flutter's MethodChannel.
 */
interface NoxBridgeHandler {
    fun getAppIdentity(): Map<String, Any>
    fun getEnvironmentConfig(): Map<String, Any>
    fun getImeRegistrationStatus(): Map<String, Any>
    fun openSystemImeSettings(): Boolean
    fun openInputMethodPicker(): Boolean
    suspend fun getSettingsSnapshot(): Map<String, Any>
    suspend fun updateSetting(key: String, value: Any): Boolean
    suspend fun clearLearnedData(): Boolean
}
