package com.nox.keyboard.ime

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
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
    GIF,
    STICKER,
    KAOMOJI,
    FONTS,
    CLIPBOARD,
    TRANSLATE,
    TEXT_EDIT,
    VOICE,
    PHRASES,
    CALCULATOR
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
        fun onPanelBackOrClose()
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

    private val clipboardRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
        visibility = GONE
    }

    private var pendingClipIcon: String? = null
    private var pendingClipLabel: String? = null
    private var pendingClipOnPaste: (() -> Unit)? = null
    private var pendingClipOnDismiss: (() -> Unit)? = null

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
        addView(clipboardRow)
        addView(statusPill)
        rebuildToolbar()
    }

    fun applyTheme(newPalette: NoxThemePalette, currentPanel: ToolPanelType) {
        palette = newPalette
        activePanel = currentPanel
        setBackgroundColor(palette.topBarBg)
        statusPill.setTextColor(palette.actionKeyText)
        statusPill.background = make3dPillDrawable(palette.actionKeyBg, 15f)
        rebuildToolbar()
        if (pendingClipLabel != null && activePanel == ToolPanelType.NONE && suggestionsRow.visibility != VISIBLE) {
            renderClipboardSuggestionRow()
        } else if (activePanel != ToolPanelType.NONE) {
            clipboardRow.visibility = GONE
        }
    }

    fun hasPendingClipboardPill(): Boolean = pendingClipLabel != null

    fun showClipboardSuggestion(
        icon: String,
        label: String,
        forceShow: Boolean = true,
        onPaste: () -> Unit,
        onDismiss: () -> Unit
    ) {
        pendingClipIcon = icon
        pendingClipLabel = label
        pendingClipOnPaste = onPaste
        pendingClipOnDismiss = onDismiss
        if (activePanel == ToolPanelType.NONE && (forceShow || suggestionsRow.visibility != VISIBLE)) {
            renderClipboardSuggestionRow()
        }
    }

    fun clearClipboardSuggestion() {
        pendingClipIcon = null
        pendingClipLabel = null
        pendingClipOnPaste = null
        pendingClipOnDismiss = null
        clipboardRow.visibility = GONE
        if (suggestionsRow.visibility != VISIBLE) {
            toolbarRow.visibility = VISIBLE
        }
    }

    private fun renderClipboardSuggestionRow() {
        val label = pendingClipLabel ?: return
        val icon = pendingClipIcon ?: "📋"
        toolbarRow.visibility = GONE
        suggestionsRow.visibility = GONE
        clipboardRow.visibility = VISIBLE
        clipboardRow.removeAllViews()

        clipboardRow.addView(makeCircularIconButton(R.drawable.ic_tb_menu, highlighted = false, filled = true) {
            listener?.onTogglePanel(ToolPanelType.MENU)
        })

        // Centered Gboard-style 1-tap Clipboard Pill (Screenshot / URL / Code / Text)
        val centerWrap = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                marginStart = (8 * density).toInt()
                marginEnd = (8 * density).toInt()
            }
        }

        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * density).toInt(), 0, (6 * density).toInt(), 0)
            background = makePillStateBg(
                normal = palette.functionalKeyBg,
                pressed = palette.keyPressedBg,
                radiusDp = 18f
            )
            layoutParams = FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                (36 * density).toInt(),
                Gravity.CENTER
            )
            setOnClickListener {
                val pasteAction = pendingClipOnPaste
                clearClipboardSuggestion()
                pasteAction?.invoke()
            }
        }

        pill.addView(TextView(context).apply {
            text = icon
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, 0, (6 * density).toInt(), 0)
        })

        pill.addView(TextView(context).apply {
            text = label
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = (180 * density).toInt()
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
        })

        pill.addView(TextView(context).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(palette.hintText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding((10 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
            setOnClickListener {
                val dismissAction = pendingClipOnDismiss
                clearClipboardSuggestion()
                dismissAction?.invoke()
            }
        })

        centerWrap.addView(pill)
        clipboardRow.addView(centerWrap)

        clipboardRow.addView(makeCircularIconButton(R.drawable.ic_tb_mic, highlighted = false, filled = true) {
            listener?.onTogglePanel(ToolPanelType.VOICE)
        })
    }

    fun showStatusPill(message: String) {
        mainHandler.removeCallbacks(hideStatusRunnable)
        statusPill.text = message
        statusPill.visibility = VISIBLE
        mainHandler.postDelayed(hideStatusRunnable, 1200L)
    }

    fun showSuggestions(words: List<String>, isActivelyComposing: Boolean = false) {
        // When user isn't typing a word, keep showing any active un-dismissed Gboard-style Clipboard pill!
        if (activePanel == ToolPanelType.NONE && !isActivelyComposing && pendingClipLabel != null && words.isEmpty()) {
            suggestionsRow.visibility = GONE
            renderClipboardSuggestionRow()
            return
        }
        if (words.isEmpty() || activePanel != ToolPanelType.NONE) {
            suggestionsRow.visibility = GONE
            if (activePanel == ToolPanelType.NONE && pendingClipLabel != null) {
                renderClipboardSuggestionRow()
            } else {
                clipboardRow.visibility = GONE
                toolbarRow.visibility = VISIBLE
            }
            return
        }
        toolbarRow.visibility = GONE
        clipboardRow.visibility = GONE
        suggestionsRow.visibility = VISIBLE
        suggestionsRow.removeAllViews()

        suggestionsRow.addView(makeCircularIconButton(R.drawable.ic_tb_menu, highlighted = false, filled = true) {
            listener?.onTogglePanel(ToolPanelType.MENU)
        })

        // Compact centered container so a single unknown word (like "ait") NEVER stretches full width!
        val chipsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                marginStart = (6 * density).toInt()
                marginEnd = (6 * density).toInt()
            }
        }

        words.take(4).forEachIndexed { idx, word ->
            val chip = TextView(context).apply {
                text = word
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                minWidth = (56 * density).toInt()
                maxWidth = (128 * density).toInt()
                setPadding((14 * density).toInt(), 0, (14 * density).toInt(), 0)
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                typeface = if (idx == 0) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                layoutParams = LinearLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT,
                    (34 * density).toInt()
                ).apply {
                    marginStart = (4 * density).toInt()
                    marginEnd = (4 * density).toInt()
                }
                background = makePillStateBg(
                    normal = if (idx == 0) palette.suggestionPrimaryBg else 0x00000000,
                    pressed = palette.keyPressedBg,
                    radiusDp = 17f
                )
                setOnClickListener { listener?.onSuggestionClicked(word) }
            }
            chipsContainer.addView(chip)
        }
        suggestionsRow.addView(chipsContainer)

        suggestionsRow.addView(makeCircularIconButton(R.drawable.ic_tb_mic, highlighted = false, filled = true) {
            listener?.onTogglePanel(ToolPanelType.VOICE)
        })
    }

    private fun rebuildToolbar() {
        toolbarRow.removeAllViews()

        val panelOpen = activePanel != ToolPanelType.NONE

        // 1. Left: Four-square menu or tinted circular back/close button
        toolbarRow.addView(
            makeCircularIconButton(
                iconRes = if (panelOpen) R.drawable.ic_tb_close else R.drawable.ic_tb_menu,
                highlighted = panelOpen,
                filled = true
            ) {
                if (panelOpen) listener?.onPanelBackOrClose()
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

    private fun make3dPillDrawable(color: Int, radiusDp: Float): LayerDrawable {
        val r = radiusDp * density
        val depthPx = (2.2f * density).toInt()
        val shadow = GradientDrawable().apply {
            setColor(if (color == 0) 0x00000000 else if (palette.isDark) 0x66000000 else 0x26000000)
            cornerRadius = r
        }
        val face = GradientDrawable().apply {
            setColor(color)
            cornerRadius = r
            if (color != 0) {
                setStroke((0.8f * density).toInt().coerceAtLeast(1), if (palette.isDark) 0x28FFFFFF else 0x44FFFFFF)
            }
        }
        return LayerDrawable(arrayOf(shadow, face)).apply {
            setLayerInset(0, 0, depthPx, 0, 0)
            setLayerInset(1, 0, 0, 0, depthPx)
        }
    }

    private fun makePillStateBg(normal: Int, pressed: Int, radiusDp: Float): StateListDrawable {
        val r = radiusDp * density
        val normalDrawable = make3dPillDrawable(normal, radiusDp)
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
