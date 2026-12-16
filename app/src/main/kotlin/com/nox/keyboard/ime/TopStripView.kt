package com.nox.keyboard.ime

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.nox.keyboard.R
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette

enum class ToolPanelType {
    NONE,
    MENU,
    EMOJI,
    CLIPBOARD,
    TRANSLATE,
    TEXT_EDIT,
    VOICE
}

/**
 * Clean 46dp top toolbar using crisp Material Rounded vector icons:
 * - Left: Four-square menu (ic_tb_menu) -> turns into tinted circular ✕ (ic_tb_close) when open
 * - Settings, Language/Translate, Clipboard — each in its own pill touch target
 * - Right: Circular Microphone (ic_tb_mic)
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
    private val mainHandler = Handler(Looper.getMainLooper())
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private var activePanel: ToolPanelType = ToolPanelType.NONE

    private val toolbarRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
    }

    private val suggestionsRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
        visibility = GONE
    }

    private val statusPill = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        typeface = Typeface.DEFAULT_BOLD
        setPadding((16 * density).toInt(), (4 * density).toInt(), (16 * density).toInt(), (4 * density).toInt())
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, (30 * density).toInt(), Gravity.CENTER)
        visibility = GONE
    }

    private val hideStatusRunnable = Runnable {
        statusPill.visibility = GONE
    }

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (46 * density).toInt())
        addView(toolbarRow)
        addView(suggestionsRow)
        addView(statusPill)
        rebuildToolbar()
    }

    fun applyTheme(newPalette: NoxThemePalette, currentPanel: ToolPanelType) {
        palette = newPalette
        activePanel = currentPanel
        val r = 22f * density
        background = GradientDrawable().apply {
            setColor(palette.topBarBg)
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
        statusPill.setTextColor(palette.actionKeyText)
        statusPill.background = GradientDrawable().apply {
            setColor(palette.actionKeyBg)
            cornerRadius = 15f * density
        }
        rebuildToolbar()
    }

    fun showStatusPill(message: String) {
        mainHandler.removeCallbacks(hideStatusRunnable)
        statusPill.text = message
        statusPill.visibility = VISIBLE
        mainHandler.postDelayed(hideStatusRunnable, 1200L)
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

        suggestionsRow.addView(makeCircularIconButton(R.drawable.ic_tb_menu, highlighted = false, filled = true) {
            listener?.onTogglePanel(ToolPanelType.MENU)
        })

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
                background = makePillStateBg(
                    normal = if (idx == 0) palette.suggestionPrimaryBg else 0x00000000,
                    pressed = palette.keyPressedBg,
                    radiusDp = 18f
                )
                setOnClickListener { listener?.onSuggestionClicked(word) }
            }
            suggestionsRow.addView(chip)
        }

        suggestionsRow.addView(makeCircularIconButton(R.drawable.ic_tb_mic, highlighted = false, filled = true) {
            listener?.onTogglePanel(ToolPanelType.VOICE)
        })
    }

    private fun rebuildToolbar() {
        toolbarRow.removeAllViews()

        val panelOpen = activePanel != ToolPanelType.NONE

        // 1. Left: Four-square menu or tinted circular close button
        toolbarRow.addView(
            makeCircularIconButton(
                iconRes = if (panelOpen) R.drawable.ic_tb_close else R.drawable.ic_tb_menu,
                highlighted = panelOpen,
                filled = true
            ) {
                if (panelOpen) listener?.onTogglePanel(ToolPanelType.NONE)
                else listener?.onTogglePanel(ToolPanelType.MENU)
            }
        )

        // 2. Settings
        toolbarRow.addView(makePillIconAction(R.drawable.ic_tb_settings, active = false) {
            listener?.onOpenSettings()
        })

        // 3. Language / Translate panel
        toolbarRow.addView(makePillIconAction(R.drawable.ic_tb_translate, active = activePanel == ToolPanelType.TRANSLATE) {
            listener?.onTogglePanel(ToolPanelType.TRANSLATE)
        })

        // 4. Clipboard
        toolbarRow.addView(makePillIconAction(R.drawable.ic_tb_clipboard, active = activePanel == ToolPanelType.CLIPBOARD) {
            listener?.onTogglePanel(ToolPanelType.CLIPBOARD)
        })

        // 5. Right: Circular Microphone
        toolbarRow.addView(
            makeCircularIconButton(
                iconRes = R.drawable.ic_tb_mic,
                highlighted = activePanel == ToolPanelType.VOICE,
                filled = true
            ) {
                listener?.onTogglePanel(ToolPanelType.VOICE)
            }
        )
    }

    private fun makePillIconAction(
        @DrawableRes iconRes: Int,
        active: Boolean,
        onClick: () -> Unit
    ): FrameLayout {
        val tint = if (active) palette.actionKeyText else palette.keyText
        val iconPx = (21 * density).toInt()
        return FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, (36 * density).toInt(), 1f).apply {
                marginStart = (5 * density).toInt()
                marginEnd = (5 * density).toInt()
            }
            background = makePillStateBg(
                normal = if (active) palette.actionKeyBg else palette.functionalKeyBg,
                pressed = palette.keyPressedBg,
                radiusDp = 18f
            )
            addView(ImageView(context).apply {
                setImageResource(iconRes)
                setColorFilter(tint, PorterDuff.Mode.SRC_IN)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LayoutParams(iconPx, iconPx, Gravity.CENTER)
            })
            setOnClickListener { onClick() }
        }
    }

    private fun makeCircularIconButton(
        @DrawableRes iconRes: Int,
        highlighted: Boolean,
        filled: Boolean = false,
        onClick: () -> Unit
    ): FrameLayout {
        val sizePx = (36 * density).toInt()
        val iconPx = (20 * density).toInt()
        val tint = if (highlighted) palette.actionKeyText else palette.keyText
        return FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
            background = makePillStateBg(
                normal = when {
                    highlighted -> palette.actionKeyBg
                    filled -> palette.functionalKeyBg
                    else -> 0x00000000
                },
                pressed = palette.keyPressedBg,
                radiusDp = 18f
            )
            addView(ImageView(context).apply {
                setImageResource(iconRes)
                setColorFilter(tint, PorterDuff.Mode.SRC_IN)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LayoutParams(iconPx, iconPx, Gravity.CENTER)
            })
            setOnClickListener { onClick() }
        }
    }

    private fun makePillStateBg(normal: Int, pressed: Int, radiusDp: Float): StateListDrawable {
        val r = radiusDp * density
        val normalDrawable = GradientDrawable().apply {
            setColor(normal)
            cornerRadius = r
        }
        val pressedDrawable = GradientDrawable().apply {
            setColor(pressed)
            cornerRadius = r
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressedDrawable)
            addState(intArrayOf(), normalDrawable)
        }
    }
}
