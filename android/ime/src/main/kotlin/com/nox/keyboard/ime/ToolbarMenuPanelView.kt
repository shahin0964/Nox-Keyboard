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
    AI_ASSISTANT("✨", "AI Assist"),
    VOICE_TYPING("🎤", "Voice"),
    TEXT_TOOLS("↔", "Text Tools"),
    DICTIONARY("📖", "Dictionary"),
    SETTINGS("⚙", "Settings"),
}

/**
 * Dedicated Four-Square toolbar menu panel (Patch 17).
 * Opens cleanly in-place inside the bottom-anchored IME container without shifting
 * the keyboard to the top of the screen.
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
        setPadding(dp(10), dp(8), dp(10), dp(10))

        // Compact header with title + close button
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(36)).apply {
                bottomMargin = dp(8)
            }
        }

        val title = TextView(context).apply {
            text = "Keyboard Tools"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val closeBtn = TextView(context).apply {
            text = "✕"
            contentDescription = "Close tools menu"
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(dp(12), dp(6), dp(8), dp(6))
            setOnClickListener { callbacks.onCloseMenu() }
        }

        header.addView(title)
        header.addView(closeBtn)
        addView(header)

        // Filter out tools unavailable in sensitive (password/PIN) fields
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
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        val grid = LinearLayout(context).apply { orientation = VERTICAL }

        availableTools.chunked(5).forEach { rowTools ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }

            rowTools.forEach { tool ->
                val tile = LinearLayout(context).apply {
                    orientation = VERTICAL
                    gravity = Gravity.CENTER
                    contentDescription = tool.label
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(12).toFloat()
                        setColor(palette.surfaceArgb.toInt())
                        setStroke(dp(1), palette.borderSubtleArgb.toInt())
                    }
                    setPadding(dp(4), dp(10), dp(4), dp(10))
                    layoutParams = LayoutParams(0, dp(64), 1f).apply {
                        setMargins(dp(3), 0, dp(3), 0)
                    }
                    setOnClickListener { callbacks.onSelectMenuTool(tool) }
                }

                val iconView = TextView(context).apply {
                    text = tool.icon
                    gravity = Gravity.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(palette.accentArgb.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (tool.icon.length > 2) 12f else 17f)
                }

                val labelView = TextView(context).apply {
                    text = tool.label
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setTextColor(palette.textPrimaryArgb.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    setPadding(0, dp(4), 0, 0)
                }

                tile.addView(iconView)
                tile.addView(labelView)
                row.addView(tile)
            }

            // Fill trailing cells in partial rows to keep grid alignment crisp
            repeat(5 - rowTools.size) {
                row.addView(
                    LinearLayout(context).apply {
                        layoutParams = LayoutParams(0, dp(64), 1f).apply {
                            setMargins(dp(3), 0, dp(3), 0)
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
