package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.nox.keyboard.data.ClipboardItem
import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette

/**
 * Same-height inline panel container for Ridmik/Gboard tools:
 * - Four-square Menu
 * - Emoji & Kaomoji Picker (categorized)
 * - Clipboard Manager (history, pin, delete, clear)
 * - Text Edit & Cursor Navigation pad (arrows, Select, Copy, Cut, Paste, Select All)
 * - Voice Typing live status panel
 */
class ToolsPanelHost(context: Context) : FrameLayout(context) {

    interface Listener {
        fun onInsertText(text: String)
        fun onSwitchLayout(layout: KeyboardLayoutId)
        fun onSelectPanel(panel: ToolPanelType)
        fun onOpenSettings()
        fun onToggleClipboardPin(id: Long)
        fun onDeleteClipboardItem(id: Long)
        fun onClearClipboard()
        fun onCursorMove(dx: Int, dy: Int, selecting: Boolean)
        fun onEditorCommand(cmd: String) // "select_all", "copy", "cut", "paste", "home", "end"
        fun onVoiceStart()
        fun onVoiceStop()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private var selectedEmojiCategory = 0
    private var selectingMode = false

    private val emojiCategories = listOf(
        "😀" to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉", "😊", "😇",
            "🥰", "😍", "🤩", "😘", "😗", "😚", "😋", "😛", "😜", "🤪", "😝", "🤗",
            "🤭", "🤫", "🤔", "🫡", "🤐", "😐", "😑", "😶", "😏", "😒", "🙄", "😬",
            "😌", "😔", "😪", "😴", "😷", "🤒", "🤕", "🤢", "🤮", "🥵", "🥶", "😵",
            "🤯", "🤠", "🥳", "😎", "🤓", "😕", "😟", "😮", "😲", "😳", "🥺", "😢",
            "😭", "😤", "😠", "😡", "🤬", "😈", "💀", "🤡", "👻", "👽"
        ),
        "👋" to listOf(
            "👋", "🤚", "🖐️", "✋", "👌", "🤌", "🤏", "✌️", "🤞", "🤟", "🤘", "🤙",
            "👈", "👉", "👆", "👇", "☝️", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏",
            "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "💪", "✍️", "💅", "🤳"
        ),
        "❤️" to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔", "❤️‍🔥", "💕",
            "💞", "💓", "💗", "💖", "💘", "💝", "💟", "✨", "⭐", "🌟", "💫", "🔥",
            "💯", "🎉", "🎊", "🎈", "🎁", "🏆", "🥇", "🌹", "🌺", "🌸", "💐", "🌙"
        ),
        "🍔" to listOf(
            "☕", "🍵", "🧋", "🥤", "🍕", "🍔", "🍟", "🌭", "🥪", "🌮", "🌯", "🍜",
            "🍝", "🍛", "🍚", "🍱", "🥟", "🍤", "🍰", "🎂", "🧁", "🍩", "🍪", "🍫",
            "🍎", "🍌", "🍉", "🍇", "🍓", "🥭", "🍍", "🥥"
        ),
        "^_^" to listOf(
            "(^_^)", "(^o^)", "(≧◡≦)", "(ಥ_ಥ)", "¯\\_(ツ)_/¯", "(╯°□°)╯︵ ┻━┻",
            "(づ｡◕‿‿◕｡)づ", "(•_•)", "(¬_¬)", "(♥_♥)", "(T_T)", "(O_O)"
        )
    )

    fun setPanelHeight(heightPx: Int) {
        val lp = layoutParams ?: LayoutParams(LayoutParams.MATCH_PARENT, heightPx)
        lp.height = heightPx
        layoutParams = lp
    }

    fun showMenu(newPalette: NoxThemePalette, activeLayout: KeyboardLayoutId) {
        palette = newPalette
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((10 * density).toInt(), (8 * density).toInt(), (10 * density).toInt(), (8 * density).toInt())
        }

        // Quick Language Switcher row
        val langTitle = TextView(context).apply {
            text = "Active Layout"
            setTextColor(palette.hintText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(4, 0, 4, (6 * density).toInt())
        }
        container.addView(langTitle)

        val langRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        KeyboardLayoutId.entries.forEach { layout ->
            val selected = layout == activeLayout
            val chip = TextView(context).apply {
                text = layout.spaceLabel
                gravity = Gravity.CENTER
                setTextColor(if (selected) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setPadding(0, (8 * density).toInt(), 0, (8 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(if (selected) palette.actionKeyBg else palette.keyBg)
                    cornerRadius = 18f * density
                }
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    listener?.onSwitchLayout(layout)
                    listener?.onSelectPanel(ToolPanelType.NONE)
                }
            }
            langRow.addView(chip)
        }
        container.addView(langRow)

        // 2-column tool pills
        val grid = GridLayout(context).apply {
            columnCount = 2
            useDefaultMargins = true
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = (10 * density).toInt()
            }
        }

        val tools = listOf(
            Triple("😀", "Emoji & Kaomoji") { listener?.onSelectPanel(ToolPanelType.EMOJI) },
            Triple("📋", "Clipboard") { listener?.onSelectPanel(ToolPanelType.CLIPBOARD) },
            Triple("↔", "Text Editing") { listener?.onSelectPanel(ToolPanelType.TEXT_EDIT) },
            Triple("🎤", "Voice Typing") { listener?.onSelectPanel(ToolPanelType.VOICE) },
            Triple("⚙", "Settings & Themes") { listener?.onOpenSettings() },
            Triple("⌨", "Back to Keyboard") { listener?.onSelectPanel(ToolPanelType.NONE) }
        )

        tools.forEach { (icon, title, onClick) ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((12 * density).toInt(), (11 * density).toInt(), (12 * density).toInt(), (11 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(palette.keyBg)
                    cornerRadius = 14f * density
                }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                }
                setOnClickListener { onClick() }
            }
            card.addView(TextView(context).apply {
                text = icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                setPadding(0, 0, (8 * density).toInt(), 0)
            })
            card.addView(TextView(context).apply {
                text = title
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            grid.addView(card)
        }
        container.addView(grid)
        scroll.addView(container)
        addView(scroll)
    }

    fun showEmoji(newPalette: NoxThemePalette) {
        palette = newPalette
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        // Category tabs
        val tabBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (36 * density).toInt())
            setBackgroundColor(palette.topBarBg)
        }
        emojiCategories.forEachIndexed { idx, (tabIcon, _) ->
            val tab = TextView(context).apply {
                text = tabIcon
                gravity = Gravity.CENTER
                setTextColor(if (idx == selectedEmojiCategory) palette.actionKeyBg else palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (tabIcon == "^_^") 13f else 17f)
                typeface = if (idx == selectedEmojiCategory) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener {
                    selectedEmojiCategory = idx
                    showEmoji(palette)
                }
            }
            tabBar.addView(tab)
        }
        root.addView(tabBar)

        // Emoji grid
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val items = emojiCategories[selectedEmojiCategory].second
        val isKaomoji = selectedEmojiCategory == emojiCategories.lastIndex
        val cols = if (isKaomoji) 3 else 8
        val grid = GridLayout(context).apply {
            columnCount = cols
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding((6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt())
        }
        items.forEach { emo ->
            val cell = TextView(context).apply {
                text = emo
                gravity = Gravity.CENTER
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isKaomoji) 13f else 23f)
                setPadding(0, (8 * density).toInt(), 0, (8 * density).toInt())
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                setOnClickListener { listener?.onInsertText(emo) }
            }
            grid.addView(cell)
        }
        scroll.addView(grid)
        root.addView(scroll)
        addView(root)
    }

    fun showClipboard(newPalette: NoxThemePalette, items: List<ClipboardItem>, enabled: Boolean) {
        palette = newPalette
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (34 * density).toInt())
        }
        header.addView(TextView(context).apply {
            text = if (enabled) "Clipboard (${items.size})" else "Clipboard Disabled"
            setTextColor(palette.keyText)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        })
        if (items.isNotEmpty()) {
            header.addView(TextView(context).apply {
                text = "Clear"
                setTextColor(palette.actionKeyBg)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((10 * density).toInt(), 0, (4 * density).toInt(), 0)
                setOnClickListener { listener?.onClearClipboard() }
            })
        }
        root.addView(header)

        if (!enabled || items.isEmpty()) {
            root.addView(TextView(context).apply {
                text = if (!enabled) "Enable Clipboard History in Settings." else "Copy any text to see it here."
                gravity = Gravity.CENTER
                setTextColor(palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            })
        } else {
            val scroll = ScrollView(context).apply {
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            }
            val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            items.forEach { clip ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding((10 * density).toInt(), (8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt())
                    background = GradientDrawable().apply {
                        setColor(palette.keyBg)
                        cornerRadius = 10f * density
                    }
                    layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = (6 * density).toInt()
                    }
                }
                row.addView(TextView(context).apply {
                    text = clip.text
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener { listener?.onInsertText(clip.text) }
                })
                row.addView(TextView(context).apply {
                    text = if (clip.pinned) "📌" else "📍"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
                    setOnClickListener { listener?.onToggleClipboardPin(clip.id) }
                })
                row.addView(TextView(context).apply {
                    text = "🗑"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setPadding((6 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                    setOnClickListener { listener?.onDeleteClipboardItem(clip.id) }
                })
                list.addView(row)
            }
            scroll.addView(list)
            root.addView(scroll)
        }
        addView(root)
    }

    fun showTextEdit(newPalette: NoxThemePalette) {
        palette = newPalette
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val grid = GridLayout(context).apply {
            columnCount = 4
            rowCount = 3
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
        }

        fun makeBtn(label: String, highlighted: Boolean = false, onClick: () -> Unit): View {
            return TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(if (highlighted) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(if (highlighted) palette.actionKeyBg else palette.keyBg)
                    cornerRadius = 10f * density
                }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                }
                setOnClickListener { onClick() }
            }
        }

        grid.addView(makeBtn("Select All") { listener?.onEditorCommand("select_all") })
        grid.addView(makeBtn("▲") { listener?.onCursorMove(0, -1, selectingMode) })
        grid.addView(makeBtn("Copy") { listener?.onEditorCommand("copy") })
        grid.addView(makeBtn("Home") { listener?.onEditorCommand("home") })

        grid.addView(makeBtn("◀") { listener?.onCursorMove(-1, 0, selectingMode) })
        grid.addView(makeBtn(if (selectingMode) "Select: ON" else "Select", highlighted = selectingMode) {
            selectingMode = !selectingMode
            showTextEdit(palette)
        })
        grid.addView(makeBtn("▶") { listener?.onCursorMove(1, 0, selectingMode) })
        grid.addView(makeBtn("Cut") { listener?.onEditorCommand("cut") })

        grid.addView(makeBtn("Paste") { listener?.onEditorCommand("paste") })
        grid.addView(makeBtn("▼") { listener?.onCursorMove(0, 1, selectingMode) })
        grid.addView(makeBtn("End") { listener?.onEditorCommand("end") })
        grid.addView(makeBtn("⌨ Done", highlighted = true) { listener?.onSelectPanel(ToolPanelType.NONE) })

        addView(grid)
    }

    fun showVoice(newPalette: NoxThemePalette, statusText: String, listening: Boolean) {
        palette = newPalette
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setPadding((16 * density).toInt(), (12 * density).toInt(), (16 * density).toInt(), (12 * density).toInt())
        }

        box.addView(TextView(context).apply {
            text = statusText
            gravity = Gravity.CENTER
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, (14 * density).toInt())
        })

        box.addView(TextView(context).apply {
            text = if (listening) "⏹ Stop Listening" else "🎤 Tap to Speak"
            gravity = Gravity.CENTER
            setTextColor(palette.actionKeyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((24 * density).toInt(), (12 * density).toInt(), (24 * density).toInt(), (12 * density).toInt())
            background = GradientDrawable().apply {
                setColor(palette.actionKeyBg)
                cornerRadius = 24f * density
            }
            setOnClickListener {
                if (listening) listener?.onVoiceStop() else listener?.onVoiceStart()
            }
        })

        addView(box)
    }
}
