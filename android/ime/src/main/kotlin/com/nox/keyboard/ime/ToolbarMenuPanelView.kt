package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.nox.keyboard.themes.NoxThemePalette

enum class ToolbarMenuTool(val icon: String, val label: String) {
    EMOJI("😀", "Emoji"),
    GIF("GIF", "GIF"),
    STICKERS("✦", "Stickers"),
    CLIPBOARD("📋", "Clipboard"),
    TRANSLATE("文A", "Translate"),
    AI_ASSISTANT("✨", "AI Writing Assistant"),
    VOICE_TYPING("🎤", "Voice Typing"),
    TEXT_TOOLS("↔", "Text Tools"),
    DICTIONARY("📖", "Dictionary"),
    SETTINGS("⚙", "Keyboard Settings"),
}

/**
 * Gboard-inspired Four-Square tools menu panel (Patch 17).
 * Uses clean 2-column rounded pill cards with icons, labels, and smooth scrolling,
 * anchored strictly inside the bottom IME container without shifting the keyboard.
 */
class ToolbarMenuPanelView(
    context: Context,
    private val callbacks: PanelCallbacks,
) : LinearLayout(context) {

    interface PanelCallbacks {
        fun onSelectMenuTool(tool: ToolbarMenuTool)
        fun onCloseMenu()
    }

    init {
        orientation = VERTICAL
    }

    fun render(
        isSensitiveField: Boolean,
        palette: NoxThemePalette,
    ) {
        removeAllViews()
        setBackgroundColor(palette.backgroundArgb.toInt())
        setPadding(dp(12), dp(8), dp(12), dp(12))

        // Top bar matching Gboard's circular close button + quick header
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(40)).apply {
                bottomMargin = dp(8)
            }
        }

        val closeBtn = TextView(context).apply {
            text = "✕"
            contentDescription = "Close tools menu"
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.surfaceElevatedArgb.toInt())
            }
            layoutParams = LayoutParams(dp(34), dp(34))
            setOnClickListener { callbacks.onCloseMenu() }
        }

        val title = TextView(context).apply {
            text = "Nox Tools"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(12), 0, 0, 0)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        header.addView(closeBtn)
        header.addView(title)
        addView(header)

        val availableTools = ToolbarMenuTool.entries.filter { tool ->
            if (!isSensitiveField) {
                true
            } else {
                tool != ToolbarMenuTool.AI_ASSISTANT &&
                    tool != ToolbarMenuTool.TRANSLATE &&
                    tool != ToolbarMenuTool.VOICE_TYPING
            }
        }

        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(220))
        }
        val grid = LinearLayout(context).apply { orientation = VERTICAL }

        // 2-column Gboard-inspired pill cards
        availableTools.chunked(2).forEach { rowTools ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }

            rowTools.forEach { tool ->
                val pillCard = LinearLayout(context).apply {
                    orientation = HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    contentDescription = tool.label
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(24).toFloat()
                        setColor(palette.surfaceElevatedArgb.toInt())
                    }
                    setPadding(dp(14), dp(10), dp(12), dp(10))
                    layoutParams = LayoutParams(0, dp(48), 1f).apply {
                        setMargins(dp(4), 0, dp(4), 0)
                    }
                    setOnClickListener { callbacks.onSelectMenuTool(tool) }
                }

                val iconView = TextView(context).apply {
                    text = tool.icon
                    gravity = Gravity.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(palette.accentArgb.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (tool.icon.length > 2) 11f else 16f)
                    layoutParams = LayoutParams(dp(26), LayoutParams.WRAP_CONTENT)
                }

                val labelView = TextView(context).apply {
                    text = tool.label
                    maxLines = 1
                    setTextColor(palette.textPrimaryArgb.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    setPadding(dp(8), 0, dp(4), 0)
                    layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                }

                val chevron = TextView(context).apply {
                    text = "›"
                    setTextColor(palette.textSecondaryArgb.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                }

                pillCard.addView(iconView)
                pillCard.addView(labelView)
                pillCard.addView(chevron)
                row.addView(pillCard)
            }

            if (rowTools.size == 1) {
                row.addView(
                    LinearLayout(context).apply {
                        layoutParams = LayoutParams(0, dp(48), 1f).apply {
                            setMargins(dp(4), 0, dp(4), 0)
                        }
                    },
                )
            }

            grid.addView(row)
        }

        scroll.addView(grid)
        addView(scroll)
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }
}
