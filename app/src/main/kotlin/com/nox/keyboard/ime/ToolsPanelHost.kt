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
import android.os.Looper
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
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
import kotlinx.coroutines.CoroutineExceptionHandler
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
        fun onSendMySticker(path: String)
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
        fun onOpenEmojiSearch()
        fun onCursorMove(dx: Int, dy: Int, selecting: Boolean)
        fun onEditorCommand(cmd: String) // "select_all", "copy", "cut", "paste", "home", "end"
        fun onVoiceStart()
        fun onVoiceStop()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private val panelScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, t -> com.nox.keyboard.diag.NoxCrashReporter.recordNonFatal("Keyboard panel task", t) }
    )
    private var gifLoadJob: Job? = null
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private val recentPrefs = context.getSharedPreferences("nox_recent_emojis", Context.MODE_PRIVATE)
    private var selectedEmojiCategory = 1 // Default to Smileys (0 is Recent 🕒)

    private fun loadRecentEmojis(): List<String> {
        val raw = recentPrefs.getString("recent_list", "").orEmpty()
        if (raw.isBlank()) return listOf("😂", "❤️", "🔥", "👍", "🙏", "😍", "😊", "🇧🇩", "🎉", "😭", "🥰", "✨")
        return raw.split("\u001F").filter { it.isNotBlank() }
    }

    fun recordRecentEmojiPublic(emo: String) = recordRecentEmoji(emo)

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

    // ===== Butter-smooth page swiping (menu pages & emoji categories) — v1.0.15 =====
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val minFlingVelocity = 650f * density
    private var velocityTracker: VelocityTracker? = null
    private var dragOriginX = 0f
    private var isPageAnimating = false
    private var lastEmojiTabScrollX = 0

    private fun trackVelocity(ev: MotionEvent) {
        val vt = velocityTracker ?: VelocityTracker.obtain().also { velocityTracker = it }
        vt.addMovement(ev)
    }

    private fun recycleVelocity() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun swipeIndexInfo(): Pair<Int, Int> =
        if (isShowingMenu) menuPage to 2 else selectedEmojiCategory to emojiCategories.lastIndex

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!isShowingMenu && !isShowingEmoji) return super.onInterceptTouchEvent(ev)
        if (isPageAnimating) return true
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                recycleVelocity()
                trackVelocity(ev)
                swipeStartX = ev.x
                swipeStartY = ev.y
                isHorizontalSwiping = false
            }
            MotionEvent.ACTION_MOVE -> {
                trackVelocity(ev)
                val dx = abs(ev.x - swipeStartX)
                val dy = abs(ev.y - swipeStartY)
                if (dx > touchSlop && dx > dy * 1.15f) {
                    isHorizontalSwiping = true
                    // Start the drag exactly where the finger is now → no jump
                    dragOriginX = ev.x
                    swipeContentView?.setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isHorizontalSwiping = false
                recycleVelocity()
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isShowingMenu && !isShowingEmoji) return super.onTouchEvent(event)
        if (isPageAnimating) return true
        val content = swipeContentView
        val (curIndex, maxIndex) = swipeIndexInfo()

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                recycleVelocity()
                trackVelocity(event)
                swipeStartX = event.x
                swipeStartY = event.y
                dragOriginX = event.x
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                trackVelocity(event)
                if (!isHorizontalSwiping) {
                    if (abs(event.x - swipeStartX) <= touchSlop) return true
                    isHorizontalSwiping = true
                    dragOriginX = event.x
                    content?.setLayerType(View.LAYER_TYPE_HARDWARE, null)
                }
                val rawDx = event.x - dragOriginX
                val atEdge = (curIndex == 0 && rawDx > 0f) || (curIndex == maxIndex && rawDx < 0f)
                // Rubber-band resistance at the first/last page
                val visualDx = if (atEdge) rawDx / (1f + abs(rawDx) / (90f * density)) else rawDx
                content?.translationX = visualDx
                content?.alpha = 1f - (abs(visualDx) / width.coerceAtLeast(1)) * 0.25f
                return true
            }
            MotionEvent.ACTION_UP -> {
                trackVelocity(event)
                val vt = velocityTracker
                vt?.computeCurrentVelocity(1000)
                val vx = vt?.xVelocity ?: 0f
                recycleVelocity()

                val dx = event.x - dragOriginX
                val threshold = maxOf(36f * density, width * 0.16f)
                val wantsNext = dx < -threshold || (vx < -minFlingVelocity && dx < 0f)
                val wantsPrev = dx > threshold || (vx > minFlingVelocity && dx > 0f)
                val nextIndex = when {
                    isHorizontalSwiping && wantsNext && curIndex < maxIndex -> curIndex + 1
                    isHorizontalSwiping && wantsPrev && curIndex > 0 -> curIndex - 1
                    else -> curIndex
                }
                isHorizontalSwiping = false
                if (nextIndex != curIndex) {
                    val slideDir = if (nextIndex > curIndex) -1 else 1
                    slideOutThen(content, slideDir, vx) {
                        if (isShowingMenu) {
                            menuPage = nextIndex
                            showMenu(palette, currentActiveLayout, oneHandedActive, floatingActive, animateFromDir = slideDir)
                        } else if (isShowingEmoji) {
                            selectedEmojiCategory = nextIndex
                            showEmoji(palette, animateFromDir = slideDir)
                        }
                    }
                } else {
                    settleBack(content)
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                recycleVelocity()
                isHorizontalSwiping = false
                settleBack(content)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun settleBack(content: View?) {
        content ?: return
        content.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(230L)
            .setInterpolator(android.view.animation.OvershootInterpolator(0.9f))
            .withEndAction { content.setLayerType(View.LAYER_TYPE_NONE, null) }
            .start()
    }

    /** Finishes the swipe in the finger's direction (speed-matched), then shows the next page. */
    private fun slideOutThen(content: View?, slideDir: Int, velocityX: Float, then: () -> Unit) {
        if (content == null) {
            then()
            return
        }
        isPageAnimating = true
        val w = width.coerceAtLeast(1).toFloat()
        val target = slideDir * w * 0.55f
        val remaining = abs(target - content.translationX)
        val speed = maxOf(abs(velocityX), 2400f * density)
        val duration = ((remaining / speed) * 1000f).toLong().coerceIn(60L, 150L)
        content.animate()
            .translationX(target)
            .alpha(0.15f)
            .setDuration(duration)
            .setInterpolator(android.view.animation.AccelerateInterpolator(1.2f))
            .withEndAction {
                content.setLayerType(View.LAYER_TYPE_NONE, null)
                isPageAnimating = false
                if (isAttachedToWindow) runCatching(then)
            }
            .start()
        // Safety: never stay locked if the animation is interrupted
        postDelayed({ isPageAnimating = false }, duration + 400L)
    }

    /** Slides a freshly shown page in from the swipe side (hardware layer for 60fps). */
    private fun slideInPage(view: View, animateFromDir: Int) {
        if (animateFromDir == 0) return
        val w = (width.takeIf { it > 0 } ?: (320 * density).toInt()).toFloat()
        view.translationX = (if (animateFromDir < 0) 1f else -1f) * w * 0.42f
        view.alpha = 0.35f
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        view.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(240L)
            .setInterpolator(DecelerateInterpolator(2.2f))
            .withEndAction { view.setLayerType(View.LAYER_TYPE_NONE, null) }
            .start()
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
        slideInPage(grid, animateFromDir)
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
        tabBar.addView(TextView(context).apply {
            text = "🔍"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, (32 * density).toInt()).apply {
                marginEnd = (6 * density).toInt()
            }
            background = GradientDrawable().apply {
                setColor(palette.functionalKeyBg)
                cornerRadius = 16f * density
                setStroke((1f * density).toInt().coerceAtLeast(1), palette.actionKeyBg)
            }
            contentDescription = "Search emoji"
            setOnClickListener { listener?.onOpenEmojiSearch() }
        })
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
        val keepX = lastEmojiTabScrollX
        tabScroll.post {
            tabScroll.scrollTo(keepX, 0) // no jump back to the first tab
            val activeTabView = tabBar.getChildAt(selectedEmojiCategory + 1) // +1: search pill
            if (activeTabView != null) {
                val targetX = (activeTabView.left - (tabScroll.width - activeTabView.width) / 2).coerceAtLeast(0)
                tabScroll.smoothScrollTo(targetX, 0)
                lastEmojiTabScrollX = targetX
            }
        }
        root.addView(tabScroll)

        val cacheKey = "${palette.id}:${palette.keyText}:${palette.keyPressedBg}:${palette.hintText}"
        if (cacheKey != emojiCacheKey) {
            emojiPageCache.clear()
            emojiCacheKey = cacheKey
        }
        val category = selectedEmojiCategory
        val scroll: View = if (category == 0) {
            buildEmojiPage(0) // "Recent" changes all the time → never cached
        } else {
            emojiPageCache.getOrPut(category) { buildEmojiPage(category) }
        }
        (scroll.parent as? ViewGroup)?.removeView(scroll)
        scroll.animate().cancel()
        scroll.translationX = 0f
        scroll.alpha = 1f
        scroll.setLayerType(View.LAYER_TYPE_NONE, null)
        (scroll as? ScrollView)?.scrollTo(0, 0)
        swipeContentView = scroll
        slideInPage(scroll, animateFromDir)
        prefetchEmojiNeighbours(category)
        root.addView(scroll)
        root.addView(buildMediaBottomBar(ToolPanelType.EMOJI))
        addView(root)
    }

    // Built emoji pages are kept, so swiping back and forth never rebuilds hundreds of views.
    private val emojiPageCache = HashMap<Int, View>()
    private var emojiCacheKey = ""

    private fun prefetchEmojiNeighbours(category: Int) {
        val targets = listOf(category + 1, category - 1).filter { it in 1..emojiCategories.lastIndex && it !in emojiPageCache }
        if (targets.isEmpty()) return
        val keyAtSchedule = emojiCacheKey
        Looper.myQueue().addIdleHandler {
            if (isShowingEmoji && keyAtSchedule == emojiCacheKey) {
                targets.forEach { c ->
                    if (c !in emojiPageCache) runCatching { emojiPageCache[c] = buildEmojiPage(c) }
                }
            }
            false
        }
    }

    private fun buildEmojiPage(category: Int): View {
        // iOS-style category header + spacious vivid 3D living emoji grid
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val scrollBody = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        val catTitle = emojiCategoryTitles.getOrElse(category) { "EMOJI" }
        val items = if (category == 0) {
            loadRecentEmojis()
        } else {
            emojiCategories[category].second
        }
        scrollBody.addView(TextView(context).apply {
            text = "$catTitle  (${items.size})"
            setTextColor(palette.hintText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setPadding((12 * density).toInt(), (6 * density).toInt(), (12 * density).toInt(), (2 * density).toInt())
        })

        val isKaomoji = category == emojiCategories.lastIndex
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
        return scroll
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

    private var selectedStickerCategory = 0
    private val myStickerLabel = "আমার"

    fun showStickers(newPalette: NoxThemePalette) {
        palette = newPalette
        isShowingMenu = false
        isShowingEmoji = false
        setBackgroundColor(palette.keyboardBg)
        removeAllViews()
        val dp = { v: Float -> (v * density).toInt() }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        // Category chips
        val catScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(44f))
        }
        val catRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8f), dp(6f), dp(8f), dp(4f))
        }
        val myStickers = com.nox.keyboard.engine.MyStickerStore.list(context)
        val cats = (if (myStickers.isNotEmpty()) listOf(myStickerLabel) else emptyList()) + BanglaStickerEngine.categories
        if (selectedStickerCategory !in cats.indices) selectedStickerCategory = 0
        cats.forEachIndexed { idx, cat ->
            val selected = idx == selectedStickerCategory
            catRow.addView(TextView(context).apply {
                text = cat
                gravity = Gravity.CENTER
                setTextColor(if (selected) palette.actionKeyText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14f), 0, dp(14f), 0)
                background = makePillStateBg(
                    if (selected) palette.actionKeyBg else palette.functionalKeyBg,
                    palette.keyPressedBg,
                    16f
                )
                layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(32f)).apply {
                    marginEnd = dp(6f)
                }
                setOnClickListener {
                    selectedStickerCategory = idx
                    showStickers(palette)
                }
            })
        }
        catScroll.addView(catRow)
        root.addView(catScroll)

        // Sticker grid (4 per row) with real rendered sticker previews
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6f), dp(2f), dp(6f), dp(6f))
        }
        val previewPx = dp(84f).coerceIn(128, 256)
        val selectedName = cats[selectedStickerCategory]
        if (selectedName == myStickerLabel) {
            myStickers.chunked(4).forEach { chunk ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                }
                chunk.forEach { file ->
                    val cell = FrameLayout(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, dp(82f), 1f).apply {
                            setMargins(dp(3f), dp(3f), dp(3f), dp(3f))
                        }
                        background = makePillStateBg(palette.keyBg, palette.keyPressedBg, 18f)
                        setOnClickListener { listener?.onSendMySticker(file.absolutePath) }
                    }
                    val img = ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
                        layoutParams = FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
                    }
                    panelScope.launch(Dispatchers.IO) {
                        val bmp = runCatching<android.graphics.Bitmap?> {
                            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 })
                        }.getOrNull()
                        if (bmp != null) img.post { runCatching { img.setImageBitmap(bmp) } }
                    }
                    cell.addView(img)
                    row.addView(cell)
                }
                repeat(4 - chunk.size) {
                    row.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, dp(82f), 1f).apply {
                            setMargins(dp(3f), dp(3f), dp(3f), dp(3f))
                        }
                    })
                }
                container.addView(row)
            }
        }
        val items = if (selectedName == myStickerLabel) emptyList() else BanglaStickerEngine.stickersFor(selectedName)
        items.chunked(4).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            }
            chunk.forEach { item ->
                val cell = FrameLayout(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, dp(82f), 1f).apply {
                        setMargins(dp(3f), dp(3f), dp(3f), dp(3f))
                    }
                    background = makePillStateBg(palette.keyBg, palette.keyPressedBg, 18f)
                    setOnClickListener { listener?.onSendBanglaSticker(item) }
                }
                val img = ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setPadding(dp(4f), dp(4f), dp(4f), dp(6f))
                    layoutParams = FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
                    contentDescription = item.titleBn
                }
                val cached = BanglaStickerEngine.cachedPreview(item, previewPx)
                if (cached != null) {
                    img.setImageBitmap(cached)
                } else {
                    panelScope.launch(Dispatchers.Default) {
                        val bmp = runCatching { BanglaStickerEngine.preview(item, previewPx) }.getOrNull()
                        if (bmp != null) img.post { runCatching { img.setImageBitmap(bmp) } }
                    }
                }
                cell.addView(img)
                row.addView(cell)
            }
            repeat(4 - chunk.size) {
                row.addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, dp(82f), 1f).apply {
                        setMargins(dp(3f), dp(3f), dp(3f), dp(3f))
                    }
                })
            }
            container.addView(row)
        }
        scroll.addView(container)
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
        try {
            addView(buildClipboardPanel(items, enabled))
        } catch (t: Throwable) {
            com.nox.keyboard.diag.NoxCrashReporter.recordNonFatal("Clipboard panel", t)
            removeAllViews()
            addView(TextView(context).apply {
                text = "Clipboard is busy — tap the clipboard icon again"
                gravity = Gravity.CENTER
                setTextColor(palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            })
        }
    }

    private fun relativeTime(ms: Long): String {
        val diff = (System.currentTimeMillis() - ms).coerceAtLeast(0L)
        val min = diff / 60_000L
        return when {
            min < 1 -> "now"
            min < 60 -> "${min}m"
            min < 24 * 60 -> "${min / 60}h"
            else -> "${min / (24 * 60)}d"
        }
    }

    private fun headerChip(label: String, filled: Boolean, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(if (filled) palette.actionKeyText else palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
            background = makePillStateBg(
                if (filled) palette.actionKeyBg else palette.functionalKeyBg,
                palette.keyPressedBg,
                15f
            )
            layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, (30 * density).toInt()).apply {
                marginStart = (6 * density).toInt()
            }
            setOnClickListener { onClick() }
        }

    /** Decodes a small thumbnail safely (bounds first) so huge images never OOM or crash the IME. */
    private fun loadThumbInto(thumb: ImageView, uriStr: String) {
        val target = (160 * density).toInt().coerceAtLeast(96)
        panelScope.launch(Dispatchers.IO) {
            val bmp: android.graphics.Bitmap? = runCatching<android.graphics.Bitmap?> {
                val uri = Uri.parse(uriStr)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) {
                    sample *= 2
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }.getOrNull()
            if (bmp != null) {
                thumb.post { runCatching { thumb.setImageBitmap(bmp) } }
            }
        }
    }

    private fun buildClipboardPanel(items: List<ClipboardItem>, enabled: Boolean): View {
        val dp = { v: Float -> (v * density).toInt() }
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
        }

        // ---------- Header: title + count badge + Sync / Clear chips ----------
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(40f))
            setPadding(dp(4f), 0, dp(2f), 0)
        }
        header.addView(TextView(context).apply {
            text = if (enabled) "Clipboard" else "Clipboard off"
            setTextColor(palette.keyText)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
        })
        if (enabled && items.isNotEmpty()) {
            header.addView(TextView(context).apply {
                text = items.size.toString()
                gravity = Gravity.CENTER
                setTextColor(palette.actionKeyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = dp(22f)
                setPadding(dp(6f), 0, dp(6f), 0)
                background = GradientDrawable().apply {
                    setColor(palette.actionKeyBg)
                    cornerRadius = 11f * density
                }
                layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(20f)).apply {
                    marginStart = dp(8f)
                }
            })
        }
        header.addView(View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })
        if (enabled) {
            header.addView(headerChip("↻ Sync", filled = true) { listener?.onRefreshClipboard() })
        }
        if (items.any { !it.pinned }) {
            header.addView(headerChip("Clear", filled = false) { listener?.onClearClipboard() })
        }
        root.addView(header)

        if (!enabled || items.isEmpty()) {
            root.addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
                addView(TextView(context).apply {
                    text = "📋"
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
                })
                addView(TextView(context).apply {
                    text = if (!enabled) "Turn on Clipboard History in Nox Settings" else "Nothing copied yet"
                    gravity = Gravity.CENTER
                    setTextColor(palette.keyText)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setPadding(0, dp(6f), 0, dp(2f))
                })
                addView(TextView(context).apply {
                    text = if (!enabled) "" else "Copy any text, link or code — it appears here\nand as a 1-tap paste chip in the suggestion bar."
                    gravity = Gravity.CENTER
                    setTextColor(palette.hintText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                })
            })
            return root
        }

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
        }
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
                val isImage = clip.clipType == ClipItemType.IMAGE && clip.imageUri.isNotBlank()
                val typeBadge = when (clip.clipType) {
                    ClipItemType.URL -> "🔗 LINK"
                    ClipItemType.CODE -> "🔢 CODE"
                    ClipItemType.IMAGE -> "🖼️ IMAGE"
                    ClipItemType.TEXT -> "TEXT"
                }
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(11f), dp(8f), dp(8f), dp(6f))
                    background = makePillStateBg(palette.keyBg, palette.keyPressedBg, 16f)
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(dp(4f), dp(4f), dp(4f), dp(4f))
                    }
                    setOnClickListener {
                        if (isImage) listener?.onInsertImageUri(clip.imageUri) else listener?.onInsertText(clip.text)
                    }
                }

                // Top line: type badge • time • pin
                val top = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                top.addView(TextView(context).apply {
                    text = typeBadge
                    setTextColor(palette.actionKeyBg)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    letterSpacing = 0.06f
                })
                top.addView(TextView(context).apply {
                    text = "  •  ${relativeTime(clip.createdAt)}"
                    setTextColor(palette.hintText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                })
                top.addView(TextView(context).apply {
                    text = if (clip.pinned) "📌" else "☆"
                    setTextColor(if (clip.pinned) palette.actionKeyBg else palette.hintText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setPadding(dp(6f), 0, dp(4f), 0)
                    setOnClickListener { listener?.onToggleClipboardPin(clip.id) }
                })
                card.addView(top)

                if (isImage) {
                    val thumb = ImageView(context).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(64f)).apply {
                            topMargin = dp(5f)
                            bottomMargin = dp(2f)
                        }
                        background = GradientDrawable().apply {
                            setColor(palette.functionalKeyBg)
                            cornerRadius = 10f * density
                        }
                        clipToOutline = true
                    }
                    loadThumbInto(thumb, clip.imageUri)
                    card.addView(thumb)
                } else {
                    card.addView(TextView(context).apply {
                        // Only the first part is drawn — keeps layout fast for huge clips
                        text = clip.text.take(400)
                        maxLines = 3
                        ellipsize = TextUtils.TruncateAt.END
                        setTextColor(palette.keyText)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setPadding(0, dp(4f), 0, dp(2f))
                        layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                    })
                }

                card.addView(TextView(context).apply {
                    text = "Delete"
                    gravity = Gravity.END
                    setTextColor(palette.hintText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    setPadding(dp(6f), dp(3f), dp(2f), dp(2f))
                    layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                    setOnClickListener { listener?.onDeleteClipboardItem(clip.id) }
                })
                row.addView(card)
            }
            if (pair.size == 1) {
                row.addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(dp(4f), dp(4f), dp(4f), dp(4f))
                    }
                })
            }
            container.addView(row)
        }
        scroll.addView(container)
        root.addView(scroll)
        return root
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
