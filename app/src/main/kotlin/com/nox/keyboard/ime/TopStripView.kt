package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette

enum class ToolPanelType {
    NONE,
    MENU,
    EMOJI,
    CLIPBOARD,
    TEXT_EDIT,
    VOICE
}

/**
 * Compact 40dp top strip above NoxCanvasKeyboardView.
 * - While typing: displays ranked Bengali/English suggestions (primary highlighted).
 * - While idle: displays clean ⊞ menu, quick Emoji, Clipboard, Text Edit, Settings, and Voice Mic.
 */
class TopStripView(context: Context) : FrameLayout(context) {

    interface Listener {
        fun onSuggestionClicked(word: String)
        fun onTogglePanel(panel: ToolPanelType)
        fun onOpenSettings()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private var activePanel: ToolPanelType = ToolPanelType.NONE

    private val toolbarRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding((6 * density).toInt(), 0, (6 * density).toInt(), 0)
    }

    private val suggestionsRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding((4 * density).toInt(), (3 * density).toInt(), (4 * density).toInt(), (3 * density).toInt())
        visibility = GONE
    }

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (40 * density).toInt())
        addView(toolbarRow)
        addView(suggestionsRow)
        rebuildToolbar()
    }

    fun applyTheme(newPalette: NoxThemePalette, currentPanel: ToolPanelType) {
        palette = newPalette
        activePanel = currentPanel
        setBackgroundColor(palette.topBarBg)
        rebuildToolbar()
    }

    fun showSuggestions(words: List<String>) {
        if (words.isEmpty() || activePanel != ToolPanelType.NONE) {
            suggestionsRow.visibility = GONE
            toolbarRow.visibility = VISIBLE
            return
        }
        toolbarRow.visibility = GONE
        suggestionsRow.visibility = VISIBLE
        suggestionsRow.removeAllViews()

        // Small back-to-tools button on the left
        suggestionsRow.addView(makeIconButton("⊞", ToolPanelType.MENU, weight = 0f, widthDp = 36))

        words.take(4).forEachIndexed { idx, word ->
            val chip = TextView(context).apply {
                text = word
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = if (idx == 0) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = (3 * density).toInt()
                    marginEnd = (3 * density).toInt()
                }
                if (idx == 0) {
                    background = GradientDrawable().apply {
                        setColor(palette.suggestionPrimaryBg)
                        cornerRadius = 16f * density
                    }
                }
                setOnClickListener { listener?.onSuggestionClicked(word) }
            }
            suggestionsRow.addView(chip)
        }
    }

    private fun rebuildToolbar() {
        toolbarRow.removeAllViews()
        toolbarRow.addView(makeIconButton(if (activePanel == ToolPanelType.NONE) "⊞" else "✕", ToolPanelType.MENU))
        toolbarRow.addView(makeIconButton("😀", ToolPanelType.EMOJI))
        toolbarRow.addView(makeIconButton("📋", ToolPanelType.CLIPBOARD))
        toolbarRow.addView(makeIconButton("↔", ToolPanelType.TEXT_EDIT))
        toolbarRow.addView(makeSettingsButton())
        toolbarRow.addView(makeIconButton("🎤", ToolPanelType.VOICE))
    }

    private fun makeIconButton(
        icon: String,
        panel: ToolPanelType,
        weight: Float = 1f,
        widthDp: Int = 0
    ): TextView {
        val isActive = activePanel == panel && panel != ToolPanelType.NONE
        return TextView(context).apply {
            text = icon
            gravity = Gravity.CENTER
            setTextColor(if (isActive) palette.actionKeyText else palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            layoutParams = if (weight > 0f) {
                LinearLayout.LayoutParams(0, (32 * density).toInt(), weight).apply {
                    marginStart = (2 * density).toInt()
                    marginEnd = (2 * density).toInt()
                }
            } else {
                LinearLayout.LayoutParams((widthDp * density).toInt(), (32 * density).toInt())
            }
            if (isActive) {
                background = GradientDrawable().apply {
                    setColor(palette.actionKeyBg)
                    cornerRadius = 16f * density
                }
            }
            setOnClickListener {
                if (panel == ToolPanelType.MENU && activePanel != ToolPanelType.NONE) {
                    listener?.onTogglePanel(ToolPanelType.NONE)
                } else {
                    listener?.onTogglePanel(panel)
                }
            }
        }
    }

    private fun makeSettingsButton(): TextView {
        return TextView(context).apply {
            text = "⚙"
            gravity = Gravity.CENTER
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            layoutParams = LinearLayout.LayoutParams(0, (32 * density).toInt(), 1f)
            setOnClickListener { listener?.onOpenSettings() }
        }
    }
}
