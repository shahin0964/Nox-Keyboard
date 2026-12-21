package com.nox.keyboard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.noxDataStore: DataStore<Preferences> by preferencesDataStore(name = "nox_keyboard_prefs")

enum class KeyboardLayoutId(val id: String, val displayName: String, val spaceLabel: String, val isBengali: Boolean) {
    ENGLISH("en_qwerty", "English (QWERTY)", "English", false),
    BN_AVRO("bn_avro", "বাংলা (অভ্র ফোনেটিক)", "অভ্র", true),
    BN_PROBHAT("bn_probhat", "বাংলা (প্রভাত)", "প্রভাত", true),
    BN_JATIYO("bn_jatiyo", "বাংলা (জাতীয়)", "জাতীয়", true);

    companion object {
        fun fromId(id: String?): KeyboardLayoutId = entries.find { it.id == id } ?: ENGLISH
    }
}

enum class SpaceSwipeMode(val id: String, val label: String) {
    SWITCH_LANGUAGE("language", "Switch Language (Ridmik style)"),
    MOVE_CURSOR("cursor", "Move Cursor");

    companion object {
        fun fromId(id: String?): SpaceSwipeMode = entries.find { it.id == id } ?: SWITCH_LANGUAGE
    }
}

data class NoxSettings(
    val activeLayout: KeyboardLayoutId = KeyboardLayoutId.ENGLISH,
    val enableEnglish: Boolean = true,
    val enableAvro: Boolean = true,
    val enableProbhat: Boolean = true,
    val enableJatiyo: Boolean = true,
    val themeId: String = "system",
    val keyBorders: Boolean = true,
    val customBgColor: Int = 0xFF1B1D22.toInt(),
    val customKeyColor: Int = 0xFF2B2E36.toInt(),
    val customAccentColor: Int = 0xFF0D9488.toInt(),
    val customPhotoUri: String = "",
    val customPhotoAlpha: Int = 65,
    val customBg2Color: Int = 0, // 0 = no gradient
    val customEffect: String = "none", // none, stars, snow, bubbles, hearts, fireflies, borealis, synthwave, orb
    val customGlossy: Boolean = false,
    val heightScalePercent: Int = 100, // 85..125
    val numberRow: Boolean = false,
    val showHintLabels: Boolean = true,
    val keyPopup: Boolean = true,
    val soundEnabled: Boolean = false,
    val soundVolumePercent: Int = 50,
    val soundPack: String = "system",
    val glideTyping: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val vibrationMs: Int = 16,
    val longPressDelayMs: Int = 300,
    val spaceSwipeMode: SpaceSwipeMode = SpaceSwipeMode.SWITCH_LANGUAGE,
    val showSuggestions: Boolean = true,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val nextWordPrediction: Boolean = true,
    val learnUserWords: Boolean = true,
    val suggestContacts: Boolean = false,
    val clipboardEnabled: Boolean = true,
    val clipboardScreenshots: Boolean = false,
    val clipboardRetentionHours: Int = 24,
    val fontStyle: String = "default",
    val typingFontId: String = "normal",
    // ===== v1.2.0 =====
    val seniorMode: Boolean = false,           // big keys + big letters (on/off)
    val seniorHighContrast: Boolean = true,    // black/white/yellow colours while Senior mode is on
    val incognito: Boolean = false,            // learns nothing, saves no clipboard
    val emojiSuggestions: Boolean = true,      // "love" → ❤️ in the suggestion bar
    val grammarCheck: Boolean = true,          // English spelling & grammar fixes
    val banglaConverter: Boolean = true,       // 21 → ২১, December → ডিসেম্বর, "date" → today's date
    val shortcutsEnabled: Boolean = true,      // text shortcuts ("@@" → email)
    val arrowRow: Boolean = false,             // ← ↑ ↓ → row above the space bar row
    val splitMode: String = "auto",            // off / auto (landscape & tablets) / on
    val keyEffect: String = "none"             // none / ripple / sparks / fire / hearts / stars
) {
    fun enabledLayouts(): List<KeyboardLayoutId> {
        val list = mutableListOf<KeyboardLayoutId>()
        if (enableEnglish) list.add(KeyboardLayoutId.ENGLISH)
        if (enableAvro) list.add(KeyboardLayoutId.BN_AVRO)
        if (enableProbhat) list.add(KeyboardLayoutId.BN_PROBHAT)
        if (enableJatiyo) list.add(KeyboardLayoutId.BN_JATIYO)
        return if (list.isEmpty()) listOf(KeyboardLayoutId.ENGLISH) else list
    }
}

class NoxPreferencesRepository(private val context: Context) {

    object Keys {
        val ACTIVE_LAYOUT = stringPreferencesKey("active_layout")
        val ENABLE_ENGLISH = booleanPreferencesKey("enable_english")
        val ENABLE_AVRO = booleanPreferencesKey("enable_avro")
        val ENABLE_PROBHAT = booleanPreferencesKey("enable_probhat")
        val ENABLE_JATIYO = booleanPreferencesKey("enable_jatiyo")
        val THEME_ID = stringPreferencesKey("theme_id")
        val KEY_BORDERS = booleanPreferencesKey("key_borders")
        val CUSTOM_BG_COLOR = intPreferencesKey("custom_bg_color")
        val CUSTOM_KEY_COLOR = intPreferencesKey("custom_key_color")
        val CUSTOM_ACCENT_COLOR = intPreferencesKey("custom_accent_color")
        val CUSTOM_PHOTO_URI = stringPreferencesKey("custom_photo_uri")
        val CUSTOM_PHOTO_ALPHA = intPreferencesKey("custom_photo_alpha")
        val CUSTOM_BG2_COLOR = intPreferencesKey("custom_bg2_color")
        val CUSTOM_EFFECT = stringPreferencesKey("custom_effect")
        val CUSTOM_GLOSSY = booleanPreferencesKey("custom_glossy")
        val HEIGHT_SCALE = intPreferencesKey("height_scale")
        val NUMBER_ROW = booleanPreferencesKey("number_row")
        val SHOW_HINTS = booleanPreferencesKey("show_hints")
        val KEY_POPUP = booleanPreferencesKey("key_popup")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = intPreferencesKey("sound_volume")
        val SOUND_PACK = stringPreferencesKey("sound_pack")
        val GLIDE_TYPING = booleanPreferencesKey("glide_typing")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val VIBRATION_MS = intPreferencesKey("vibration_ms")
        val LONG_PRESS_DELAY = intPreferencesKey("long_press_delay")
        val SPACE_SWIPE_MODE = stringPreferencesKey("space_swipe_mode")
        val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val NEXT_WORD_PREDICTION = booleanPreferencesKey("next_word_prediction")
        val LEARN_USER_WORDS = booleanPreferencesKey("learn_user_words")
        val SUGGEST_CONTACTS = booleanPreferencesKey("suggest_contacts")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val CLIPBOARD_SCREENSHOTS = booleanPreferencesKey("clipboard_screenshots")
        val CLIPBOARD_RETENTION_HOURS = intPreferencesKey("clipboard_retention_hours")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val TYPING_FONT_ID = stringPreferencesKey("typing_font_id")
        val SENIOR_MODE = booleanPreferencesKey("senior_mode")
        val SENIOR_HIGH_CONTRAST = booleanPreferencesKey("senior_high_contrast")
        val INCOGNITO = booleanPreferencesKey("incognito")
        val EMOJI_SUGGESTIONS = booleanPreferencesKey("emoji_suggestions")
        val GRAMMAR_CHECK = booleanPreferencesKey("grammar_check")
        val BANGLA_CONVERTER = booleanPreferencesKey("bangla_converter")
        val SHORTCUTS_ENABLED = booleanPreferencesKey("shortcuts_enabled")
        val ARROW_ROW = booleanPreferencesKey("arrow_row")
        val SPLIT_MODE = stringPreferencesKey("split_mode")
        val KEY_EFFECT = stringPreferencesKey("key_effect")
    }

    val settingsFlow: Flow<NoxSettings> = context.noxDataStore.data.map { p ->
        NoxSettings(
            activeLayout = KeyboardLayoutId.fromId(p[Keys.ACTIVE_LAYOUT]),
            enableEnglish = p[Keys.ENABLE_ENGLISH] ?: true,
            enableAvro = p[Keys.ENABLE_AVRO] ?: true,
            enableProbhat = p[Keys.ENABLE_PROBHAT] ?: true,
            enableJatiyo = p[Keys.ENABLE_JATIYO] ?: true,
            themeId = p[Keys.THEME_ID] ?: "system",
            keyBorders = p[Keys.KEY_BORDERS] ?: true,
            customBgColor = p[Keys.CUSTOM_BG_COLOR] ?: 0xFF1B1D22.toInt(),
            customKeyColor = p[Keys.CUSTOM_KEY_COLOR] ?: 0xFF2B2E36.toInt(),
            customAccentColor = p[Keys.CUSTOM_ACCENT_COLOR] ?: 0xFF0D9488.toInt(),
            customPhotoUri = p[Keys.CUSTOM_PHOTO_URI] ?: "",
            customPhotoAlpha = p[Keys.CUSTOM_PHOTO_ALPHA] ?: 65,
            customBg2Color = p[Keys.CUSTOM_BG2_COLOR] ?: 0,
            customEffect = p[Keys.CUSTOM_EFFECT] ?: "none",
            customGlossy = p[Keys.CUSTOM_GLOSSY] ?: false,
            heightScalePercent = p[Keys.HEIGHT_SCALE] ?: 100,
            numberRow = p[Keys.NUMBER_ROW] ?: false,
            showHintLabels = p[Keys.SHOW_HINTS] ?: true,
            keyPopup = p[Keys.KEY_POPUP] ?: true,
            soundEnabled = p[Keys.SOUND_ENABLED] ?: false,
            soundVolumePercent = p[Keys.SOUND_VOLUME] ?: 50,
            soundPack = p[Keys.SOUND_PACK] ?: "system",
            glideTyping = p[Keys.GLIDE_TYPING] ?: true,
            vibrationEnabled = p[Keys.VIBRATION_ENABLED] ?: true,
            vibrationMs = p[Keys.VIBRATION_MS] ?: 16,
            longPressDelayMs = p[Keys.LONG_PRESS_DELAY] ?: 300,
            spaceSwipeMode = SpaceSwipeMode.fromId(p[Keys.SPACE_SWIPE_MODE]),
            showSuggestions = p[Keys.SHOW_SUGGESTIONS] ?: true,
            autoCapitalize = p[Keys.AUTO_CAPITALIZE] ?: true,
            doubleSpacePeriod = p[Keys.DOUBLE_SPACE_PERIOD] ?: true,
            nextWordPrediction = p[Keys.NEXT_WORD_PREDICTION] ?: true,
            learnUserWords = p[Keys.LEARN_USER_WORDS] ?: true,
            suggestContacts = p[Keys.SUGGEST_CONTACTS] ?: false,
            clipboardEnabled = p[Keys.CLIPBOARD_ENABLED] ?: true,
            clipboardScreenshots = p[Keys.CLIPBOARD_SCREENSHOTS] ?: false,
            clipboardRetentionHours = p[Keys.CLIPBOARD_RETENTION_HOURS] ?: 24,
            fontStyle = p[Keys.FONT_STYLE] ?: "default",
            typingFontId = p[Keys.TYPING_FONT_ID] ?: "normal",
            seniorMode = p[Keys.SENIOR_MODE] ?: false,
            seniorHighContrast = p[Keys.SENIOR_HIGH_CONTRAST] ?: true,
            incognito = p[Keys.INCOGNITO] ?: false,
            emojiSuggestions = p[Keys.EMOJI_SUGGESTIONS] ?: true,
            grammarCheck = p[Keys.GRAMMAR_CHECK] ?: true,
            banglaConverter = p[Keys.BANGLA_CONVERTER] ?: true,
            shortcutsEnabled = p[Keys.SHORTCUTS_ENABLED] ?: true,
            arrowRow = p[Keys.ARROW_ROW] ?: false,
            splitMode = p[Keys.SPLIT_MODE] ?: "auto",
            keyEffect = p[Keys.KEY_EFFECT] ?: "none"
        )
    }

    suspend fun updateBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        context.noxDataStore.edit { it[key] = value }
    }

    suspend fun updateInt(key: Preferences.Key<Int>, value: Int) {
        context.noxDataStore.edit { it[key] = value }
    }

    suspend fun updateString(key: Preferences.Key<String>, value: String) {
        context.noxDataStore.edit { it[key] = value }
    }

    suspend fun setActiveLayout(layout: KeyboardLayoutId) {
        context.noxDataStore.edit { it[Keys.ACTIVE_LAYOUT] = layout.id }
    }
}
