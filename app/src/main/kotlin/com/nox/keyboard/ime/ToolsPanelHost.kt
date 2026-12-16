package com.nox.keyboard.ime

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.nox.keyboard.R
import com.nox.keyboard.data.ClipboardItem
import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette
import kotlin.math.abs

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
        fun onOpenThemes()
        fun onOpenCustomize()
        fun onToggleOneHanded()
        fun onToggleFloating()
        fun onCycleResize()
        fun onUndo()
        fun onDeleteBackward()
        fun onShareApp()
        fun onOpenSymbols()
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
    private var menuPage = 0 // 0, 1, 2
    private var isShowingMenu = false
    private var currentActiveLayout: KeyboardLayoutId = KeyboardLayoutId.ENGLISH
    private var oneHandedActive = false
    private var floatingActive = false

    // Horizontal swipe state for butter-smooth finger-tracking menu paging
    private var swipeStartX = 0f
    private var swipeStartY = 0f
    private var isHorizontalSwiping = false
    private var menuGridView: View? = null

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!isShowingMenu) return super.onInterceptTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeStartX = ev.x
                swipeStartY = ev.y
                isHorizontalSwiping = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - swipeStartX)
                val dy = abs(ev.y - swipeStartY)
                if (dx > 16f * density && dx > dy * 1.15f) {
                    isHorizontalSwiping = true
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isHorizontalSwiping = false
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isShowingMenu) return super.onTouchEvent(event)
        val grid = menuGridView
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeStartX = event.x
                swipeStartY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val rawDx = event.x - swipeStartX
                // Rubber-band resistance on page 0 (right drag) and page 2 (left drag)
                val atEdge = (menuPage == 0 && rawDx > 0f) || (menuPage == 2 && rawDx < 0f)
                val visualDx = if (atEdge) rawDx * 0.28f else rawDx
                grid?.translationX = visualDx
                grid?.alpha = (1f - (abs(visualDx) / (width.coerceAtLeast(1) * 1.3f))).coerceIn(0.45f, 1f)
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - swipeStartX
                val threshold = maxOf(42f * density, width * 0.18f)
                val nextPage = when {
                    dx < -threshold && menuPage < 2 -> menuPage + 1
                    dx > threshold && menuPage > 0 -> menuPage - 1
                    else -> menuPage
                }
                if (nextPage != menuPage) {
                    val slideDir = if (nextPage > menuPage) -1 else 1
                    menuPage = nextPage
                    showMenu(palette, currentActiveLayout, oneHandedActive, floatingActive, animateFromDir = slideDir)
                } else {
                    // Smooth spring-back to center
                    grid?.animate()
                        ?.translationX(0f)
                        ?.alpha(1f)
                        ?.setDuration(190L)
                        ?.setInterpolator(DecelerateInterpolator(1.8f))
                        ?.start()
                }
                isHorizontalSwiping = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                grid?.animate()?.translationX(0f)?.alpha(1f)?.setDuration(160L)?.start()
                isHorizontalSwiping = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun makePillStateBg(normal: Int, pressed: Int, radiusDp: Float = 28f): StateListDrawable {
        val r = radiusDp * density
        val depthPx = (3f * density).toInt()
        val shadow = GradientDrawable().apply {
            setColor(if (palette.isDark) 0x66000000 else 0x28000000)
            cornerRadius = r
        }
        val face = GradientDrawable().apply {
            setColor(normal)
            cornerRadius = r
            setStroke((1f * density).toInt().coerceAtLeast(1), if (palette.isDark) 0x2AFFFFFF else 0x55FFFFFF)
        }
        val raised3d = LayerDrawable(arrayOf(shadow, face)).apply {
            setLayerInset(0, 0, depthPx, 0, 0)
            setLayerInset(1, 0, 0, 0, depthPx)
        }
        val pressedDrawable = GradientDrawable().apply {
            setColor(pressed)
            cornerRadius = r
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressedDrawable)
            addState(intArrayOf(), raised3d)
        }
    }

    private val emojiCategories = listOf(
        "😀" to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "🙃", "😉", "😊",
            "😇", "🥰", "😍", "🤩", "😘", "😗", "😚", "😙", "🥲", "😋", "😛", "😜",
            "🤪", "😝", "🤑", "🤗", "🤭", "🫢", "🤫", "🤔", "🫡", "🤐", "🤨", "😐",
            "😑", "😶", "🫥", "😏", "😒", "🙄", "😬", "😮‍💨", "🤥", "😌", "😔", "😪",
            "🤤", "😴", "😷", "🤒", "🤕", "🤢", "🤮", "🤧", "🥵", "🥶", "🥴", "😵",
            "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐", "😕", "🫤", "😟", "🙁", "😮",
            "😯", "😲", "😳", "🥺", "🥹", "😦", "😧", "😨", "😰", "😥", "😢", "😭",
            "😱", "😖", "😣", "😞", "😓", "😩", "😫", "🥱", "😤", "😡", "😠", "🤬",
            "😈", "👿", "💀", "☠️", "💩", "🤡", "👹", "👻", "👽", "🤖"
        ),
        "👋" to listOf(
            "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴", "👌", "🤌", "🤏",
            "✌️", "🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️",
            "🫵", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "🫶", "👐", "🤲",
            "🤝", "🙏", "✍️", "💅", "🤳", "💪", "🦾", "👀", "👁️", "🧠", "🗣️", "👤",
            "👥", "🫂", "👶", "👧", "🧒", "👦", "👩", "🧑", "👨", "👵", "🧓", "👴"
        ),
        "❤️" to listOf(
            "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜", "🤎", "🖤", "🩶", "🤍",
            "💔", "❤️‍🔥", "❤️‍🩹", "❣️", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟",
            "✨", "⭐", "🌟", "💫", "⚡", "🔥", "💥", "💢", "💨", "💦", "💤", "💯",
            "🎉", "🎊", "🎈", "🎁", "🎀", "🏆", "🥇", "🥈", "🥉", "🎖️", "👑", "💎",
            "✅", "❌", "⚠️", "❓", "❗", "💬", "💭", "🔔", "🎵", "🎶"
        ),
        "🐶" to listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐻‍❄️", "🐨", "🐯", "🦁",
            "🐮", "🐷", "🐸", "🐵", "🙈", "🙉", "🙊", "🐔", "🐧", "🐦", "🐤", "🦆",
            "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄", "🐝", "🦋", "🐌", "🐞", "🐢",
            "🐍", "🦎", "🐙", "🦑", "🦐", "🦀", "🐡", "🐠", "🐟", "🐬", "🐳", "🐋",
            "🦈", "🐊", "🐆", "🦓", "🦍", "🐘", "🦛", "🦏", "🐪", "🦒", "🦘", "🦚",
            "🦜", "🦢", "🦩", "🕊️", "🐇", "🦝", "🦦", "🦥", "🐿️", "🦔"
        ),
        "🌸" to listOf(
            "🌸", "🌺", "🌹", "🥀", "🌷", "💐", "🌻", "🌼", "🪻", "🪷", "🌱", "🪴",
            "🌲", "🌳", "🌴", "🌵", "🌾", "🌿", "☘️", "🍀", "🍁", "🍂", "🍃", "🍄",
            "☀️", "🌤️", "⛅", "🌥️", "☁️", "🌦️", "🌧️", "⛈️", "🌩️", "🌨️", "❄️", "☃️",
            "🌬️", "💨", "🌪️", "🌫️", "🌈", "☔", "⚡", "🌙", "🌛", "🌜", "🌕", "🌖",
            "🌗", "🌘", "🌑", "🌒", "🌓", "🌔", "⭐", "🌟", "✨", "☄️", "🔥", "💧",
            "🌊", "🌍", "🌎", "🌏", "🏔️", "⛰️", "🌋", "🏝️"
        ),
        "🍔" to listOf(
            "☕", "🍵", "🧋", "🥤", "🧃", "🥛", "🍺", "🥂", "🍾", "🍕", "🍔", "🍟",
            "🌭", "🥪", "🌮", "🌯", "🥙", "🥚", "🍳", "🥘", "🍲", "🥗", "🍿", "🧈",
            "🍜", "🍝", "🍛", "🍚", "🍙", "🍱", "🥟", "🍤", "🍥", "🥮", "🍡", "🍦",
            "🍧", "🍨", "🍩", "🍪", "🎂", "🍰", "🧁", "🥧", "🍫", "🍬", "🍭", "🍯",
            "🍎", "🍏", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐", "🍈", "🍒",
            "🍑", "🥭", "🍍", "🥥", "🥝", "🍅", "🥑", "🥦", "🌶️", "🧄", "🧅", "🥔"
        ),
        "⚽" to listOf(
            "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱", "🪀", "🏓",
            "🏸", "🏒", "🏏", "🥅", "⛳", "🪁", "🏹", "🎣", "🤿", "🥊", "🥋", "⛸️",
            "🎿", "🛹", "🛼", "🎯", "🎮", "🕹️", "🎲", "♟️", "🧩", "🎭", "🎨", "🎬",
            "🎤", "🎧", "🎼", "🎹", "🥁", "🎷", "🎺", "🎸", "🎻", "🎪", "🏆", "🥇",
            "🥈", "🥉", "🏅", "🎖️"
        ),
        "✈️" to listOf(
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑", "🚒", "🚐", "🛻", "🚚",
            "🚜", "🛵", "🏍️", "🚲", "🛴", "🚂", "🚆", "🚇", "✈️", "🛫", "🛬", "🚀",
            "🛸", "🚁", "⛵", "🚤", "🛳️", "⛴️", "🏠", "🏡", "🏢", "🏥", "🏦", "🏨",
            "🏫", "🕌", "🕍", "⛪", "🏰", "🗼", "🗽", "🎡", "🎢", "🏖️", "🏜️", "🗺️"
        ),
        "💡" to listOf(
            "📱", "💻", "⌨️", "🖥️", "🖨️", "📷", "🎥", "📺", "📻", "⏰", "⏱️", "🔋",
            "🔌", "💡", "🔦", "🕯️", "💸", "💵", "💰", "💳", "💎", "⚖️", "🔧", "🔨",
            "⚙️", "🔒", "🔓", "🔑", "🗝️", "📦", "✉️", "📧", "📝", "📚", "📖", "📌",
            "📍", "📎", "✂️", "🗑️", "📅", "📆", "📊", "📈", "📉", "🧲", "🧪", "🔬",
            "🔭", "🩺", "💊", "🩹", "🎁", "🎈", "🎀", "🛒"
        ),
        "🇧🇩" to listOf(
            "🇧🇩", "🇮🇳", "🇵🇰", "🇳🇵", "🇱🇰", "🇧🇹", "🇲🇻", "🇦🇫",
            "🇸🇦", "🇦🇪", "🇶🇦", "🇰🇼", "🇴🇲", "🇧🇭", "🇹🇷", "🇪🇬",
            "🇲🇾", "🇮🇩", "🇸🇬", "🇹🇭", "🇻🇳", "🇵🇭", "🇯🇵", "🇰🇷",
            "🇨🇳", "🇹🇼", "🇭🇰", "🇦🇺", "🇳🇿",
            "🇺🇸", "🇨🇦", "🇬🇧", "🇮🇪", "🇫🇷", "🇩🇪", "🇮🇹", "🇪🇸",
            "🇵🇹", "🇳🇱", "🇧🇪", "🇨🇭", "🇸🇪", "🇳🇴", "🇩🇰", "🇫🇮",
            "🇵🇱", "🇺🇦", "🇷🇺", "🇬🇷", "🇧🇷", "🇦🇷", "🇲🇽", "🇿🇦",
            "🇳🇬", "🇰🇪", "🇵🇸", "🏁", "🚩", "🏳️", "🏴"
        ),
        "^_^" to listOf(
            "(^_^)", "(^o^)", "(≧◡≦)", "(ಥ_ಥ)", "¯\\_(ツ)_/¯", "(╯°□°)╯︵ ┻━┻",
            "(づ｡◕‿‿◕｡)づ", "(•_•)", "(¬_¬)", "(♥_♥)", "(T_T)", "(O_O)",
            "(｡♥‿♥｡)", "(ง •̀_•́)ง", "(☞ﾟヮﾟ)☞", "(◠‿◠)", "(っ˘̩╭╮˘̩)っ", "ʕ•ᴥ•ʔ"
        )
    )

    fun setPanelHeight(heightPx: Int) {
        val lp = layoutParams ?: LayoutParams(LayoutParams.MATCH_PARENT, heightPx)
        lp.height = heightPx
        layoutParams = lp
    }

    fun showMenu(
        newPalette: NoxThemePalette,
        activeLayout: KeyboardLayoutId,
        isOneHanded: Boolean = oneHandedActive,
        isFloating: Boolean = floatingActive,
        animateFromDir: Int = 0 // -1 = slide in from right, +1 = slide in from left
    ) {
        palette = newPalette
        isShowingMenu = true
        currentActiveLayout = activeLayout
        oneHandedActive = isOneHanded
        floatingActive = isFloating
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        data class MenuPill(
            @DrawableRes val iconRes: Int,
            val label: String,
            val hasChevron: Boolean = false,
            val highlighted: Boolean = false,
            val onClick: () -> Unit
        )

        val pages: List<List<MenuPill>> = listOf(
            // Page 1
            listOf(
                MenuPill(R.drawable.ic_tb_emoji, "Emoji", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.EMOJI) },
                MenuPill(R.drawable.ic_tb_onehand, "One-handed", highlighted = oneHandedActive) { listener?.onToggleOneHanded() },
                MenuPill(R.drawable.ic_tb_text_edit, "Text editing", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.TEXT_EDIT) },
                MenuPill(R.drawable.ic_tb_share, "Share Nox") { listener?.onShareApp() },
                MenuPill(R.drawable.ic_tb_resize, "Resize") { listener?.onCycleResize() },
                MenuPill(R.drawable.ic_tb_floating, "Floating", highlighted = floatingActive) { listener?.onToggleFloating() }
            ),
            // Page 2
            listOf(
                MenuPill(R.drawable.ic_tb_undo, "Undo") { listener?.onUndo() },
                MenuPill(R.drawable.ic_tb_globe, "Next language") {
                    val all = KeyboardLayoutId.entries
                    val next = all[(all.indexOf(activeLayout) + 1) % all.size]
                    listener?.onSwitchLayout(next)
                    listener?.onSelectPanel(ToolPanelType.NONE)
                },
                MenuPill(R.drawable.ic_tb_clipboard, "Clipboard", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.CLIPBOARD) },
                MenuPill(R.drawable.ic_tb_sticker, "Sticker", hasChevron = true) {
                    selectedEmojiCategory = emojiCategories.lastIndex
                    listener?.onSelectPanel(ToolPanelType.EMOJI)
                },
                MenuPill(R.drawable.ic_tb_symbols, "Symbols", hasChevron = true) { listener?.onOpenSymbols() },
                MenuPill(R.drawable.ic_tb_mic, "Voice", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.VOICE) }
            ),
            // Page 3
            listOf(
                MenuPill(R.drawable.ic_tb_theme, "Theme", hasChevron = true) { listener?.onOpenThemes() }
            )
        )

        val currentPage = menuPage.coerceIn(0, pages.lastIndex)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setPadding((12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt(), (8 * density).toInt())
        }

        // 2-column pill grid (fills upper space)
        val grid = GridLayout(context).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val items = pages[currentPage]
        items.forEach { pill ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((16 * density).toInt(), (14 * density).toInt(), (14 * density).toInt(), (14 * density).toInt())
                background = makePillStateBg(
                    normal = if (pill.highlighted) palette.actionKeyBg else palette.keyBg,
                    pressed = palette.keyPressedBg,
                    radiusDp = 28f
                )
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt())
                }
                setOnClickListener { pill.onClick() }
            }
            val fg = if (pill.highlighted) palette.actionKeyText else palette.keyText
            val iconPx = (22 * density).toInt()
            card.addView(ImageView(context).apply {
                setImageResource(pill.iconRes)
                setColorFilter(fg, PorterDuff.Mode.SRC_IN)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx).apply {
                    marginEnd = (12 * density).toInt()
                }
            })
            card.addView(TextView(context).apply {
                text = pill.label
                setTextColor(fg)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            })
            if (pill.hasChevron) {
                card.addView(TextView(context).apply {
                    text = "›"
                    setTextColor(fg)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                })
            }
            grid.addView(card)
        }
        // Keep single-item Page 3 aligned to left column like Image 3
        if (items.size == 1) {
            grid.addView(View(context).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = 1
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
            })
        }
        menuGridView = grid
        if (animateFromDir != 0) {
            val startOffset = (if (animateFromDir < 0) 1f else -1f) * (width.takeIf { it > 0 } ?: (320 * density).toInt()) * 0.38f
            grid.translationX = startOffset
            grid.alpha = 0.25f
            grid.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(220L)
                .setInterpolator(DecelerateInterpolator(2f))
                .start()
        }
        root.addView(grid)

        // Bottom Footer: Centered 3 Pagination Dots (active dot expands into pill!) + Outlined Pill Edit button
        val footer = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (42 * density).toInt())
        }

        val dotsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.CENTER)
        }
        for (p in pages.indices) {
            val active = p == currentPage
            val dotW = ((if (active) 20 else 7) * density).toInt()
            val dotH = (7 * density).toInt()
            val dotWrap = FrameLayout(context).apply {
                setPadding((6 * density).toInt(), (8 * density).toInt(), (6 * density).toInt(), (8 * density).toInt())
                setOnClickListener {
                    if (p != menuPage) {
                        val dir = if (p > menuPage) -1 else 1
                        menuPage = p
                        showMenu(palette, activeLayout, oneHandedActive, floatingActive, animateFromDir = dir)
                    }
                }
            }
            dotWrap.addView(View(context).apply {
                layoutParams = LayoutParams(dotW, dotH, Gravity.CENTER)
                background = GradientDrawable().apply {
                    cornerRadius = 4f * density
                    setColor(if (active) palette.actionKeyBg else palette.hintText)
                }
            })
            dotsRow.addView(dotWrap)
        }
        footer.addView(dotsRow)

        val editBtn = FrameLayout(context).apply {
            layoutParams = LayoutParams((64 * density).toInt(), (34 * density).toInt(), Gravity.END or Gravity.CENTER_VERTICAL)
            background = GradientDrawable().apply {
                setColor(0x00000000)
                cornerRadius = 17f * density
                setStroke((1.5f * density).toInt(), palette.hintText)
            }
            val iconPx = (19 * density).toInt()
            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_tb_edit)
                setColorFilter(palette.keyText, PorterDuff.Mode.SRC_IN)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LayoutParams(iconPx, iconPx, Gravity.CENTER)
            })
            setOnClickListener { listener?.onOpenCustomize() }
        }
        footer.addView(editBtn)

        root.addView(footer)
        addView(root)
    }

    fun showEmoji(newPalette: NoxThemePalette) {
        palette = newPalette
        isShowingMenu = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        // Horizontally scrollable pill category tabs (9 categories)
        val tabScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (40 * density).toInt())
            setBackgroundColor(palette.topBarBg)
        }
        val tabBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((6 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
        }
        emojiCategories.forEachIndexed { idx, (tabIcon, _) ->
            val active = idx == selectedEmojiCategory
            val tab = TextView(context).apply {
                text = tabIcon
                gravity = Gravity.CENTER
                setTextColor(if (active) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (tabIcon == "^_^") 12.5f else 18f)
                typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
                layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, (32 * density).toInt()).apply {
                    marginEnd = (4 * density).toInt()
                }
                if (active) {
                    background = GradientDrawable().apply {
                        setColor(palette.actionKeyBg)
                        cornerRadius = 16f * density
                    }
                }
                setOnClickListener {
                    selectedEmojiCategory = idx
                    showEmoji(palette)
                }
            }
            tabBar.addView(tab)
        }
        tabScroll.addView(tabBar)
        root.addView(tabScroll)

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

        // Gboard-style bottom bar inside Emoji panel: [ABC]  [Search/Quick]  [⌫]
        val bottomBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(palette.topBarBg)
            setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (40 * density).toInt())
        }
        bottomBar.addView(TextView(context).apply {
            text = "ABC"
            gravity = Gravity.CENTER
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((14 * density).toInt(), (5 * density).toInt(), (14 * density).toInt(), (5 * density).toInt())
            background = makePillStateBg(palette.functionalKeyBg, palette.keyPressedBg, 16f)
            setOnClickListener { listener?.onSelectPanel(ToolPanelType.NONE) }
        })
        bottomBar.addView(View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })
        bottomBar.addView(TextView(context).apply {
            text = "⌫"
            gravity = Gravity.CENTER
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setPadding((18 * density).toInt(), (4 * density).toInt(), (18 * density).toInt(), (4 * density).toInt())
            background = makePillStateBg(palette.functionalKeyBg, palette.keyPressedBg, 16f)
            setOnClickListener { listener?.onDeleteBackward() }
        })
        root.addView(bottomBar)
        addView(root)
    }

    fun showClipboard(newPalette: NoxThemePalette, items: List<ClipboardItem>, enabled: Boolean) {
        palette = newPalette
        isShowingMenu = false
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
            // Gboard-style 2-column clipboard cards
            val grid = GridLayout(context).apply {
                columnCount = 2
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            }
            items.forEach { clip ->
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding((12 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (8 * density).toInt())
                    background = makePillStateBg(palette.keyBg, palette.keyPressedBg, 18f)
                    layoutParams = GridLayout.LayoutParams().apply {
                        width = 0
                        height = LayoutParams.WRAP_CONTENT
                        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                        setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                    }
                    setOnClickListener { listener?.onInsertText(clip.text) }
                }
                card.addView(TextView(context).apply {
                    text = clip.text
                    maxLines = 3
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                })
                val actionRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.END
                    setPadding(0, (6 * density).toInt(), 0, 0)
                }
                actionRow.addView(TextView(context).apply {
                    text = if (clip.pinned) "📌 Pinned" else "Pin"
                    setTextColor(if (clip.pinned) palette.actionKeyBg else palette.hintText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding((6 * density).toInt(), (2 * density).toInt(), (8 * density).toInt(), (2 * density).toInt())
                    setOnClickListener { listener?.onToggleClipboardPin(clip.id) }
                })
                actionRow.addView(TextView(context).apply {
                    text = "✕"
                    setTextColor(palette.hintText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setPadding((6 * density).toInt(), (2 * density).toInt(), (4 * density).toInt(), (2 * density).toInt())
                    setOnClickListener { listener?.onDeleteClipboardItem(clip.id) }
                })
                card.addView(actionRow)
                grid.addView(card)
            }
            scroll.addView(grid)
            root.addView(scroll)
        }
        addView(root)
    }

    fun showTextEdit(newPalette: NoxThemePalette) {
        palette = newPalette
        isShowingMenu = false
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
                background = makePillStateBg(
                    normal = if (highlighted) palette.actionKeyBg else palette.keyBg,
                    pressed = palette.keyPressedBg,
                    radiusDp = 24f
                )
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

        grid.addView(makeBtn("⇤ Home") { listener?.onEditorCommand("home") })
        grid.addView(makeBtn("▲") { listener?.onCursorMove(0, -1, selectingMode) })
        grid.addView(makeBtn("Select All") { listener?.onEditorCommand("select_all") })
        grid.addView(makeBtn("Copy") { listener?.onEditorCommand("copy") })

        grid.addView(makeBtn("◀") { listener?.onCursorMove(-1, 0, selectingMode) })
        grid.addView(makeBtn(if (selectingMode) "Select: ON" else "Select", highlighted = selectingMode) {
            selectingMode = !selectingMode
            showTextEdit(palette)
        })
        grid.addView(makeBtn("▶") { listener?.onCursorMove(1, 0, selectingMode) })
        grid.addView(makeBtn("Cut") { listener?.onEditorCommand("cut") })

        grid.addView(makeBtn("End ⇥") { listener?.onEditorCommand("end") })
        grid.addView(makeBtn("▼") { listener?.onCursorMove(0, 1, selectingMode) })
        grid.addView(makeBtn("Paste") { listener?.onEditorCommand("paste") })
        grid.addView(makeBtn("⌫") { listener?.onDeleteBackward() })

        addView(grid)
    }

    fun showTranslate(newPalette: NoxThemePalette, activeLayout: KeyboardLayoutId) {
        palette = newPalette
        isShowingMenu = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt())
        }

        container.addView(TextView(context).apply {
            text = "Switch Keyboard Language"
            setTextColor(palette.hintText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, 0, 4, (8 * density).toInt())
        })

        // 2x2 pill layout buttons
        val langGrid = GridLayout(context).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        KeyboardLayoutId.entries.forEach { layout ->
            val selected = layout == activeLayout
            val chip = TextView(context).apply {
                text = layout.displayName
                gravity = Gravity.CENTER
                setTextColor(if (selected) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt())
                background = makePillStateBg(
                    normal = if (selected) palette.actionKeyBg else palette.keyBg,
                    pressed = palette.keyPressedBg,
                    radiusDp = 24f
                )
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                }
                setOnClickListener {
                    listener?.onSwitchLayout(layout)
                    listener?.onSelectPanel(ToolPanelType.NONE)
                }
            }
            langGrid.addView(chip)
        }
        container.addView(langGrid)

        container.addView(TextView(context).apply {
            text = "Quick Bangla Phrases (1-Tap Insert)"
            setTextColor(palette.hintText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, (12 * density).toInt(), 4, (8 * density).toInt())
        })

        val phrases = listOf(
            "আসসালামু আলাইকুম ", "কেমন আছেন? ", "ভালো আছি ",
            "ধন্যবাদ ", "ইনশাআল্লাহ ", "ঠিক আছে "
        )
        val phraseGrid = GridLayout(context).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        phrases.forEach { phrase ->
            val btn = TextView(context).apply {
                text = phrase.trim()
                gravity = Gravity.CENTER
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
                background = makePillStateBg(palette.functionalKeyBg, palette.keyPressedBg, 22f)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                }
                setOnClickListener { listener?.onInsertText(phrase) }
            }
            phraseGrid.addView(btn)
        }
        container.addView(phraseGrid)

        scroll.addView(container)
        addView(scroll)
    }

    fun showVoice(newPalette: NoxThemePalette, statusText: String, listening: Boolean) {
        palette = newPalette
        isShowingMenu = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setPadding((16 * density).toInt(), (8 * density).toInt(), (16 * density).toInt(), (10 * density).toInt())
        }

        // Animated 3D Glowing Voice Orb
        val orbSize = (128 * density).toInt()
        val orb = AnimatedVoiceMicView(context).apply {
            layoutParams = LinearLayout.LayoutParams(orbSize, orbSize)
            setListening(listening)
            setOnClickListener {
                if (listening) listener?.onVoiceStop() else listener?.onVoiceStart()
            }
        }
        box.addView(orb)

        box.addView(TextView(context).apply {
            text = statusText
            gravity = Gravity.CENTER
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, (6 * density).toInt(), 0, (10 * density).toInt())
        })

        box.addView(TextView(context).apply {
            text = if (listening) "Stop Listening" else "Tap Orb to Speak"
            gravity = Gravity.CENTER
            setTextColor(palette.actionKeyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((22 * density).toInt(), (9 * density).toInt(), (22 * density).toInt(), (9 * density).toInt())
            background = makePillStateBg(palette.actionKeyBg, palette.keyPressedBg, 22f)
            setOnClickListener {
                if (listening) listener?.onVoiceStop() else listener?.onVoiceStart()
            }
        })

        addView(box)
    }
}
