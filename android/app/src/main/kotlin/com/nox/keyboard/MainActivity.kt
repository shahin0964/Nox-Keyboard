package com.nox.keyboard

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.nox.keyboard.core.config.NoxIdentity
import com.nox.keyboard.languages.BuiltInLanguagePacks
import com.nox.keyboard.themes.NoxDesignTokens
import com.nox.keyboard.themes.NoxThemePalette
import com.nox.keyboard.themes.ThemeStudioRepository
import kotlinx.coroutines.launch

private enum class SettingsSection(val title: String, val icon: String) {
    ROOT("Nox Keyboard Settings", "⌨"),
    LANGUAGES("Languages", "🌐"),
    PREFERENCES("Preferences", "⚙"),
    THEME("Theme", "🎨"),
    CORRECTIONS("Corrections & suggestions", "A✓"),
    GLIDE("Glide typing", "〰"),
    VOICE("Voice typing", "🎤"),
    CLIPBOARD("Clipboard", "📋"),
    DICTIONARY("Dictionary", "📖"),
    EMOJI_MEDIA("Emojis, Stickers & GIFs", "😀"),
    PRIVACY("Privacy", "🛡"),
    ABOUT("About", "ℹ"),
}

/**
 * Gboard-inspired Nox Keyboard Companion & Settings Activity (Patch 17).
 *
 * Provides real Android IME setup controls, live typing playground, and organized
 * Gboard-style Settings sections persisted directly to DataStore via [NoxPlatformBridgeImpl].
 */
class MainActivity : AppCompatActivity() {

    private lateinit var bridge: NoxPlatformBridgeImpl
    private lateinit var palette: NoxThemePalette
    private lateinit var rootScroll: ScrollView
    private lateinit var contentContainer: LinearLayout

    private var activeSection: SettingsSection = SettingsSection.ROOT
    private var settingsSnapshot: MutableMap<String, Any> = LinkedHashMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bridge = (application as NoxApplication).container.bridgeHandler

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        palette = if (isDark) NoxDesignTokens.Dark else NoxDesignTokens.Light

        rootScroll = ScrollView(this).apply {
            setBackgroundColor(palette.backgroundArgb.toInt())
            isFillViewport = true
        }

        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(18)
            setPadding(pad, pad, pad, pad)
        }

        ViewCompat.setOnApplyWindowInsetsListener(contentContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val pad = dp(18)
            view.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom)
            insets
        }

        rootScroll.addView(contentContainer)
        setContentView(rootScroll)
        loadSettingsAndRender()
    }

    override fun onResume() {
        super.onResume()
        loadSettingsAndRender()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (activeSection != SettingsSection.ROOT) {
            activeSection = SettingsSection.ROOT
            renderCurrentSection()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    private fun loadSettingsAndRender() {
        lifecycleScope.launch {
            settingsSnapshot = bridge.getSettingsSnapshot().toMutableMap()
            renderCurrentSection()
        }
    }

    private fun persistToggle(key: String, value: Any) {
        settingsSnapshot[key] = value
        lifecycleScope.launch {
            bridge.updateSetting(key, value)
        }
    }

    private fun renderCurrentSection() {
        contentContainer.removeAllViews()
        when (activeSection) {
            SettingsSection.ROOT -> renderRootDashboard()
            SettingsSection.LANGUAGES -> renderLanguagesSection()
            SettingsSection.PREFERENCES -> renderPreferencesSection()
            SettingsSection.THEME -> renderThemeSection()
            SettingsSection.CORRECTIONS -> renderCorrectionsSection()
            SettingsSection.GLIDE -> renderGlideSection()
            SettingsSection.VOICE -> renderVoiceSection()
            SettingsSection.CLIPBOARD -> renderClipboardSection()
            SettingsSection.DICTIONARY -> renderDictionarySection()
            SettingsSection.EMOJI_MEDIA -> renderEmojiMediaSection()
            SettingsSection.PRIVACY -> renderPrivacySection()
            SettingsSection.ABOUT -> renderAboutSection()
        }
        rootScroll.scrollTo(0, 0)
    }

    private fun renderRootDashboard() {
        val status = bridge.getImeRegistrationStatus()
        val enabled = status["isEnabledInSystem"] == true
        val selected = status["isSelectedAsDefault"] == true
        val green = 0xFF16A34A.toInt()
        val amber = 0xFFD97706.toInt()

        // Header
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(14))
        }
        headerRow.addView(TextView(this).apply {
            text = NoxIdentity.APPLICATION_NAME
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        headerRow.addView(
            createPill(
                label = if (enabled && selected) "Active" else "Setup",
                color = if (enabled && selected) green else amber,
            ),
        )
        contentContainer.addView(headerRow)

        // Setup Card (compact when already active)
        val setupCard = createCard().apply {
            addView(createStatusRow("System Keyboard", createPill(if (enabled) "Enabled" else "Not enabled", if (enabled) green else amber)))
            addView(createStatusRow("Default Keyboard", createPill(if (selected) "Selected" else "Not selected", if (selected) green else amber)))

            val btnRow = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(10) }
            }
            btnRow.addView(createActionButton("Enable Keyboard", primary = !enabled) {
                bridge.openSystemImeSettings()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(6) }
            })
            btnRow.addView(createActionButton("Set Default", primary = enabled && !selected) {
                bridge.openInputMethodPicker()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(6) }
            })
            addView(btnRow)
        }
        contentContainer.addView(setupCard)

        // Typing Playground
        val playground = createCard().apply {
            addView(createSectionHeader("TYPING PLAYGROUND"))
            addView(EditText(this@MainActivity).apply {
                hint = "Tap here to test Nox Keyboard…"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                setTextColor(palette.textPrimaryArgb.toInt())
                setHintTextColor(palette.textSecondaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                background = roundedBox(palette.surfaceElevatedArgb.toInt(), palette.borderSubtleArgb.toInt(), 12)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(6) }
            })
        }
        contentContainer.addView(playground)

        // Gboard-inspired Settings List
        val activeLocale = settingsSnapshot["active_locale"] as? String ?: "en_US"
        val activeTheme = settingsSnapshot["active_theme_id"] as? String ?: "nox_dark"

        val settingsList = listOf(
            Triple(SettingsSection.LANGUAGES, activeLocale, "21 offline language packs"),
            Triple(SettingsSection.PREFERENCES, "Keys, layout, sound & vibration", null),
            Triple(SettingsSection.THEME, activeTheme, null),
            Triple(SettingsSection.CORRECTIONS, "Autocorrect, suggestions & auto-cap", null),
            Triple(SettingsSection.GLIDE, "Swipe typing & cursor control", null),
            Triple(SettingsSection.VOICE, "On-device & Android speech recognition", null),
            Triple(SettingsSection.CLIPBOARD, "Opt-in history & privacy controls", null),
            Triple(SettingsSection.DICTIONARY, "Personal words & learned data", null),
            Triple(SettingsSection.EMOJI_MEDIA, "Emoji, Kaomoji & Tenor provider", null),
            Triple(SettingsSection.PRIVACY, "Local-first & zero keystroke logging", null),
            Triple(SettingsSection.ABOUT, "v${BuildConfig.VERSION_NAME} · ${NoxIdentity.PACKAGE_NAME}", null),
        )

        settingsList.forEach { (section, subtitle, _) ->
            contentContainer.addView(createSettingsNavRow(section, subtitle))
        }
    }

    private fun renderSectionTopBar(section: SettingsSection) {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(16))
        }
        val backBtn = TextView(this).apply {
            text = "←"
            contentDescription = "Back to settings"
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setPadding(0, dp(4), dp(14), dp(4))
            setOnClickListener {
                activeSection = SettingsSection.ROOT
                renderCurrentSection()
            }
        }
        val title = TextView(this).apply {
            text = section.title
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        }
        bar.addView(backBtn)
        bar.addView(title)
        contentContainer.addView(bar)
    }

    private fun renderLanguagesSection() {
        renderSectionTopBar(SettingsSection.LANGUAGES)
        contentContainer.addView(createSectionHeader("KEYBOARD LANGUAGES & LAYOUTS"))
        val currentLocale = settingsSnapshot["active_locale"] as? String ?: "en_US"
        BuiltInLanguagePacks.all().forEach { pack ->
            val isSelected = pack.metadata.id == currentLocale
            val row = createCard().apply {
                setOnClickListener {
                    persistToggle("active_locale", pack.metadata.id)
                    renderCurrentSection()
                }
                addView(
                    createStatusRow(
                        "${pack.metadata.nativeName} (${pack.metadata.displayName})",
                        createPill(
                            if (isSelected) "Active" else pack.metadata.script,
                            if (isSelected) palette.accentArgb.toInt() else palette.textSecondaryArgb.toInt(),
                        ),
                    ),
                )
            }
            contentContainer.addView(row)
        }
    }

    private fun renderPreferencesSection() {
        renderSectionTopBar(SettingsSection.PREFERENCES)
        contentContainer.addView(createSectionHeader("KEYS & LAYOUT"))
        contentContainer.addView(createSwitchRow("Number row", "Show dedicated 1–0 row above letters", "show_number_row", false))
        contentContainer.addView(createSwitchRow("Double-space period", "Double tap spacebar to insert period", "auto_punctuation_enabled", true))
        contentContainer.addView(createSectionHeader("KEY TAP"))
        contentContainer.addView(createSwitchRow("Sound on keypress", "Play system click sound when typing", "sound_enabled", false))
        contentContainer.addView(createSwitchRow("Haptic feedback", "Vibrate gently on keypress", "haptic_enabled", true))
    }

    private fun renderThemeSection() {
        renderSectionTopBar(SettingsSection.THEME)
        contentContainer.addView(createSectionHeader("NOX THEMES"))
        val currentTheme = settingsSnapshot["active_theme_id"] as? String ?: "nox_dark"
        ThemeStudioRepository.builtInThemes().forEach { theme ->
            val isSelected = theme.id == currentTheme
            val card = createCard().apply {
                setOnClickListener {
                    persistToggle("active_theme_id", theme.id)
                    persistToggle("theme_sync_mode", "CUSTOM")
                    renderCurrentSection()
                }
                addView(
                    createStatusRow(
                        theme.name,
                        createPill(
                            if (isSelected) "Applied" else if (theme.isDark) "Dark" else "Light",
                            if (isSelected) palette.accentArgb.toInt() else palette.textSecondaryArgb.toInt(),
                        ),
                    ),
                )
            }
            contentContainer.addView(card)
        }
    }

    private fun renderCorrectionsSection() {
        renderSectionTopBar(SettingsSection.CORRECTIONS)
        contentContainer.addView(createSectionHeader("AUTOMATIC CORRECTIONS"))
        contentContainer.addView(createSwitchRow("Auto-correction", "Correct misspelled words on space", "autocorrect_enabled", true))
        contentContainer.addView(createSwitchRow("Auto-capitalization", "Capitalize first word of each sentence", "auto_capitalization", true))
        contentContainer.addView(createSectionHeader("SUGGESTIONS"))
        contentContainer.addView(createSwitchRow("Suggestion strip", "Show word and next-word predictions", "suggestions_enabled", true))
    }

    private fun renderGlideSection() {
        renderSectionTopBar(SettingsSection.GLIDE)
        contentContainer.addView(createSwitchRow("Enable glide typing", "Swipe finger across letters to type words", "swipe_typing_enabled", true))
        contentContainer.addView(createSwitchRow("Show gesture trail", "Render smooth trail while swiping", "swipe_trail_enabled", true))
    }

    private fun renderVoiceSection() {
        renderSectionTopBar(SettingsSection.VOICE)
        contentContainer.addView(createSwitchRow("Prefer offline recognition", "Use Android on-device SpeechRecognizer when installed", "voice_prefer_offline", true))
        contentContainer.addView(createInfoNote("Microphone permission is requested strictly on-demand only when you tap the Voice button."))
    }

    private fun renderClipboardSection() {
        renderSectionTopBar(SettingsSection.CLIPBOARD)
        contentContainer.addView(createSwitchRow("Local clipboard history", "Off by default. Sensitive clips, OTPs, tokens & cards are excluded.", "clipboard_history_enabled", false))
    }

    private fun renderDictionarySection() {
        renderSectionTopBar(SettingsSection.DICTIONARY)
        contentContainer.addView(createInfoNote("Personal words and learned frequencies stay locally on your device and are never uploaded by default."))
        contentContainer.addView(createActionButton("Clear Learned Typing Data", primary = false) {
            lifecycleScope.launch { bridge.clearLearnedData() }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)).apply {
                topMargin = dp(8)
            }
        })
    }

    private fun renderEmojiMediaSection() {
        renderSectionTopBar(SettingsSection.EMOJI_MEDIA)
        contentContainer.addView(createSwitchRow("Online GIF & Sticker search", "Off by default. Sends search queries to Tenor when enabled.", "online_media_enabled", false))
        contentContainer.addView(createInfoNote("Unicode Emoji, skin tones, favorites, and Kaomoji work 100% offline."))
    }

    private fun renderPrivacySection() {
        renderSectionTopBar(SettingsSection.PRIVACY)
        contentContainer.addView(createSwitchRow("Personalize for you", "Learn local word frequencies (always blocked in passwords & PINs)", "personalization_enabled", true))
        contentContainer.addView(createSwitchRow("Local typing analytics", "Aggregate local counts only; never logs raw keystrokes", "analytics_enabled", true))
        contentContainer.addView(createInfoNote("Zero third-party ad SDKs, zero analytics trackers, zero silent keystroke collection."))
    }

    private fun renderAboutSection() {
        renderSectionTopBar(SettingsSection.ABOUT)
        val card = createCard().apply {
            addView(createStatusRow("Application", createPill(NoxIdentity.APPLICATION_NAME, palette.accentArgb.toInt())))
            addView(createStatusRow("Package", createPill(NoxIdentity.PACKAGE_NAME, palette.textSecondaryArgb.toInt())))
            addView(createStatusRow("Organization", createPill(NoxIdentity.ORGANIZATION, palette.textSecondaryArgb.toInt())))
            addView(createStatusRow("Version", createPill("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", palette.textSecondaryArgb.toInt())))
        }
        contentContainer.addView(card)
    }

    private fun createSettingsNavRow(section: SettingsSection, subtitle: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(14), dp(4), dp(14))
            setOnClickListener {
                activeSection = section
                renderCurrentSection()
            }

            addView(TextView(this@MainActivity).apply {
                text = section.icon
                gravity = Gravity.CENTER
                setTextColor(palette.accentArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                layoutParams = LinearLayout.LayoutParams(dp(38), LinearLayout.LayoutParams.WRAP_CONTENT)
            })

            val col = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), 0, dp(8), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            col.addView(TextView(this@MainActivity).apply {
                text = section.title
                setTextColor(palette.textPrimaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            })
            col.addView(TextView(this@MainActivity).apply {
                text = subtitle
                setTextColor(palette.textSecondaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            })
            addView(col)

            addView(TextView(this@MainActivity).apply {
                text = "›"
                setTextColor(palette.textSecondaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            })
        }
    }

    private fun createSwitchRow(
        title: String,
        subtitle: String,
        prefKey: String,
        defaultValue: Boolean,
    ): LinearLayout {
        val current = (settingsSnapshot[prefKey] as? Boolean) ?: defaultValue
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))

            val col = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = dp(12)
                }
            }
            col.addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(palette.textPrimaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            })
            col.addView(TextView(this@MainActivity).apply {
                text = subtitle
                setTextColor(palette.textSecondaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            })

            val toggle = Switch(this@MainActivity).apply {
                isChecked = current
                setOnCheckedChangeListener { _, checked ->
                    persistToggle(prefKey, checked)
                }
            }
            addView(col)
            addView(toggle)
        }
    }

    private fun createInfoNote(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(palette.textSecondaryArgb.toInt())
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setPadding(0, dp(10), 0, dp(10))
    }

    private fun createCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundedBox(palette.surfaceArgb.toInt(), palette.borderSubtleArgb.toInt(), 16)
        setPadding(dp(14), dp(14), dp(14), dp(14))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { bottomMargin = dp(12) }
    }

    private fun createSectionHeader(text: String): TextView = TextView(this).apply {
        this.text = text
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(palette.accentArgb.toInt())
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setPadding(0, dp(10), 0, dp(6))
    }

    private fun createStatusRow(label: String, pill: TextView): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(4), 0, dp(4))
        addView(TextView(this@MainActivity).apply {
            text = label
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        addView(pill)
    }

    private fun createPill(label: String, color: Int): TextView = TextView(this).apply {
        text = label
        typeface = Typeface.DEFAULT_BOLD
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTextColor(color)
        background = roundedBox(adjustAlpha(color, 0.14f), adjustAlpha(color, 0.35f), 999)
        setPadding(dp(10), dp(4), dp(10), dp(4))
    }

    private fun createActionButton(label: String, primary: Boolean, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(if (primary) Color.WHITE else palette.textPrimaryArgb.toInt())
            background = if (primary) {
                roundedBox(palette.accentArgb.toInt(), 0, 12)
            } else {
                roundedBox(palette.surfaceElevatedArgb.toInt(), palette.borderSubtleArgb.toInt(), 12)
            }
            setOnClickListener { onClick() }
        }

    private fun roundedBox(fillColor: Int, strokeColor: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != 0) setStroke(dp(1), strokeColor)
        }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }
}
