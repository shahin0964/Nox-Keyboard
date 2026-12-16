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
 * Clean 44dp top toolbar matching the 5-icon layout:
 * - Left: Four-square menu (⊞) -> turns into tinted circular ✕ when a panel is open
 * - Center-left: Settings (⚙)
 * - Center: Language / Translate switch (文A)
 * - Center-right: Clipboard (📋)
 * - Right: Circular Microphone (🎤)
 * Switches automatically to ranked Bengali/English suggestions while typing.
 */
class TopStripView(context: Context) : FrameLayout(context) {

    interface Listener {
        fun onSuggestionClicked(word: String)
        fun onTogglePanel(panel: ToolPanelType)
        fun onOpenSettings()
        fun onQuickLanguageSwitch()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private var activePanel: ToolPanelType = ToolPanelType.NONE

    private val toolbarRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding((10 * density).toInt(), 0, (10 * density).toInt(), 0)
    }

    private val suggestionsRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding((6 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
        visibility = GONE
    }

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (46 * density).toInt())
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

        suggestionsRow.addView(makeCircularButton("⊞", highlighted = false, onClick = {
            listener?.onTogglePanel(ToolPanelType.MENU)
        }))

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
                    marginStart = (4 * density).toInt()
                    marginEnd = (4 * density).toInt()
                }
                if (idx == 0) {
                    background = GradientDrawable().apply {
                        setColor(palette.suggestionPrimaryBg)
                        cornerRadius = 18f * density
                    }
                }
                setOnClickListener { listener?.onSuggestionClicked(word) }
            }
            suggestionsRow.addView(chip)
        }

        suggestionsRow.addView(makeCircularButton("🎤", highlighted = false, filled = true, onClick = {
            listener?.onTogglePanel(ToolPanelType.VOICE)
        }))
    }

    private fun rebuildToolbar() {
        toolbarRow.removeAllViews()

        val panelOpen = activePanel != ToolPanelType.NONE

        // 1. Left: Four-square menu (⊞) or tinted circular ✕ close button
        toolbarRow.addView(
            makeCircularButton(
                label = if (panelOpen) "✕" else "⊞",
                highlighted = panelOpen,
                filled = panelOpen,
                onClick = {
                    if (panelOpen) listener?.onTogglePanel(ToolPanelType.NONE)
                    else listener?.onTogglePanel(ToolPanelType.MENU)
                }
            )
        )

        // 2. Settings (⚙)
        toolbarRow.addView(makeSpacerIcon("⚙", active = false) { listener?.onOpenSettings() })

        // 3. Language / Translate (文A)
        toolbarRow.addView(makeSpacerIcon("文A", active = false, textSp = 15f) { listener?.onQuickLanguageSwitch() })

        // 4. Clipboard (📋)
        toolbarRow.addView(makeSpacerIcon("📋", active = activePanel == ToolPanelType.CLIPBOARD) {
            listener?.onTogglePanel(ToolPanelType.CLIPBOARD)
        })

        // 5. Right: Circular Microphone (🎤)
        toolbarRow.addView(
            makeCircularButton(
                label = "🎤",
                highlighted = activePanel == ToolPanelType.VOICE,
                filled = true,
                onClick = { listener?.onTogglePanel(ToolPanelType.VOICE) }
            )
        )
    }

    private fun makeSpacerIcon(
        label: String,
        active: Boolean,
        textSp: Float = 18f,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(if (active) palette.actionKeyBg else palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)
            typeface = if (label == "文A") Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            layoutParams = LinearLayout.LayoutParams(0, (36 * density).toInt(), 1f)
            setOnClickListener { onClick() }
        }
    }

    private fun makeCircularButton(
        label: String,
        highlighted: Boolean,
        filled: Boolean = false,
        onClick: () -> Unit
    ): TextView {
        val sizePx = (36 * density).toInt()
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(if (highlighted) palette.actionKeyText else palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
            if (highlighted || filled) {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (highlighted) palette.actionKeyBg else palette.functionalKeyBg)
                }
            }
            setOnClickListener { onClick() }
        }
    }
}
