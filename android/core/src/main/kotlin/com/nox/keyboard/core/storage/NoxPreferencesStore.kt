package com.nox.keyboard.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val NOX_PREFERENCES_NAME = "nox_keyboard_preferences"

val Context.noxDataStore: DataStore<Preferences> by preferencesDataStore(
    name = NOX_PREFERENCES_NAME
)

/**
 * Centralized DataStore wrapper for Nox Keyboard settings.
 * Patch 01 establishes the foundation keys without feature-specific business logic.
 */
class NoxPreferencesStore(
    private val dataStore: DataStore<Preferences>,
) {
    object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_LOCALE = stringPreferencesKey("active_locale")
        val TELEMETRY_OPT_IN = booleanPreferencesKey("telemetry_opt_in")

        // Patch 03 layout & interaction preferences
        val ALPHA_LAYOUT = stringPreferencesKey("alpha_layout")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val AUTO_CAPITALIZATION = booleanPreferencesKey("auto_capitalization")
        val KEY_HEIGHT_DP = intPreferencesKey("key_height_dp")
        val KEYBOARD_HEIGHT_SCALE = floatPreferencesKey("keyboard_height_scale")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val FLOATING_MODE = booleanPreferencesKey("floating_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val HAPTIC_DURATION_MS = intPreferencesKey("haptic_duration_ms")
        val TOOLBAR_ORDER = stringPreferencesKey("toolbar_order")

        // Patch 05 smart typing preferences
        val SUGGESTIONS_ENABLED = booleanPreferencesKey("suggestions_enabled")
        val AUTOCORRECT_ENABLED = booleanPreferencesKey("autocorrect_enabled")
        val AUTO_PUNCTUATION_ENABLED = booleanPreferencesKey("auto_punctuation_enabled")
        val PERSONALIZATION_ENABLED = booleanPreferencesKey("personalization_enabled")

        // Patch 06 swipe & gesture preferences
        val SWIPE_TYPING_ENABLED = booleanPreferencesKey("swipe_typing_enabled")
        val SWIPE_SENSITIVITY = floatPreferencesKey("swipe_sensitivity")
        val SWIPE_TRAIL_ENABLED = booleanPreferencesKey("swipe_trail_enabled")

        // Patch 08 clipboard privacy & retention preferences
        val CLIPBOARD_HISTORY_ENABLED = booleanPreferencesKey("clipboard_history_enabled")
        val CLIPBOARD_RETENTION_HOURS = intPreferencesKey("clipboard_retention_hours")
        val CLIPBOARD_MAX_ENTRIES = intPreferencesKey("clipboard_max_entries")

        // Patch 09 emoji & online media provider privacy preferences
        val EMOJI_SKIN_TONE = stringPreferencesKey("emoji_skin_tone")
        val ONLINE_MEDIA_ENABLED = booleanPreferencesKey("online_media_enabled")
        val MEDIA_PROVIDER_ID = stringPreferencesKey("media_provider_id")

        // Patch 10 theme studio preferences
        val THEME_SYNC_MODE = stringPreferencesKey("theme_sync_mode")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")

        // Patch 12 AI writing assistant privacy & provider preferences
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val AI_EXTERNAL_CONSENT = booleanPreferencesKey("ai_external_consent")
        val AI_PROVIDER_PREF = stringPreferencesKey("ai_provider_pref")

        // Patch 15 local-first typing analytics preference
        val ANALYTICS_ENABLED = booleanPreferencesKey("analytics_enabled")
    }

    val themeMode: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE] ?: "system"
    }

    val activeLocale: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_LOCALE] ?: "en_US"
    }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode
        }
    }

    suspend fun setActiveLocale(localeTag: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_LOCALE] = localeTag
        }
    }
}
