package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.nox.keyboard.clipboard.ClipboardCategory
import com.nox.keyboard.clipboard.ClipboardItem
import com.nox.keyboard.themes.NoxThemePalette

/**
 * Pure native Android View panel for Clipboard Manager and Text Tools (Patch 08).
 *
 * Includes explicit opt-in history toggle, category filtering, select/copy/cut/paste/cursor
 * controls, quick paste, pin/unpin, individual delete, and clear unpinned history.
 */
class ClipboardPanelView(
    context: Context,
    private val callbacks: PanelCallbacks,
) : LinearLayout(context) {

    interface PanelCallbacks {
        fun onClipboardToggleHistory()
        fun onClipboardSelectCategory(category: ClipboardCategory)
        fun onClipboardQuickPaste(item: ClipboardItem)
        fun onClipboardTogglePin(item: ClipboardItem)
        fun onClipboardDelete(item: ClipboardItem)
        fun onClipboardClearHistory()
        fun onTextToolSelectAll()
        fun onTextToolCopy()
        fun onTextToolCut()
        fun onTextToolPaste()
        fun onTextToolCursorMove(delta: Int)
        fun onClipboardClose()
    }

    init {
        orientation = VERTICAL
    }

    fun render(
        items: List<ClipboardItem>,
        historyEnabled: Boolean,
        activeCategory: ClipboardCategory,
        palette: NoxThemePalette,
    ) {
        removeAllViews()
        setBackgroundColor(palette.backgroundArgb.toInt())
        setPadding(dp(10), dp(8), dp(10), dp(10))

        // Header: Title, Opt-in History toggle, Clear, Close
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val title = TextView(context).apply {
            text = "Clipboard"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val toggleBtn = buildActionChip(
            label = if (historyEnabled) "History: ON" else "History: OFF",
            accent = historyEnabled,
            palette = palette,
        ) { callbacks.onClipboardToggleHistory() }

        val clearBtn = buildActionChip("Clear", false, palette) {
            callbacks.onClipboardClearHistory()
        }

        val closeBtn = buildActionChip("⌨", false, palette) {
            callbacks.onClipboardClose()
        }

        header.addView(title)
        header.addView(toggleBtn)
        header.addView(clearBtn)
        header.addView(closeBtn)
        addView(header)

        // Text editing & cursor tools row
        val toolsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
        }
        toolsRow.addView(buildToolButton("◀", palette) { callbacks.onTextToolCursorMove(-1) })
        toolsRow.addView(buildToolButton("▶", palette) { callbacks.onTextToolCursorMove(1) })
        toolsRow.addView(buildToolButton("All", palette) { callbacks.onTextToolSelectAll() })
        toolsRow.addView(buildToolButton("Copy", palette) { callbacks.onTextToolCopy() })
        toolsRow.addView(buildToolButton("Cut", palette) { callbacks.onTextToolCut() })
        toolsRow.addView(buildToolButton("Paste", palette) { callbacks.onTextToolPaste() })
        addView(toolsRow)

        // Category tabs
        val catRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
                bottomMargin = dp(6)
            }
        }
        listOf(
            ClipboardCategory.ALL to "All",
            ClipboardCategory.PINNED to "Pinned",
            ClipboardCategory.LINKS to "Links",
            ClipboardCategory.EMAILS to "Emails",
            ClipboardCategory.SNIPPETS to "Snippets",
        ).forEach { (cat, label) ->
            catRow.addView(
                buildToolButton(
                    label = label,
                    palette = palette,
                    highlighted = activeCategory == cat,
                ) { callbacks.onClipboardSelectCategory(cat) },
            )
        }
        addView(catRow)

        // Scrollable clipboard items list
        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(156))
        }
        val listContainer = LinearLayout(context).apply {
            orientation = VERTICAL
        }

        if (items.isEmpty()) {
            val emptyMsg = TextView(context).apply {
                text = if (historyEnabled) {
                    "No clipboard entries in this category."
                } else {
                    "Clipboard history is OFF for privacy. Tap 'History: ON' to enable local storage."
                }
                setTextColor(palette.textSecondaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(24), dp(12), dp(24))
            }
            listContainer.addView(emptyMsg)
        } else {
            items.forEach { item ->
                listContainer.addView(buildEntryRow(item, palette))
            }
        }

        scroll.addView(listContainer)
        addView(scroll)
    }

    private fun buildEntryRow(item: ClipboardItem, palette: NoxThemePalette): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(palette.surfaceArgb.toInt())
                setStroke(dp(1), palette.borderSubtleArgb.toInt())
            }
            setPadding(dp(10), dp(8), dp(6), dp(8))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
        }

        val textView = TextView(context).apply {
            text = if (!item.title.isNullOrBlank()) "${item.title}: ${item.text}" else item.text
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { callbacks.onClipboardQuickPaste(item) }
        }

        val pinBtn = TextView(context).apply {
            text = if (item.isPinned) "★" else "☆"
            contentDescription = if (item.isPinned) "Unpin entry" else "Pin entry"
            setTextColor(if (item.isPinned) palette.accentArgb.toInt() else palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setOnClickListener { callbacks.onClipboardTogglePin(item) }
        }

        val deleteBtn = TextView(context).apply {
            text = "✕"
            contentDescription = "Delete entry"
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setOnClickListener { callbacks.onClipboardDelete(item) }
        }

        row.addView(textView)
        row.addView(pinBtn)
        row.addView(deleteBtn)
        return row
    }

    private fun buildActionChip(
        label: String,
        accent: Boolean,
        palette: NoxThemePalette,
        onClick: () -> Unit,
    ): TextView {
        return TextView(context).apply {
            text = label
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(if (accent) Color.WHITE else palette.textPrimaryArgb.toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(if (accent) palette.accentArgb.toInt() else palette.keySecondaryArgb.toInt())
            }
            setPadding(dp(8), dp(5), dp(8), dp(5))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                leftMargin = dp(4)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun buildToolButton(
        label: String,
        palette: NoxThemePalette,
        highlighted: Boolean = false,
        onClick: () -> Unit,
    ): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(if (highlighted) palette.accentArgb.toInt() else palette.textPrimaryArgb.toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(palette.keySecondaryArgb.toInt())
            }
            setPadding(dp(4), dp(6), dp(4), dp(6))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }
}
