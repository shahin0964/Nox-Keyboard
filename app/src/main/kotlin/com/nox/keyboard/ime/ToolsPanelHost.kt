package com.nox.keyboard.ime

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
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
import com.nox.keyboard.data.ClipItemType
import com.nox.keyboard.data.ClipboardItem
import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette
import com.nox.keyboard.engine.BanglaStickerEngine
import com.nox.keyboard.engine.BanglaStickerItem
import com.nox.keyboard.engine.GifItem
import com.nox.keyboard.engine.GiphyClient
import com.nox.keyboard.engine.StylishFontEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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
        fun onInsertImageUri(uriString: String)
        fun onSendBanglaSticker(item: BanglaStickerItem)
        fun onSendGiphyGif(item: GifItem)
        fun onSelectTypingFont(fontId: String)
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
        fun onRefreshClipboard()
        fun onCursorMove(dx: Int, dy: Int, selecting: Boolean)
        fun onEditorCommand(cmd: String) // "select_all", "copy", "cut", "paste", "home", "end"
        fun onVoiceStart()
        fun onVoiceStop()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private val panelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var gifLoadJob: Job? = null
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private val recentPrefs = context.getSharedPreferences("nox_recent_emojis", Context.MODE_PRIVATE)
    private var selectedEmojiCategory = 1 // Default to Smileys (0 is Recent 🕒)

    private fun loadRecentEmojis(): List<String> {
        val raw = recentPrefs.getString("recent_list", "").orEmpty()
        if (raw.isBlank()) return listOf("😂", "❤️", "🔥", "👍", "🙏", "😍", "😊", "🇧🇩", "🎉", "😭", "🥰", "✨")
        return raw.split("\u001F").filter { it.isNotBlank() }
    }

    private fun recordRecentEmoji(emo: String) {
        val cur = loadRecentEmojis().toMutableList()
        cur.remove(emo)
        cur.add(0, emo)
        val trimmed = cur.take(42)
        recentPrefs.edit().putString("recent_list", trimmed.joinToString("\u001F")).apply()
    }
    private var selectedKaomojiCategory = 0
    private var selectedGifCategory = 0
    private var selectingMode = false
    private var menuPage = 0 // 0, 1, 2
    private var isShowingMenu = false
    private var isShowingEmoji = false
    private var currentActiveLayout: KeyboardLayoutId = KeyboardLayoutId.ENGLISH
    private var oneHandedActive = false
    private var floatingActive = false

    // Horizontal swipe state for butter-smooth finger-tracking menu & emoji category paging
    private var swipeStartX = 0f
    private var swipeStartY = 0f
    private var isHorizontalSwiping = false
    private var swipeContentView: View? = null

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!isShowingMenu && !isShowingEmoji) return super.onInterceptTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeStartX = ev.x
                swipeStartY = ev.y
                isHorizontalSwiping = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - swipeStartX)
                val dy = abs(ev.y - swipeStartY)
                if (dx > 18f * density && dx > dy * 1.25f) {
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
        if (!isShowingMenu && !isShowingEmoji) return super.onTouchEvent(event)
        val content = swipeContentView
        val curIndex = if (isShowingMenu) menuPage else selectedEmojiCategory
        val maxIndex = if (isShowingMenu) 2 else emojiCategories.lastIndex

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeStartX = event.x
                swipeStartY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val rawDx = event.x - swipeStartX
                val atEdge = (curIndex == 0 && rawDx > 0f) || (curIndex == maxIndex && rawDx < 0f)
                val visualDx = if (atEdge) rawDx * 0.28f else rawDx
                content?.translationX = visualDx
                content?.alpha = (1f - (abs(visualDx) / (width.coerceAtLeast(1) * 1.3f))).coerceIn(0.45f, 1f)
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - swipeStartX
                val threshold = maxOf(42f * density, width * 0.18f)
                val nextIndex = when {
                    dx < -threshold && curIndex < maxIndex -> curIndex + 1
                    dx > threshold && curIndex > 0 -> curIndex - 1
                    else -> curIndex
                }
                if (nextIndex != curIndex) {
                    val slideDir = if (nextIndex > curIndex) -1 else 1
                    if (isShowingMenu) {
                        menuPage = nextIndex
                        showMenu(palette, currentActiveLayout, oneHandedActive, floatingActive, animateFromDir = slideDir)
                    } else {
                        selectedEmojiCategory = nextIndex
                        showEmoji(palette, animateFromDir = slideDir)
                    }
                } else {
                    content?.animate()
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
                content?.animate()?.translationX(0f)?.alpha(1f)?.setDuration(160L)?.start()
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

    private val emojiCategoryTitles = listOf(
        "RECENT & FREQUENT",
        "SMILEYS & EMOTION",
        "PEOPLE & GESTURES",
        "HEARTS & SPARKLES",
        "ANIMALS",
        "NATURE & WEATHER",
        "FOOD & DRINK",
        "ACTIVITIES & SPORTS",
        "TRAVEL & PLACES",
        "OBJECTS & TECH",
        "SYMBOLS & ZODIAC",
        "WORLD FLAGS",
        "KAOMOJI"
    )

    private val emojiCategories = listOf(
        "🕒" to emptyList(),
        "😀" to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "🙃", "🫠", "😉",
            "😊", "😇", "🥰", "😍", "🤩", "😘", "😗", "☺️", "😚", "😙", "🥲", "😋",
            "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🫢", "🫣", "🤫", "🤔", "🫡",
            "🤐", "🤨", "😐", "😑", "😶", "🫥", "😶‍🌫️", "😏", "😒", "🙄", "😬", "😮‍💨",
            "🤥", "🫨", "😌", "😔", "😪", "🤤", "😴", "😷", "🤒", "🤕", "🤢", "🤮",
            "🤧", "🥵", "🥶", "🥴", "😵", "😵‍💫", "🤯", "🤠", "🥳", "🥸", "😎", "🤓",
            "🧐", "😕", "🫤", "😟", "🙁", "☹️", "😮", "😯", "😲", "😳", "🥺", "🥹",
            "😦", "😧", "😨", "😰", "😥", "😢", "😭", "😱", "😖", "😣", "😞", "😓",
            "😩", "😫", "🥱", "😤", "😡", "😠", "🤬", "😈", "👿", "💀", "☠️", "💩",
            "🤡", "👹", "👺", "👻", "👽", "👾", "🤖", "😺", "😸", "😹", "😻", "😼",
            "😽", "🙀", "😿", "😾", "🙈", "🙉", "🙊", "💋", "💌", "💘", "💝", "💖"
        ),
        "👋" to listOf(
            "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴", "🫷", "🫸", "👌",
            "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆", "🖕",
            "👇", "☝️", "🫵", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "🫶",
            "👐", "🤲", "🤝", "🙏", "✍️", "💅", "🤳", "💪", "🦾", "🦿", "🦵", "🦶",
            "👂", "🦻", "👃", "🧠", "🫀", "🫁", "🦷", "🦴", "👀", "👁️", "👅", "👄",
            "🫦", "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "🧔", "👩", "🧓", "👴",
            "👵", "🙍", "🙎", "🙅", "🙆", "💁", "🙋", "🧏", "🙇", "🤦", "🤷", "👮",
            "🕵️", "💂", "🥷", "👷", "🫅", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰",
            "🤰", "🤱", "👼", "🎅", "🤶", "🦸", "🦹", "🧙", "🧚", "🧛", "🧜", "🧝",
            "🧞", "🧟", "💆", "💇", "🚶", "🧍", "🧎", "🏃", "💃", "🕺", "👯", "🫂"
        ),
        "❤️" to listOf(
            "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜", "🤎", "🖤", "🩶", "🤍",
            "💔", "❤️‍🔥", "❤️‍🩹", "❣️", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟",
            "♥️", "💌", "💋", "💍", "💎", "💐", "🌹", "🥀", "🧸", "🎀", "🎁", "🎈",
            "✨", "⭐", "🌟", "💫", "⚡", "🔥", "💥", "💢", "💨", "💦", "💤", "💯",
            "🎉", "🎊", "🪅", "🪩", "🏆", "🥇", "🥈", "🥉", "🏅", "🎖️", "👑", "🪄",
            "🎵", "🎶", "🎼", "💬", "💭", "🗯️", "🗨️", "🔔", "🔕", "📣", "📢", "🕊️"
        ),
        "🐶" to listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐻‍❄️", "🐨", "🐯", "🦁",
            "🐮", "🐷", "🐽", "🐸", "🐵", "🙈", "🙉", "🙊", "🐒", "🐔", "🐧", "🐦",
            "🐤", "🐣", "🐥", "🦆", "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄", "🐝",
            "🪱", "🐛", "🦋", "🐌", "🐞", "🐜", "🪰", "🪲", "🪳", "🦟", "🦗", "🕷️",
            "🕸️", "🦂", "🐢", "🐍", "🦎", "🦖", "🦕", "🐙", "🦑", "🦐", "🦞", "🦀",
            "🪸", "🪼", "🐡", "🐠", "🐟", "🐬", "🐳", "🐋", "🦈", "🐊", "🐅", "🐆",
            "🦓", "🦍", "🦧", "🦣", "🐘", "🦛", "🦏", "🐪", "🐫", "🦒", "🦘", "🦬",
            "🐃", "🐂", "🐄", "🐎", "🐖", "🐏", "🐑", "🦙", "🐐", "🦌", "🐕", "🐩",
            "🦮", "🐈", "🐈‍⬛", "🪶", "🐓", "🦃", "🦤", "🦚", "🦜", "🪽", "🐦‍⬛", "🪿",
            "🦢", "🦩", "🕊️", "🐇", "🦝", "🦨", "🦡", "🦫", "🦦", "🦥", "🐁", "🐀",
            "🐿️", "🦔", "🐾", "🐉", "🐲"
        ),
        "🌸" to listOf(
            "🌸", "🌺", "🌹", "🥀", "🌷", "💐", "🌻", "🌼", "🪻", "🪷", "💮", "🏵️",
            "🌱", "🪴", "🌲", "🌳", "🌴", "🪵", "🌵", "🌾", "🌿", "☘️", "🍀", "🍁",
            "🍂", "🍃", "🪹", "🪺", "🍄", "🐚", "🪨", "🌊", "💧", "💦", "🫧", "🔥",
            "☀️", "🌤️", "⛅", "🌥️", "☁️", "🌦️", "🌧️", "⛈️", "🌩️", "🌨️", "❄️", "☃️",
            "⛄", "🌬️", "💨", "🌪️", "🌫️", "🌈", "☔", "☂️", "⚡", "☄️", "💥", "✨",
            "🌙", "🌛", "🌜", "🌝", "🌞", "🪐", "🌕", "🌖", "🌗", "🌘", "🌑", "🌒",
            "🌓", "🌔", "⭐", "🌟", "🌠", "🌌", "🌍", "🌎", "🌏", "🌐", "🏔️", "⛰️",
            "🌋", "🗻", "🏕️", "🏖️", "🏜️", "🏝️", "🏞️", "🌅", "🌄", "🌆", "🌇", "🌉"
        ),
        "🍔" to listOf(
            "☕", "🫖", "🍵", "🧋", "🥤", "🧃", "🥛", "🍼", "🍺", "🍻", "🥂", "🍷",
            "🥃", "🍸", "🍹", "🧉", "🍾", "🧊", "🍕", "🍔", "🍟", "🌭", "🥪", "🌮",
            "🌯", "🫔", "🥙", "🧆", "🥚", "🍳", "🥘", "🍲", "🫕", "🥣", "🥗", "🍿",
            "🧈", "🧂", "🥫", "🍱", "🍘", "🍙", "🍚", "🍛", "🍜", "🍝", "🍠", "🍢",
            "🍣", "🍤", "🍥", "🥮", "🍡", "🥟", "🥠", "🥡", "🦪", "🍦", "🍧", "🍨",
            "🍩", "🍪", "🎂", "🍰", "🧁", "🥧", "🍫", "🍬", "🍭", "🍮", "🍯", "🥐",
            "🥖", "🫓", "🥨", "🥯", "🥞", "🧇", "🧀", "🍖", "🍗", "🥩", "🥓", "🍎",
            "🍏", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐", "🍈", "🍒", "🍑",
            "🥭", "🍍", "🥥", "🥝", "🍅", "🍆", "🥑", "🥦", "🥬", "🥒", "🌶️", "🫑",
            "🌽", "🥕", "🫒", "🧄", "🧅", "🥔", "🫚", "🫘", "🌰", "🥜"
        ),
        "⚽" to listOf(
            "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱", "🪀", "🏓",
            "🏸", "🏒", "🏑", "🥍", "🏏", "🪃", "🥅", "⛳", "🪁", "🛝", "🏹", "🎣",
            "🤿", "🥊", "🥋", "🎽", "🛹", "🛼", "🛷", "⛸️", "🥌", "🎿", "⛷️", "🏂",
            "🪂", "🏋️", "🤼", "🤸", "⛹️", "🤺", "🤾", "🏌️", "🏇", "🧘", "🏄", "🏊",
            "🤽", "🚣", "🧗", "🚵", "🚴", "🏆", "🥇", "🥈", "🥉", "🏅", "🎖️", "🏵️",
            "🎗️", "🎫", "🎟️", "🎪", "🤹", "🎭", "🩰", "🎨", "🎬", "🎤", "🎧", "🎼",
            "🎹", "🪇", "🥁", "🪘", "🎷", "🎺", "🪗", "🎸", "🪕", "🎻", "🪈", "🎲",
            "♟️", "🎯", "🎳", "🎮", "🕹️", "🎰", "🧩"
        ),
        "✈️" to listOf(
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑", "🚒", "🚐", "🛻", "🚚",
            "🚛", "🚜", "🦯", "🦽", "🦼", "🛴", "🚲", "🛵", "🏍️", "🛺", "🚨", "🚔",
            "🚍", "🚘", "🚖", "🚡", "🚠", "🚟", "🚃", "🚋", "🚞", "🚝", "🚄", "🚅",
            "🚈", "🚂", "🚆", "🚇", "🚊", "🚉", "✈️", "🛫", "🛬", "🛩️", "💺", "🛰️",
            "🚀", "🛸", "🚁", "🛶", "⛵", "🚤", "🛥️", "🛳️", "⛴️", "🚢", "⚓", "🛟",
            "⛽", "🚧", "🚦", "🚥", "🗺️", "🗿", "🗽", "🗼", "🏰", "🏯", "🏟️", "🎡",
            "🎢", "🎠", "⛲", "⛱️", "🏖️", "🏝️", "🏜️", "🌋", "⛰️", "🏔️", "🗻", "🏕️",
            "⛺", "🏠", "🏡", "🏘️", "🏚️", "🏗️", "🏭", "🏢", "🏬", "🏣", "🏤", "🏥",
            "🏦", "🏨", "🏪", "🏫", "🏩", "💒", "🏛️", "⛪", "🕌", "🕍", "🛕", "🕋"
        ),
        "💡" to listOf(
            "⌚", "📱", "📲", "💻", "⌨️", "🖥️", "🖨️", "🖱️", "🖲️", "🕹️", "🗜️", "💽",
            "💾", "💿", "📀", "📼", "📷", "📸", "📹", "🎥", "📽️", "🎞️", "📞", "☎️",
            "📟", "📠", "📺", "📻", "🎙️", "🎚️", "🎛️", "🧭", "⏱️", "⏲️", "⏰", "🕰️",
            "⌛", "⏳", "📡", "🔋", "🪫", "🔌", "💡", "🔦", "🕯️", "🪔", "🧯", "🛢️",
            "💸", "💵", "💴", "💶", "💷", "🪙", "💰", "💳", "🪪", "💎", "⚖️", "🪜",
            "🧰", "🪛", "🔧", "🔨", "⚒️", "🛠️", "⛏️", "🪚", "🔩", "⚙️", "🪤", "🧱",
            "⛓️", "🧲", "🔫", "💣", "🧨", "🪓", "🔪", "🗡️", "⚔️", "🛡️", "🔮", "📿",
            "🧿", "🪬", "💈", "⚗️", "🔭", "🔬", "🕳️", "🩹", "🩺", "🩻", "💊", "💉",
            "🩸", "🧬", "🦠", "🧫", "🧪", "🌡️", "🧹", "🧺", "🧻", "🚽", "🚰", "🚿",
            "🛁", "🧼", "🪥", "🧽", "🪣", "🧴", "🔑", "🗝️", "🔒", "🔓", "📦", "✉️",
            "📧", "📨", "📩", "📤", "📥", "📝", "📁", "📂", "📅", "📆", "📊", "📈",
            "📉", "📋", "📌", "📍", "📎", "🖇️", "📏", "📐", "✂️", "🗑️", "📚", "📖",
            "🔖", "🏷️", "🛒", "🛍️", "🎒", "💼", "👑", "🎩", "🕶️", "👓", "🎧"
        ),
        "🔣" to listOf(
            "✅", "❌", "❎", "➕", "➖", "➗", "✖️", "♾️", "💲", "💱", "™️", "©️",
            "®️", "〰️", "➰", "➿", "🔚", "🔙", "🔛", "🔝", "🔜", "✔️", "☑️", "🔘",
            "🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "⚫", "⚪", "🟤", "🔺", "🔻", "🔸",
            "🔹", "🔶", "🔷", "🔳", "🔲", "▪️", "▫️", "◾", "◽", "◼️", "◻️", "🟥",
            "🟧", "🟨", "🟩", "🟦", "🟪", "⬛", "⬜", "🟫", "🔈", "🔇", "🔉", "🔊",
            "🔔", "🔕", "📣", "📢", "💬", "💭", "🗯️", "♠️", "♣️", "♥️", "♦️", "🃏",
            "🎴", "🀄", "♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑",
            "♒", "♓", "⛎", "🔀", "🔁", "🔂", "▶️", "⏩", "⏭️", "⏯️", "◀️", "⏪",
            "⏮️", "🔼", "⏫", "🔽", "⏬", "⏸️", "⏹️", "⏺️", "⏏️", "🎦", "🔅", "🔆",
            "📶", "🛜", "📳", "📴", "⚠️", "🚸", "⛔", "🚫", "🚳", "🚭", "🚯", "🚱",
            "🚷", "📵", "🔞", "☢️", "☣️", "⬆️", "↗️", "➡️", "↘️", "⬇️", "↙️", "⬅️",
            "↖️", "↕️", "↔️", "↩️", "↪️", "⤴️", "⤵️", "🔃", "🔄", "❓", "❔", "❕",
            "❗", "‼️", "⁉️", "💯", "0️⃣", "1️⃣", "2️⃣", "3️⃣", "4️⃣", "5️⃣", "6️⃣", "7️⃣",
            "8️⃣", "9️⃣", "🔟", "🆕", "🆓", "🆙", "🆒", "🆗", "🆘", "🆔", "🅿️", "ℹ️"
        ),
        "🇧🇩" to listOf(
            // South Asia & Neighbours
            "🇧🇩", "🇮🇳", "🇵🇰", "🇳🇵", "🇱🇰", "🇧🇹", "🇲🇻", "🇦🇫", "🇲🇲",
            // Middle East & North Africa
            "🇵🇸", "🇸🇦", "🇦🇪", "🇶🇦", "🇰🇼", "🇴🇲", "🇧🇭", "🇾🇪", "🇯🇴", "🇱🇧",
            "🇸🇾", "🇮🇶", "🇮🇷", "🇹🇷", "🇪🇬", "🇲🇦", "🇩🇿", "🇹🇳", "🇱🇾", "🇸🇩",
            // East & Southeast Asia + Central Asia
            "🇲🇾", "🇮🇩", "🇸🇬", "🇹🇭", "🇻🇳", "🇵🇭", "🇧🇳", "🇰🇭", "🇱🇦", "🇹🇱",
            "🇯🇵", "🇰🇷", "🇰🇵", "🇨🇳", "🇹🇼", "🇭🇰", "🇲🇴", "🇲🇳",
            "🇰🇿", "🇺🇿", "🇹🇲", "🇰🇬", "🇹🇯", "🇦🇿", "🇦🇲", "🇬🇪",
            // Europe
            "🇬🇧", "🏴󠁧󠁢󠁥󠁮󠁧󠁿", "🏴󠁧󠁢󠁳󠁣󠁴󠁿", "🏴󠁧󠁢󠁷󠁬󠁳󠁿", "🇮🇪", "🇫🇷", "🇩🇪", "🇮🇹", "🇪🇸", "🇵🇹",
            "🇳🇱", "🇧🇪", "🇱🇺", "🇨🇭", "🇦🇹", "🇸🇪", "🇳🇴", "🇩🇰", "🇫🇮", "🇮🇸",
            "🇵🇱", "🇨🇿", "🇸🇰", "🇭🇺", "🇷🇴", "🇧🇬", "🇬🇷", "🇨🇾", "🇭🇷", "🇷🇸",
            "🇧🇦", "🇸🇮", "🇲🇪", "🇲🇰", "🇦🇱", "🇽🇰", "🇺🇦", "🇧🇾", "🇷🇺", "🇲🇩",
            "🇪🇪", "🇱🇻", "🇱🇹", "🇲🇹", "🇲🇨", "🇦🇩", "🇱🇮", "🇸🇲", "🇻🇦", "🇪🇺",
            // Americas
            "🇺🇸", "🇨🇦", "🇲🇽", "🇧🇷", "🇦🇷", "🇨🇱", "🇨🇴", "🇵🇪", "🇻🇪", "🇪🇨",
            "🇺🇾", "🇵🇾", "🇧🇴", "🇬🇾", "🇸🇷", "🇵🇦", "🇨🇷", "🇬🇹", "🇭🇳", "🇸🇻",
            "🇳🇮", "🇧🇿", "🇨🇺", "🇯🇲", "🇭🇹", "🇩🇴", "🇵🇷", "🇧🇸", "🇹🇹", "🇧🇧",
            // Africa
            "🇿🇦", "🇳🇬", "🇰🇪", "🇬🇭", "🇪🇹", "🇹🇿", "🇺🇬", "🇷🇼", "🇸🇳", "🇨🇲",
            "🇨🇮", "🇲🇱", "🇳🇪", "🇧🇫", "🇹🇩", "🇸🇴", "🇩🇯", "🇪🇷", "🇿🇲", "🇿🇼",
            "🇲🇿", "🇦🇴", "🇳🇦", "🇧🇼", "🇲🇼", "🇲🇬", "🇲🇺", "🇸🇨", "🇨🇩", "🇨🇬",
            "🇬🇦", "🇬🇲", "🇬🇳", "🇸🇱", "🇱🇷", "🇹🇬", "🇧🇯", "🇨🇻", "🇲🇷", "🇸🇸",
            // Oceania
            "🇦🇺", "🇳🇿", "🇫🇯", "🇵🇬", "🇼🇸", "🇹🇴", "🇻🇺", "🇸🇧", "🇰🇮", "🇵🇼",
            // Special & Utility Flags
            "🇺🇳", "🏁", "🚩", "🎌", "🏴", "🏳️", "🏴‍☠️", "🏳️‍🌈", "🏳️‍⚧️"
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
        isShowingEmoji = false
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
                MenuPill(R.drawable.ic_tb_sticker, "Sticker", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.STICKER) },
                MenuPill(R.drawable.ic_tb_gif, "GIF", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.GIF) },
                MenuPill(R.drawable.ic_tb_fonts, "Fonts", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.FONTS) }
            ),
            // Page 3
            listOf(
                MenuPill(R.drawable.ic_tb_theme, "Theme", hasChevron = true) { listener?.onOpenThemes() },
                MenuPill(R.drawable.ic_tb_emoji, "Kaomoji", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.KAOMOJI) },
                MenuPill(R.drawable.ic_tb_symbols, "Symbols", hasChevron = true) { listener?.onOpenSymbols() },
                MenuPill(R.drawable.ic_tb_mic, "Voice", hasChevron = true) { listener?.onSelectPanel(ToolPanelType.VOICE) }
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
        swipeContentView = grid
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

    fun showEmoji(newPalette: NoxThemePalette, animateFromDir: Int = 0) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = true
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
                    if (idx != selectedEmojiCategory) {
                        val dir = if (idx > selectedEmojiCategory) -1 else 1
                        selectedEmojiCategory = idx
                        showEmoji(palette, animateFromDir = dir)
                    }
                }
            }
            tabBar.addView(tab)
        }
        tabScroll.addView(tabBar)
        tabScroll.post {
            val activeTabView = tabBar.getChildAt(selectedEmojiCategory)
            if (activeTabView != null) {
                val targetX = (activeTabView.left - (tabScroll.width - activeTabView.width) / 2).coerceAtLeast(0)
                tabScroll.smoothScrollTo(targetX, 0)
            }
        }
        root.addView(tabScroll)

        // iOS-style category header + spacious vivid 3D living emoji grid
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val scrollBody = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        val catTitle = emojiCategoryTitles.getOrElse(selectedEmojiCategory) { "EMOJI" }
        val items = if (selectedEmojiCategory == 0) {
            loadRecentEmojis()
        } else {
            emojiCategories[selectedEmojiCategory].second
        }
        scrollBody.addView(TextView(context).apply {
            text = "$catTitle  (${items.size})"
            setTextColor(palette.hintText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setPadding((12 * density).toInt(), (6 * density).toInt(), (12 * density).toInt(), (2 * density).toInt())
        })

        val isKaomoji = selectedEmojiCategory == emojiCategories.lastIndex
        val cols = if (isKaomoji) 3 else 7
        val grid = GridLayout(context).apply {
            columnCount = cols
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding((6 * density).toInt(), (2 * density).toInt(), (6 * density).toInt(), (8 * density).toInt())
        }
        items.forEach { emo ->
            val cell = TextView(context).apply {
                text = emo
                gravity = Gravity.CENTER
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isKaomoji) 13f else 27f)
                setPadding(0, (7 * density).toInt(), 0, (7 * density).toInt())
                background = StateListDrawable().apply {
                    addState(
                        intArrayOf(android.R.attr.state_pressed),
                        GradientDrawable().apply {
                            setColor(palette.keyPressedBg)
                            cornerRadius = 18f * density
                        }
                    )
                    addState(intArrayOf(), GradientDrawable().apply { setColor(0x00000000) })
                }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                setOnClickListener { view ->
                    // Vivid iOS-style living spring pop animation on tap
                    view.animate().cancel()
                    view.scaleX = 1.36f
                    view.scaleY = 1.36f
                    view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(220L)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                    if (!isKaomoji) recordRecentEmoji(emo)
                    listener?.onInsertText(emo)
                }
            }
            grid.addView(cell)
        }
        scrollBody.addView(grid)
        scroll.addView(scrollBody)
        swipeContentView = scroll
        if (animateFromDir != 0) {
            val startOffset = (if (animateFromDir < 0) 1f else -1f) * (width.takeIf { it > 0 } ?: (320 * density).toInt()) * 0.36f
            scroll.translationX = startOffset
            scroll.alpha = 0.25f
            scroll.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(210L)
                .setInterpolator(DecelerateInterpolator(2f))
                .start()
        }
        root.addView(scroll)
        root.addView(buildMediaBottomBar(ToolPanelType.EMOJI))
        addView(root)
    }

    private fun buildMediaBottomBar(activeMedia: ToolPanelType): LinearLayout {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(palette.topBarBg)
            setPadding((6 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (40 * density).toInt())
        }
        fun makeTab(label: String, target: ToolPanelType, weight: Float = 1f) {
            val active = activeMedia == target
            bar.addView(TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(if (active) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(0, (32 * density).toInt(), weight).apply {
                    marginStart = (2 * density).toInt()
                    marginEnd = (2 * density).toInt()
                }
                background = makePillStateBg(
                    normal = if (active) palette.actionKeyBg else palette.functionalKeyBg,
                    pressed = palette.keyPressedBg,
                    radiusDp = 16f
                )
                setOnClickListener { listener?.onSelectPanel(target) }
            })
        }
        makeTab("ABC", ToolPanelType.NONE, 0.9f)
        makeTab("😀", ToolPanelType.EMOJI, 0.85f)
        makeTab("GIF", ToolPanelType.GIF, 0.9f)
        makeTab("Sticker", ToolPanelType.STICKER, 1.1f)
        makeTab("^_^", ToolPanelType.KAOMOJI, 0.9f)
        bar.addView(TextView(context).apply {
            text = "⌫"
            gravity = Gravity.CENTER
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            layoutParams = LinearLayout.LayoutParams(0, (32 * density).toInt(), 0.85f).apply {
                marginStart = (2 * density).toInt()
            }
            background = makePillStateBg(palette.functionalKeyBg, palette.keyPressedBg, 16f)
            setOnClickListener { listener?.onDeleteBackward() }
        })
        return bar
    }

    fun showStickers(newPalette: NoxThemePalette) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val grid = GridLayout(context).apply {
            columnCount = 2
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding((8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt())
        }

        BanglaStickerEngine.stickers.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding((10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt())
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(item.startColor, item.endColor)
                ).apply {
                    cornerRadius = 20f * density
                    setStroke((1.2f * density).toInt(), 0x55FFFFFF)
                }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt())
                }
                setOnClickListener { listener?.onSendBanglaSticker(item) }
            }
            card.addView(TextView(context).apply {
                text = item.emoji
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            })
            card.addView(TextView(context).apply {
                text = item.titleBn
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            grid.addView(card)
        }
        scroll.addView(grid)
        root.addView(scroll)
        root.addView(buildMediaBottomBar(ToolPanelType.STICKER))
        addView(root)
    }

    private val kaomojiCategories = listOf(
        "Happy" to listOf("(^_^)", "(^o^)", "(≧◡≦)", "(◠‿◠)", "(✿◠‿◠)", "(●'◡'●)", "(◕‿◕)", "(*^▽^*)", "(✧ω✧)", "(☆▽☆)", "(o^▽^o)", "(⌒‿⌒)"),
        "Love" to listOf("(♥_♥)", "(｡♥‿♥｡)", "(づ￣ ³￣)づ", "(っ˘з(˘⌣˘ )", "(♡˙︶˙♡)", "(´∀｀)♡", "( ˘ ³˘)♥", "(๑′ᴗ‵๑)Ｉ Lᵒᵛᵉᵧₒᵤ♥", "(✿ ♥‿♥)", "(♥ω♥*)"),
        "Cute" to listOf("(づ｡◕‿‿◕｡)づ", "(◕ᴥ◕)", "(｡･ω･｡)", "(•ө•)♡", "(⁄ ⁄•⁄ω⁄•⁄ ⁄)", "(✿´‿`)", "(つ✧ω✧)つ", "(っ´▽`)っ", "(ᵔᴥᵔ)", "(๑˃ᴗ˂)ﻭ"),
        "Sad" to listOf("(ಥ_ಥ)", "(T_T)", "(;_;)", "(っ˘̩╭╮˘̩)っ", "(｡•́︿•̀｡)", "(╥﹏╥)", "(ಥ﹏ಥ)", "(；へ：)", "(´；ω；`)", "(｡╯︵╰｡)"),
        "Angry" to listOf("(╯°□°)╯︵ ┻━┻", "(ಠ_ಠ)", "(¬_¬)", "(╬ Ò﹏Ó)", "(ง •̀_•́)ง", "(҂` ﾛ ´)凸", "(；一_一)", "(눈_눈)", "(ò_óˇ)", "(ノಠ益ಠ)ノ"),
        "Shrug" to listOf("¯\\_(ツ)_/¯", "┐(￣ヘ￣)┌", "╮(╯▽╰)╭", "¯\\(°_o)/¯", "┐(‘～`；)┌", "(☞ﾟヮﾟ)☞", "☜(ﾟヮﾟ☜)", "(•_•)", "(O_O)", "(⊙_⊙)"),
        "Animals" to listOf("ʕ•ᴥ•ʔ", "(=^･ω･^=)", "(=^･ｪ･^=)", "(^・x・^)", "▼・ᴥ・▼", "(◕(‘人‘)◕)", "(•ө•)", "くコ:彡", "(=①ω①=)", "ฅ^•ﻌ•^ฅ"),
        "Sparkle" to listOf("✧･ﾟ: *✧･ﾟ:*", "★·.·´¯`·.·★", "｡.:*☆", "☆.｡.:*・ﾟ", "♡+:｡.｡:+♡", "★彡", "｡*ﾟ+.*.｡", "°˖✧◝(⁰▿⁰)◜✧˖°")
    )

    fun showKaomoji(newPalette: NoxThemePalette) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        val tabScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (38 * density).toInt())
            setBackgroundColor(palette.topBarBg)
        }
        val tabBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((6 * density).toInt(), (3 * density).toInt(), (6 * density).toInt(), (3 * density).toInt())
        }
        kaomojiCategories.forEachIndexed { idx, (name, _) ->
            val active = idx == selectedKaomojiCategory
            tabBar.addView(TextView(context).apply {
                text = name
                gravity = Gravity.CENTER
                setTextColor(if (active) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
                layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, (30 * density).toInt()).apply {
                    marginEnd = (4 * density).toInt()
                }
                if (active) {
                    background = GradientDrawable().apply {
                        setColor(palette.actionKeyBg)
                        cornerRadius = 15f * density
                    }
                }
                setOnClickListener {
                    selectedKaomojiCategory = idx
                    showKaomoji(palette)
                }
            })
        }
        tabScroll.addView(tabBar)
        root.addView(tabScroll)

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val grid = GridLayout(context).apply {
            columnCount = 2
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding((8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt())
        }
        kaomojiCategories[selectedKaomojiCategory].second.forEach { kao ->
            grid.addView(TextView(context).apply {
                text = kao
                gravity = Gravity.CENTER
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                setPadding((8 * density).toInt(), (11 * density).toInt(), (8 * density).toInt(), (11 * density).toInt())
                background = makePillStateBg(palette.keyBg, palette.keyPressedBg, 18f)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                }
                setOnClickListener { listener?.onInsertText(kao) }
            })
        }
        scroll.addView(grid)
        root.addView(scroll)
        root.addView(buildMediaBottomBar(ToolPanelType.KAOMOJI))
        addView(root)
    }

    fun showGif(newPalette: NoxThemePalette) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()
        gifLoadJob?.cancel()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        // Category pills
        val tabScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (38 * density).toInt())
            setBackgroundColor(palette.topBarBg)
        }
        val tabBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((6 * density).toInt(), (3 * density).toInt(), (6 * density).toInt(), (3 * density).toInt())
        }
        GiphyClient.categories.forEachIndexed { idx, (label, _) ->
            val active = idx == selectedGifCategory
            tabBar.addView(TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(if (active) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
                layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, (30 * density).toInt()).apply {
                    marginEnd = (4 * density).toInt()
                }
                if (active) {
                    background = GradientDrawable().apply {
                        setColor(palette.actionKeyBg)
                        cornerRadius = 15f * density
                    }
                }
                setOnClickListener {
                    selectedGifCategory = idx
                    showGif(palette)
                }
            })
        }
        tabScroll.addView(tabBar)
        root.addView(tabScroll)

        val contentHost = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val loadingView = TextView(context).apply {
            text = "Loading GIFs…"
            gravity = Gravity.CENTER
            setTextColor(palette.hintText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        contentHost.addView(loadingView)
        root.addView(contentHost)
        root.addView(buildMediaBottomBar(ToolPanelType.GIF))
        addView(root)

        val query = GiphyClient.categories[selectedGifCategory].second
        gifLoadJob = panelScope.launch {
            val res = GiphyClient.fetchGifs(query, limit = 14)
            res.onSuccess { items ->
                if (items.isEmpty()) {
                    loadingView.text = "No GIFs found. Try another category."
                    return@onSuccess
                }
                contentHost.removeAllViews()
                val scroll = ScrollView(context).apply {
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
                }
                val grid = GridLayout(context).apply {
                    columnCount = 2
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                    setPadding((6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt())
                }
                items.forEach { gif ->
                    val cell = FrameLayout(context).apply {
                        background = GradientDrawable().apply {
                            setColor(palette.keyBg)
                            cornerRadius = 14f * density
                        }
                        clipToOutline = true
                        layoutParams = GridLayout.LayoutParams().apply {
                            width = 0
                            height = (92 * density).toInt()
                            columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                            setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                        }
                        setOnClickListener { listener?.onSendGiphyGif(gif) }
                    }
                    val img = ImageView(context).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
                    }
                    val badge = TextView(context).apply {
                        text = "GIF"
                        setTextColor(0xFFFFFFFF.toInt())
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding((6 * density).toInt(), (2 * density).toInt(), (6 * density).toInt(), (2 * density).toInt())
                        background = GradientDrawable().apply {
                            setColor(0x99000000.toInt())
                            cornerRadius = 8f * density
                        }
                        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply {
                            setMargins(0, 0, (6 * density).toInt(), (6 * density).toInt())
                        }
                    }
                    cell.addView(img)
                    cell.addView(badge)
                    grid.addView(cell)

                    panelScope.launch {
                        val bmp = GiphyClient.loadThumbnail(gif.previewStillUrl)
                        if (bmp != null) img.setImageBitmap(bmp)
                    }
                }
                scroll.addView(grid)
                contentHost.addView(scroll)
            }.onFailure {
                loadingView.text = "Connect to the internet to browse live GIFs."
            }
        }
    }

    fun showFonts(newPalette: NoxThemePalette, activeTypingFontId: String) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()

        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        val grid = GridLayout(context).apply {
            columnCount = 2
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding((10 * density).toInt(), (8 * density).toInt(), (10 * density).toInt(), (8 * density).toInt())
        }

        StylishFontEngine.fonts.forEach { font ->
            val selected = font.id == activeTypingFontId
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
                background = makePillStateBg(
                    normal = if (selected) palette.actionKeyBg else palette.keyBg,
                    pressed = palette.keyPressedBg,
                    radiusDp = 20f
                )
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                }
                setOnClickListener {
                    listener?.onSelectTypingFont(font.id)
                    listener?.onSelectPanel(ToolPanelType.NONE)
                }
            }
            val fg = if (selected) palette.actionKeyText else palette.keyText
            card.addView(TextView(context).apply {
                text = font.name
                setTextColor(fg)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(context).apply {
                text = StylishFontEngine.transform("Hello 123", font.id)
                setTextColor(fg)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            grid.addView(card)
        }
        scroll.addView(grid)
        addView(scroll)
    }

    fun showClipboard(newPalette: NoxThemePalette, items: List<ClipboardItem>, enabled: Boolean) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = false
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
        if (enabled) {
            header.addView(TextView(context).apply {
                text = "↻ Sync"
                setTextColor(palette.actionKeyBg)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((8 * density).toInt(), 0, (8 * density).toInt(), 0)
                setOnClickListener { listener?.onRefreshClipboard() }
            })
        }
        if (items.isNotEmpty()) {
            header.addView(TextView(context).apply {
                text = "Clear"
                setTextColor(palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((8 * density).toInt(), 0, (4 * density).toInt(), 0)
                setOnClickListener { listener?.onClearClipboard() }
            })
        }
        root.addView(header)

        if (!enabled || items.isEmpty()) {
            root.addView(TextView(context).apply {
                text = if (!enabled) {
                    "Enable Clipboard History in Settings."
                } else {
                    "Copy any text, link, code or screenshot to see it here.\nTap ↻ Sync above to refresh system clipboard."
                }
                gravity = Gravity.CENTER
                setTextColor(palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            })
        } else {
            val scroll = ScrollView(context).apply {
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            }
            // Gboard-style 2-column clipboard rows (LinearLayout rows avoid GridLayout width=0 bugs)
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            }
            items.chunked(2).forEach { pair ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                }
                pair.forEach { clip ->
                    val typeBadge = when (clip.clipType) {
                        ClipItemType.URL -> "🔗 Link"
                        ClipItemType.CODE -> "🔢 Code"
                        ClipItemType.IMAGE -> "🖼️ Screenshot"
                        ClipItemType.TEXT -> "📋 Text"
                    }
                    val card = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding((11 * density).toInt(), (8 * density).toInt(), (10 * density).toInt(), (8 * density).toInt())
                        background = makePillStateBg(palette.keyBg, palette.keyPressedBg, 18f)
                        layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                        }
                        setOnClickListener {
                            if (clip.clipType == ClipItemType.IMAGE && clip.imageUri.isNotBlank()) {
                                listener?.onInsertImageUri(clip.imageUri)
                            } else {
                                listener?.onInsertText(clip.text)
                            }
                        }
                    }
                    card.addView(TextView(context).apply {
                        text = typeBadge
                        setTextColor(palette.actionKeyBg)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(0, 0, 0, (2 * density).toInt())
                    })
                    if (clip.clipType == ClipItemType.IMAGE && clip.imageUri.isNotBlank()) {
                        val thumb = ImageView(context).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (64 * density).toInt()).apply {
                                topMargin = (2 * density).toInt()
                                bottomMargin = (2 * density).toInt()
                            }
                            background = GradientDrawable().apply {
                                setColor(palette.functionalKeyBg)
                                cornerRadius = 10f * density
                            }
                            clipToOutline = true
                        }
                        val uriStr = clip.imageUri
                        panelScope.launch(Dispatchers.IO) {
                            val bmp = runCatching {
                                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                                    BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 4 })
                                }
                            }.getOrNull()
                            if (bmp != null) {
                                thumb.post { thumb.setImageBitmap(bmp) }
                            }
                        }
                        card.addView(thumb)
                    } else {
                        card.addView(TextView(context).apply {
                            text = clip.text
                            maxLines = 3
                            ellipsize = TextUtils.TruncateAt.END
                            setTextColor(palette.keyText)
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                        })
                    }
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
                    row.addView(card)
                }
                if (pair.size == 1) {
                    row.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                        }
                    })
                }
                container.addView(row)
            }
            scroll.addView(container)
            root.addView(scroll)
        }
        addView(root)
    }

    fun showTextEdit(newPalette: NoxThemePalette) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = false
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
        isShowingEmoji = false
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
        isShowingEmoji = false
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
