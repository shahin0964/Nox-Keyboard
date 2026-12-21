package com.nox.keyboard.ime

import android.Manifest
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioAttributes
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.text.HtmlCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.nox.keyboard.data.ClipItemType
import com.nox.keyboard.data.ClipboardItem
import com.nox.keyboard.data.ClipboardStore
import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette
import com.nox.keyboard.data.UserDictionaryStore
import com.nox.keyboard.engine.AvroPhoneticEngine
import com.nox.keyboard.engine.BanglaStickerEngine
import com.nox.keyboard.engine.BanglaStickerItem
import com.nox.keyboard.engine.BengaliLayouts
import com.nox.keyboard.engine.ContactsSuggestionProvider
import com.nox.keyboard.engine.GifItem
import com.nox.keyboard.engine.GiphyClient
import com.nox.keyboard.engine.GlideTypingEngine
import com.nox.keyboard.engine.NoxSoundEngine
import com.nox.keyboard.engine.ScreenshotHelper
import com.nox.keyboard.engine.StylishFontEngine
import com.nox.keyboard.engine.SuggestionEngine
import com.nox.keyboard.engine.TranslateEngine
import com.nox.keyboard.ui.MainActivity
import com.nox.keyboard.ui.VoicePermissionActivity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class NoxInputMethodService : InputMethodService(),
    NoxCanvasKeyboardView.Listener,
    TopStripView.Listener,
    ToolsPanelHost.Listener,
    TranslateBarView.Listener,
    EmojiSearchBarView.Listener {

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, t -> com.nox.keyboard.diag.NoxCrashReporter.recordNonFatal("Keyboard background task", t) }
    )

    private companion object {
        const val CLIP_PILL_WINDOW_MS = 15 * 60_000L
    }

    private lateinit var prefsRepo: NoxPreferencesRepository
    private lateinit var userDictStore: UserDictionaryStore
    private lateinit var clipboardStore: ClipboardStore
    private lateinit var suggestionEngine: SuggestionEngine

    private var rootContainer: LinearLayout? = null
    private var oneHandRow: LinearLayout? = null
    private var oneHandSideDock: LinearLayout? = null
    private var keyboardColumn: LinearLayout? = null
    private var resizeTopBar: LinearLayout? = null
    private var resizeLabelView: TextView? = null
    private var floatingHandleBar: LinearLayout? = null
    private var topStrip: TopStripView? = null
    private var translateBar: TranslateBarView? = null
    private var keyboardView: NoxCanvasKeyboardView? = null
    private var panelHost: ToolsPanelHost? = null

    private var isTranslateMode: Boolean = false
    private var emojiSearchBar: EmojiSearchBarView? = null
    private var isEmojiSearchMode: Boolean = false
    private val emojiSearchQuery = StringBuilder()
    private val translateBuffer = StringBuilder()
    private var lastTranslatedOutput: String = ""
    private var translateJob: Job? = null

    private var settings: NoxSettings = NoxSettings()
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private var customBgBitmap: Bitmap? = null
    private var lastLoadedPhotoUri: String = ""

    private var activeLayout: KeyboardLayoutId = KeyboardLayoutId.ENGLISH
    private var shifted: Boolean = false
    private var capsLocked: Boolean = false
    private var lastShiftTapMs: Long = 0L
    private var lastSpaceTapMs: Long = 0L
    private var symbolPage: Int = 0 // 0=alpha, 1=?123, 2==\<, 3=numpad, 4=thumb numpad (1234 key)
    private var activePanel: ToolPanelType = ToolPanelType.NONE
    private var openedPanelFromMenu: Boolean = false

    private var isSensitiveField: Boolean = false

    // ===== v1.2.0 =====
    /** Incognito: from the menu / settings, or when the app asks for no learning (e.g. private tabs). */
    private var incognitoNow: Boolean = false
    /** Last automatic correction (original → corrected) so Backspace can undo it, Gboard style. */
    private var lastAutoCorrect: Pair<String, String>? = null
    /** Suggestion-bar chips that do something special when tapped (keyed by the chip text). */
    private val specialSuggestions = HashMap<String, () -> Unit>()
    /** What the search bar is searching: 0 = emoji, 1 = GIF, 2 = sticker. */
    private var mediaSearchTarget: Int = 0
    private var tts: android.speech.tts.TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var editorActionLabel: String = "↵"
    private var currentImeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED
    private var oneHandedMode: Boolean = false
    private var oneHandedRightSide: Boolean = true
    private var floatingMode: Boolean = false
    private var resizeMode: Boolean = false
    private var floatOffsetX: Float = 0f
    private var floatOffsetY: Float = 0f

    // Composing state (Avro phonetic raw Latin buffer OR direct word buffer)
    private val composingRaw = StringBuilder()
    private var lastCommittedWord: String = ""
    // Jatiyo smart pre-kar buffer (e.g. pressing ি before consonant)
    private var pendingPreKar: String? = null

    private var clipboardManager: ClipboardManager? = null
    private var clipboardListenerRegistered: Boolean = false
    private var clipboardSyncJob: Job? = null
    private var lastSeenClipSignature: String = ""
    private var dismissedClipSignature: String = ""
    private var lastClipCapturedAtMs: Long = 0L
    private var lastCapturedClipItem: ClipboardItem? = null
    private var contactsLoadedForEnabled: Boolean = false

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        syncSystemClipboard(showPillIfNew = true)
    }

    private fun getClipboardMgr(): ClipboardManager? {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (cm != null) clipboardManager = cm
        return clipboardManager
    }

    private fun ensureClipboardListenerAttached() {
        val cm = getClipboardMgr() ?: return
        if (!clipboardListenerRegistered) {
            runCatching {
                cm.addPrimaryClipChangedListener(clipboardListener)
                clipboardListenerRegistered = true
            }
        }
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var isVoiceListening: Boolean = false
    private var cachedVibrator: Vibrator? = null
    private var lastVibrateAtMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        prefsRepo = NoxPreferencesRepository(this)
        userDictStore = UserDictionaryStore.get(this)
        clipboardStore = ClipboardStore.get(this)
        com.nox.keyboard.engine.BanglishLearner.init(this)
        suggestionEngine = SuggestionEngine(userDictStore)
        cachedVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ensureClipboardListenerAttached()

        serviceScope.launch {
            prefsRepo.settingsFlow.collectLatest { updated ->
                settings = updated
                val editorNoLearn = currentInputEditorInfo?.let {
                    (it.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
                } == true
                incognitoNow = updated.incognito || editorNoLearn
                suggestionEngine.emojiSuggestionsEnabled = updated.emojiSuggestions
                suggestionEngine.shortcutsEnabled = updated.shortcutsEnabled
                val enabled = updated.enabledLayouts()
                activeLayout = if (updated.activeLayout in enabled) updated.activeLayout else enabled.first()
                palette = NoxThemeCatalog.resolve(this@NoxInputMethodService, updated)
                loadCustomPhotoIfNeeded(updated.customPhotoUri)
                if (updated.suggestContacts && ContactsSuggestionProvider.hasContactsPermission(this@NoxInputMethodService)) {
                    if (!contactsLoadedForEnabled) {
                        contactsLoadedForEnabled = true
                        serviceScope.launch {
                            val names = withContext(Dispatchers.IO) {
                                ContactsSuggestionProvider.loadContactNames(this@NoxInputMethodService)
                            }
                            suggestionEngine.setContactNames(names)
                        }
                    }
                } else {
                    contactsLoadedForEnabled = false
                    suggestionEngine.setContactNames(emptyList())
                }
                refreshKeyboardUi()
            }
        }
    }

    override fun onDestroy() {
        runCatching { tts?.shutdown() }
        tts = null
        runCatching { com.nox.keyboard.data.TypingStatsStore.flush(this) }
        clipboardSyncJob?.cancel()
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipboardListener) }
        clipboardListenerRegistered = false
        stopVoiceRecognition()
        keyboardView?.dismissPopups()
        customBgBitmap?.recycle()
        customBgBitmap = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        window?.window?.setGravity(Gravity.BOTTOM)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        val density = resources.displayMetrics.density

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val sideDock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                (64 * density).toInt(),
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val kbCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val rBar = buildResizeTopBar(density)
        val strip = TopStripView(this).apply {
            listener = this@NoxInputMethodService
        }
        val tBar = TranslateBarView(this).apply {
            listener = this@NoxInputMethodService
            visibility = View.GONE
        }
        val eBar = EmojiSearchBarView(this).apply {
            listener = this@NoxInputMethodService
            visibility = View.GONE
        }
        val kb = NoxCanvasKeyboardView(this).apply {
            listener = this@NoxInputMethodService
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val host = ToolsPanelHost(this).apply {
            listener = this@NoxInputMethodService
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                kb.getCalculatedHeightPx()
            )
        }
        val fBar = buildFloatingHandleBar(density)

        kbCol.addView(rBar)
        kbCol.addView(strip)
        kbCol.addView(tBar)
        kbCol.addView(eBar)
        kbCol.addView(kb)
        kbCol.addView(host)
        kbCol.addView(fBar)

        row.addView(sideDock)
        row.addView(kbCol)
        root.addView(row)

        val extraClearancePx = (16f * density).toInt() // ~2 suta clearance above system navigation bar
        val fallbackNavBarPx = getSystemNavBarHeightPx()
        root.setPadding(0, 0, 0, fallbackNavBarPx + extraClearancePx)

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val sysBars = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val navBottom = if (sysBars.bottom > 0) sysBars.bottom else getSystemNavBarHeightPx()
            v.setPadding(0, 0, 0, navBottom + extraClearancePx)
            insets
        }
        ViewCompat.requestApplyInsets(root)

        rootContainer = root
        root.viewTreeObserver.addOnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) {
                ensureClipboardListenerAttached()
                syncSystemClipboard(showPillIfNew = true)
            }
        }
        oneHandRow = row
        oneHandSideDock = sideDock
        keyboardColumn = kbCol
        resizeTopBar = rBar
        floatingHandleBar = fBar
        topStrip = strip
        translateBar = tBar
        emojiSearchBar = eBar
        keyboardView = kb
        panelHost = host

        palette = NoxThemeCatalog.resolve(this, settings)
        rebuildOneHandSideDock()
        applyKeyboardLayoutMode()
        refreshKeyboardUi()
        return root
    }

    private fun buildResizeTopBar(density: Float): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (42 * density).toInt())
        }

        val resetBtn = TextView(this).apply {
            text = "Reset"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((12 * density).toInt(), (5 * density).toInt(), (12 * density).toInt(), (5 * density).toInt())
            setOnClickListener {
                onKeyFeedback(true)
                settings = settings.copy(heightScalePercent = 100)
                resizeLabelView?.text = "══ Drag ↕ 100% ══"
                refreshKeyboardUi()
                keyboardView?.requestLayout()
                serviceScope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.HEIGHT_SCALE, 100) }
            }
        }

        val dragHandle = TextView(this).apply {
            text = "══ Drag ↕ ${settings.heightScalePercent}% ══"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            var dragStartY = 0f
            var startScale = 100
            setOnTouchListener { _, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        dragStartY = ev.rawY
                        startScale = settings.heightScalePercent
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dyDp = (dragStartY - ev.rawY) / density
                        val nextScale = (startScale + (dyDp * 0.45f).toInt()).coerceIn(80, 135)
                        if (nextScale != settings.heightScalePercent) {
                            settings = settings.copy(heightScalePercent = nextScale)
                            text = "══ Drag ↕ $nextScale% ══"
                            refreshKeyboardUi()
                            keyboardView?.requestLayout()
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        val finalScale = settings.heightScalePercent
                        serviceScope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.HEIGHT_SCALE, finalScale) }
                        true
                    }
                    else -> false
                }
            }
        }
        resizeLabelView = dragHandle

        val doneBtn = TextView(this).apply {
            text = "✓ Done"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((14 * density).toInt(), (5 * density).toInt(), (14 * density).toInt(), (5 * density).toInt())
            setOnClickListener {
                onKeyFeedback(true)
                resizeMode = false
                applyKeyboardLayoutMode()
            }
        }

        bar.addView(resetBtn)
        bar.addView(dragHandle)
        bar.addView(doneBtn)
        return bar
    }

    private fun buildFloatingHandleBar(density: Float): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding((12 * density).toInt(), (4 * density).toInt(), (12 * density).toInt(), (6 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (36 * density).toInt())
        }

        val dragZone = TextView(this).apply {
            text = "━━━━━━"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            var startRawX = 0f
            var startRawY = 0f
            var initX = 0f
            var initY = 0f
            setOnTouchListener { _, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startRawX = ev.rawX
                        startRawY = ev.rawY
                        initX = floatOffsetX
                        initY = floatOffsetY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val maxDx = (resources.displayMetrics.widthPixels * 0.08f)
                        val maxUp = (140f * density)
                        floatOffsetX = (initX + (ev.rawX - startRawX)).coerceIn(-maxDx, maxDx)
                        floatOffsetY = (initY + (ev.rawY - startRawY)).coerceIn(-maxUp, 0f)
                        keyboardColumn?.translationX = floatOffsetX
                        keyboardColumn?.translationY = floatOffsetY
                        true
                    }
                    else -> false
                }
            }
        }

        val dockBtn = TextView(this).apply {
            text = "Dock"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((12 * density).toInt(), (4 * density).toInt(), (12 * density).toInt(), (4 * density).toInt())
            setOnClickListener {
                onKeyFeedback(true)
                floatingMode = false
                floatOffsetX = 0f
                floatOffsetY = 0f
                applyKeyboardLayoutMode()
            }
        }

        bar.addView(dragZone)
        bar.addView(dockBtn)
        return bar
    }

    private fun rebuildOneHandSideDock() {
        val dock = oneHandSideDock ?: return
        val density = resources.displayMetrics.density
        dock.removeAllViews()

        fun makeDockCircle(icon: String, onClick: () -> Unit): TextView {
            val sz = (42 * density).toInt()
            return TextView(this).apply {
                text = icon
                gravity = Gravity.CENTER
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(palette.functionalKeyBg)
                }
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                    topMargin = (8 * density).toInt()
                    bottomMargin = (8 * density).toInt()
                }
                setOnClickListener {
                    onKeyFeedback(true)
                    onClick()
                }
            }
        }

        // 1. Flip left <-> right side
        dock.addView(makeDockCircle(if (oneHandedRightSide) "◀" else "▶") {
            oneHandedRightSide = !oneHandedRightSide
            applyKeyboardLayoutMode()
        })
        // 2. Expand back to full width
        dock.addView(makeDockCircle("⤢") {
            oneHandedMode = false
            applyKeyboardLayoutMode()
        })
        // 3. Open interactive Resize
        dock.addView(makeDockCircle("⇕") {
            resizeMode = !resizeMode
            applyKeyboardLayoutMode()
        })
    }

    private fun getSystemNavBarHeightPx(): Int {
        val resId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else (24f * resources.displayMetrics.density).toInt()
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val root = rootContainer ?: return
        val decorHeight = window?.window?.decorView?.height ?: return
        val rootHeight = root.height
        if (decorHeight > 0 && rootHeight > 0) {
            val top = (decorHeight - rootHeight).coerceAtLeast(0)
            outInsets.contentTopInsets = top
            outInsets.visibleTopInsets = top
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_CONTENT
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!restarting) {
            lastCommittedWord = ""
        }
        ensureClipboardListenerAttached()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        window?.window?.setGravity(Gravity.BOTTOM)
        composingRaw.clear()
        pendingPreKar = null
        if (!restarting) {
            lastCommittedWord = ""
        }
        activePanel = ToolPanelType.NONE
        ensureClipboardListenerAttached()

        val inputType = info?.inputType ?: InputType.TYPE_CLASS_TEXT
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val noLearnFlag = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        val wasIncognito = incognitoNow
        incognitoNow = settings.incognito || noLearnFlag
        lastAutoCorrect = null
        if (incognitoNow && !wasIncognito) {
            rootContainer?.post { topStrip?.showStatusPill("🕶 Incognito — nothing is learned or saved") }
        }

        isSensitiveField = when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }

        symbolPage = when (inputClass) {
            InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE -> 3
            else -> 0
        }

        currentImeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        editorActionLabel = when (currentImeAction) {
            EditorInfo.IME_ACTION_SEARCH -> "🔍"
            EditorInfo.IME_ACTION_SEND -> "➤"
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_DONE -> "Done"
            else -> "↵"
        }

        capsLocked = false
        shifted = shouldAutoCapitalize()
        if (isSensitiveField || !settings.clipboardEnabled) {
            topStrip?.clearClipboardSuggestion()
        }
        refreshKeyboardUi()
        updateSuggestions()

        // Multi-stage clipboard & screenshot sync across Android 7-15 & OEM window focus delays
        scheduleClipboardSync(showPillIfNew = true)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        ensureClipboardListenerAttached()
        syncSystemClipboard(showPillIfNew = true)
    }

    private fun scheduleClipboardSync(showPillIfNew: Boolean) {
        clipboardSyncJob?.cancel()
        val capturedNow = syncSystemClipboard(showPillIfNew = showPillIfNew)
        rootContainer?.post { syncSystemClipboard(showPillIfNew = showPillIfNew) }
        clipboardSyncJob = serviceScope.launch {
            val delays = if (capturedNow) longArrayOf(650L) else longArrayOf(140L, 420L, 950L)
            for (ms in delays) {
                delay(ms)
                syncSystemClipboard(showPillIfNew = showPillIfNew)
            }
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // Prevent typing mismatch when user taps a different cursor position outside composing text
        if (composingRaw.isNotEmpty() && (newSelStart != candidatesEnd || newSelEnd != candidatesEnd)) {
            composingRaw.clear()
            pendingPreKar = null
            currentInputConnection?.finishComposingText()
            updateSuggestions()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        if (isTranslateMode) {
            closeTranslateMode(commit = true)
        }
        if (isEmojiSearchMode) {
            closeEmojiSearch(backToEmojiPanel = false)
        }
        commitComposingIfNeeded(learn = false)
        keyboardView?.dismissPopups()
        stopVoiceRecognition()
        activePanel = ToolPanelType.NONE
        runCatching { com.nox.keyboard.data.TypingStatsStore.flush(this) }
        super.onFinishInputView(finishingInput)
    }

    // ==================== NoxCanvasKeyboardView.Listener ====================

    override fun onKeyOutput(text: String) {
        lastAutoCorrect = null
        if (!isEmojiSearchMode && !isTranslateMode && canCountStats()) {
            com.nox.keyboard.data.TypingStatsStore.onChar(this)
        }
        if (isEmojiSearchMode) {
            emojiSearchQuery.append(text)
            refreshEmojiSearch()
            return
        }
        if (isTranslateMode) {
            handleTranslateKeyOutput(text)
            return
        }
        val ic = currentInputConnection ?: return

        // Handle Jatiyo smart pre-kar reordering (ি, ে, ৈ typed before consonant)
        if (symbolPage == 0 && activeLayout == KeyboardLayoutId.BN_JATIYO) {
            if (text in BengaliLayouts.PRE_KARS && pendingPreKar == null) {
                pendingPreKar = text
                ic.setComposingText(text, 1)
                return
            } else if (pendingPreKar != null) {
                val kar = pendingPreKar!!
                pendingPreKar = null
                ic.commitText(text + kar, 1)
                composingRaw.append(text).append(kar)
                updateSuggestions()
                return
            }
        }

        val isWordChar = text.length == 1 && (text[0].isLetter() || text[0] in '\u0980'..'\u09FF')

        // Stylish Unicode Font mode (English letters/digits)
        if (activeLayout == KeyboardLayoutId.ENGLISH && !isSensitiveField && settings.typingFontId != "normal") {
            val styled = StylishFontEngine.transform(text, settings.typingFontId)
            commitComposingIfNeeded(learn = false)
            ic.commitText(styled, 1)
            if (shifted && !capsLocked) {
                shifted = false
                refreshKeyboardUi()
            }
            updateSuggestions()
            return
        }

        if (symbolPage == 0 && activeLayout == KeyboardLayoutId.BN_AVRO && (isWordChar || text in listOf("`", "^", ":"))) {
            composingRaw.append(text)
            val preview = AvroPhoneticEngine.transliterate(composingRaw.toString())
            ic.setComposingText(preview, 1)
            if (shifted && !capsLocked) {
                shifted = false
                refreshKeyboardUi()
            }
            updateSuggestions()
            return
        }

        if (symbolPage == 0 && isWordChar && !isSensitiveField && settings.showSuggestions) {
            composingRaw.append(text)
            ic.setComposingText(composingRaw.toString(), 1)
            if (shifted && !capsLocked) {
                shifted = false
                refreshKeyboardUi()
            }
            updateSuggestions()
            return
        }

        // Punctuation or direct character
        commitComposingIfNeeded(learn = true)
        ic.commitText(text, 1)
        if (shifted && !capsLocked) {
            shifted = false
            refreshKeyboardUi()
        }
        if (text == "." || text == "।" || text == "!" || text == "?") {
            shifted = shouldAutoCapitalize()
            refreshKeyboardUi()
        }
        updateSuggestions()
    }

    override fun onGlideWord(visitedLetters: String) {
        if (isTranslateMode || isEmojiSearchMode || activeLayout != KeyboardLayoutId.ENGLISH) {
            return
        }
        val ic = currentInputConnection ?: return
        val userWords = userDictStore.getAllWords().map { it.word }
        val candidates = GlideTypingEngine.matchCandidates(visitedLetters, userWords, limit = 4)
        val best = candidates.firstOrNull() ?: return
        val formatted = when {
            capsLocked -> best.uppercase()
            shifted -> best.replaceFirstChar { it.uppercase() }
            else -> best
        }
        commitComposingIfNeeded(learn = false)
        ic.commitText("$formatted ", 1)
        lastCommittedWord = formatted
        if (canLearn()) {
            userDictStore.learnWord(formatted)
        }
        if (canCountStats()) com.nox.keyboard.data.TypingStatsStore.onWord(this)
        if (shifted && !capsLocked) shifted = false
        refreshKeyboardUi()
        if (candidates.size > 1 && settings.showSuggestions && !isSensitiveField) {
            topStrip?.showSuggestions(candidates.drop(1))
        } else {
            updateSuggestions()
        }
    }

    override fun onAction(action: KeyAction) {
        val ic = currentInputConnection ?: return
        when (action) {
            KeyAction.SHIFT -> {
                val now = System.currentTimeMillis()
                if (shifted && !capsLocked && (now - lastShiftTapMs) < 350L) {
                    capsLocked = true
                    shifted = true
                } else if (capsLocked) {
                    capsLocked = false
                    shifted = false
                } else {
                    shifted = !shifted
                }
                lastShiftTapMs = now
                refreshKeyboardUi()
            }

            KeyAction.BACKSPACE -> {
                if (isEmojiSearchMode) {
                    if (emojiSearchQuery.isNotEmpty()) emojiSearchQuery.setLength(emojiSearchQuery.length - 1)
                    refreshEmojiSearch()
                    return
                }
                if (isTranslateMode) {
                    handleTranslateBackspace()
                    return
                }
                lastAutoCorrect?.let { (original, fixed) ->
                    lastAutoCorrect = null
                    val before = runCatching { ic.getTextBeforeCursor(fixed.length + 1, 0)?.toString() }.getOrNull().orEmpty()
                    if (composingRaw.isEmpty() && before == "$fixed ") {
                        // Undo the auto-correction: "don't " → "dont"
                        ic.deleteSurroundingText(fixed.length + 1, 0)
                        ic.commitText(original, 1)
                        updateSuggestions()
                        return
                    }
                }
                if (pendingPreKar != null) {
                    pendingPreKar = null
                    ic.setComposingText("", 1)
                    return
                }
                if (composingRaw.isNotEmpty()) {
                    composingRaw.deleteCharAt(composingRaw.length - 1)
                    if (composingRaw.isEmpty()) {
                        ic.commitText("", 1)
                    } else {
                        val display = if (activeLayout == KeyboardLayoutId.BN_AVRO) {
                            AvroPhoneticEngine.transliterate(composingRaw.toString())
                        } else {
                            composingRaw.toString()
                        }
                        ic.setComposingText(display, 1)
                    }
                    updateSuggestions()
                    return
                }
                val selected = ic.getSelectedText(0)
                if (!selected.isNullOrEmpty()) {
                    ic.commitText("", 1)
                } else {
                    ic.deleteSurroundingText(1, 0)
                }
                updateSuggestions()
            }

            KeyAction.SPACE -> {
                if (isEmojiSearchMode) {
                    emojiSearchQuery.append(' ')
                    refreshEmojiSearch()
                    return
                }
                if (isTranslateMode) {
                    handleTranslateSpace()
                    return
                }
                val now = System.currentTimeMillis()
                val hadComposing = composingRaw.isNotEmpty()
                commitComposingIfNeeded(learn = true)

                if (!hadComposing && settings.doubleSpacePeriod && (now - lastSpaceTapMs) < 320L) {
                    val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                    if (before.endsWith(" ") && before.length >= 2 && !before[before.length - 2].isWhitespace()) {
                        ic.deleteSurroundingText(1, 0)
                        val period = if (activeLayout.isBengali) "। " else ". "
                        ic.commitText(period, 1)
                        lastSpaceTapMs = 0L
                        shifted = shouldAutoCapitalize()
                        refreshKeyboardUi()
                        updateSuggestions()
                        return
                    }
                }
                ic.commitText(" ", 1)
                lastSpaceTapMs = now
                if (symbolPage in 1..2) {
                    symbolPage = 0
                }
                shifted = shouldAutoCapitalize()
                refreshKeyboardUi()
                updateSuggestions()
            }

            KeyAction.ENTER -> {
                if (isEmojiSearchMode) {
                    if (mediaSearchTarget != 0) {
                        runMediaSearch(emojiSearchQuery.toString())
                        return
                    }
                    // Enter = send the top result
                    com.nox.keyboard.engine.EmojiSearchEngine.search(emojiSearchQuery.toString(), 1)
                        .firstOrNull()?.let { onEmojiSearchPick(it) }
                    return
                }
                if (isTranslateMode) {
                    onTranslateCommitNow()
                    return
                }
                commitComposingIfNeeded(learn = true)
                val handled = when (currentImeAction) {
                    EditorInfo.IME_ACTION_SEARCH,
                    EditorInfo.IME_ACTION_SEND,
                    EditorInfo.IME_ACTION_GO,
                    EditorInfo.IME_ACTION_NEXT,
                    EditorInfo.IME_ACTION_DONE -> ic.performEditorAction(currentImeAction)
                    else -> false
                }
                if (!handled) {
                    ic.commitText("\n", 1)
                }
                shifted = shouldAutoCapitalize()
                refreshKeyboardUi()
                updateSuggestions()
            }

            KeyAction.SYMBOLS -> {
                commitComposingIfNeeded(learn = true)
                symbolPage = 1
                refreshKeyboardUi()
            }

            KeyAction.SYMBOLS_MORE -> {
                symbolPage = 2
                refreshKeyboardUi()
            }

            KeyAction.ALPHA -> {
                symbolPage = 0
                refreshKeyboardUi()
            }

            KeyAction.NUMPAD -> {
                commitComposingIfNeeded(learn = true)
                symbolPage = 4
                refreshKeyboardUi()
            }

            KeyAction.CURSOR_LEFT, KeyAction.CURSOR_RIGHT, KeyAction.CURSOR_UP, KeyAction.CURSOR_DOWN,
            KeyAction.CURSOR_HOME, KeyAction.CURSOR_END -> {
                commitComposingIfNeeded(learn = true)
                val code = when (action) {
                    KeyAction.CURSOR_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
                    KeyAction.CURSOR_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
                    KeyAction.CURSOR_UP -> KeyEvent.KEYCODE_DPAD_UP
                    KeyAction.CURSOR_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
                    KeyAction.CURSOR_HOME -> KeyEvent.KEYCODE_MOVE_HOME
                    else -> KeyEvent.KEYCODE_MOVE_END
                }
                sendDownUpKeyEvents(code)
                updateSuggestions()
            }

            KeyAction.SWITCH_LANGUAGE -> {
                cycleLanguage(1)
            }

            KeyAction.CHARACTER -> Unit
        }
    }

    override fun onSpaceSwipe(direction: Int) {
        cycleLanguage(direction)
    }

    override fun onCursorStep(delta: Int) {
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    override fun onBackspaceSwipeWord() {
        val ic = currentInputConnection ?: return
        if (composingRaw.isNotEmpty()) {
            composingRaw.clear()
            ic.commitText("", 1)
            updateSuggestions()
            return
        }
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var deleteCount = 0
        var idx = before.length - 1
        while (idx >= 0 && before[idx].isWhitespace()) {
            deleteCount++
            idx--
        }
        while (idx >= 0 && !before[idx].isWhitespace()) {
            deleteCount++
            idx--
        }
        if (deleteCount > 0) {
            ic.deleteSurroundingText(deleteCount, 0)
        }
    }

    override fun onKeyFeedback(isFunctional: Boolean) {
        if (settings.vibrationEnabled && settings.vibrationMs > 0) {
            performHaptic(settings.vibrationMs.toLong())
        }
        if (settings.soundEnabled) {
            if (settings.soundPack != "system") {
                NoxSoundEngine.play(settings.soundPack, settings.soundVolumePercent, isFunctional)
            } else {
                val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val fx = if (isFunctional) AudioManager.FX_KEYPRESS_DELETE else AudioManager.FX_KEYPRESS_STANDARD
                val vol = (settings.soundVolumePercent.coerceIn(5, 100) / 100f)
                am?.playSoundEffect(fx, vol)
            }
        }
    }

    override fun onLongPressEmojiKey() {
        openPanel(ToolPanelType.EMOJI)
    }

    // ==================== TopStripView.Listener ====================

    override fun onSuggestionClicked(word: String) {
        val ic = currentInputConnection ?: return
        specialSuggestions[word]?.let { action ->
            runCatching { action() }
            lastAutoCorrect = null
            shifted = shouldAutoCapitalize()
            refreshKeyboardUi()
            updateSuggestions()
            return
        }
        lastAutoCorrect = null
        // Banglish learning: remember the Bangla word picked for this Avro spelling
        if (activeLayout == KeyboardLayoutId.BN_AVRO && composingRaw.isNotEmpty() && canLearn()) {
            val raw = composingRaw.toString()
            if (word != AvroPhoneticEngine.transliterate(raw)) {
                com.nox.keyboard.engine.BanglishLearner.learn(raw, word)
            }
        }
        composingRaw.clear()
        pendingPreKar = null
        ic.commitText("$word ", 1)
        lastCommittedWord = word
        if (canLearn()) {
            userDictStore.learnWord(word)
        }
        if (canCountStats()) com.nox.keyboard.data.TypingStatsStore.onWord(this)
        shifted = shouldAutoCapitalize()
        refreshKeyboardUi()
        updateSuggestions()
    }

    override fun onTogglePanel(panel: ToolPanelType) {
        onKeyFeedback(true)
        if (panel == ToolPanelType.MENU) {
            openedPanelFromMenu = false
        }
        val next = if (activePanel == panel) ToolPanelType.NONE else panel
        openPanel(next)
    }

    override fun onPanelBackOrClose() {
        onKeyFeedback(true)
        if (openedPanelFromMenu && activePanel != ToolPanelType.MENU && activePanel != ToolPanelType.NONE) {
            openedPanelFromMenu = false
            openPanel(ToolPanelType.MENU)
        } else {
            openedPanelFromMenu = false
            openPanel(ToolPanelType.NONE)
        }
    }

    override fun onOpenSettings() {
        onKeyFeedback(true)
        openPanel(ToolPanelType.NONE)
        requestHideSelf(0)
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("start_screen", "settings")
        }
        startActivity(intent)
    }

    override fun onQuickLanguageSwitch() {
        onKeyFeedback(true)
        if (activePanel != ToolPanelType.NONE) {
            openPanel(ToolPanelType.NONE)
        }
        cycleLanguage(1)
        topStrip?.showStatusPill(activeLayout.displayName)
    }

    // ==================== ToolsPanelHost.Listener ====================

    override fun onOpenThemes() {
        onKeyFeedback(true)
        openPanel(ToolPanelType.NONE)
        requestHideSelf(0)
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("start_screen", "themes")
        }
        startActivity(intent)
    }

    override fun onOpenCustomize() {
        onKeyFeedback(true)
        openPanel(ToolPanelType.NONE)
        requestHideSelf(0)
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("start_screen", "customize")
        }
        startActivity(intent)
    }

    override fun onToggleOneHanded() {
        onKeyFeedback(true)
        oneHandedMode = !oneHandedMode
        if (oneHandedMode) floatingMode = false
        openPanel(ToolPanelType.NONE)
        applyKeyboardLayoutMode()
        topStrip?.showStatusPill(if (oneHandedMode) "One-handed: ON" else "One-handed: OFF")
    }

    override fun onToggleFloating() {
        onKeyFeedback(true)
        floatingMode = !floatingMode
        if (floatingMode) oneHandedMode = false
        floatOffsetX = 0f
        floatOffsetY = 0f
        openPanel(ToolPanelType.NONE)
        applyKeyboardLayoutMode()
        topStrip?.showStatusPill(if (floatingMode) "Floating: Drag bottom bar" else "Docked")
    }

    override fun onCycleResize() {
        onKeyFeedback(true)
        resizeMode = !resizeMode
        openPanel(ToolPanelType.NONE)
        applyKeyboardLayoutMode()
    }

    override fun onUndo() {
        onKeyFeedback(true)
        val ic = currentInputConnection
        if (ic != null) {
            if (lastCommittedWord.isNotEmpty()) {
                val before = ic.getTextBeforeCursor(lastCommittedWord.length + 1, 0)?.toString().orEmpty()
                if (before.endsWith("$lastCommittedWord ")) {
                    ic.deleteSurroundingText(lastCommittedWord.length + 1, 0)
                    lastCommittedWord = ""
                } else if (before.endsWith(lastCommittedWord)) {
                    ic.deleteSurroundingText(lastCommittedWord.length, 0)
                    lastCommittedWord = ""
                } else {
                    val now = android.os.SystemClock.uptimeMillis()
                    ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON))
                    ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON))
                }
            } else {
                val now = android.os.SystemClock.uptimeMillis()
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON))
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON))
            }
        }
        openPanel(ToolPanelType.NONE)
        topStrip?.showStatusPill("Undo")
    }

    override fun onDeleteBackward() {
        onKeyFeedback(true)
        onAction(KeyAction.BACKSPACE)
    }

    override fun onShareApp() {
        onKeyFeedback(true)
        openPanel(ToolPanelType.NONE)
        requestHideSelf(0)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Nox Keyboard")
            putExtra(Intent.EXTRA_TEXT, "Try Nox Keyboard — Fast & Beautiful Bangla + English Keyboard (com.nox.keyboard)!")
        }
        val chooser = Intent.createChooser(shareIntent, "Share Nox Keyboard").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(chooser) }
    }

    override fun onOpenSymbols() {
        onKeyFeedback(true)
        symbolPage = 1
        openPanel(ToolPanelType.NONE)
        refreshKeyboardUi()
    }

    private fun applyKeyboardLayoutMode() {
        val row = oneHandRow ?: return
        val dock = oneHandSideDock ?: return
        val col = keyboardColumn ?: return
        val rBar = resizeTopBar ?: return
        val fBar = floatingHandleBar ?: return
        val density = resources.displayMetrics.density
        val screenW = resources.displayMetrics.widthPixels

        // 1. One-handed side dock positioning (Left or Right)
        row.removeAllViews()
        if (oneHandedMode) {
            dock.visibility = View.VISIBLE
            rebuildOneHandSideDock()
            if (oneHandedRightSide) {
                row.addView(dock)
                row.addView(col)
            } else {
                row.addView(col)
                row.addView(dock)
            }
        } else {
            dock.visibility = View.GONE
            row.addView(dock)
            row.addView(col)
        }

        // 2. Floating mode card styling + bottom drag handle
        val colLp = col.layoutParams as LinearLayout.LayoutParams
        if (floatingMode) {
            colLp.width = (screenW * 0.88f).toInt()
            colLp.weight = 0f
            row.gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
            fBar.visibility = View.VISIBLE
            col.translationX = floatOffsetX
            col.translationY = floatOffsetY
            col.background = GradientDrawable().apply {
                setColor(palette.keyboardBg)
                cornerRadius = 18f * density
                setStroke((1.5f * density).toInt(), palette.actionKeyBg)
            }
            col.clipToOutline = true
        } else {
            colLp.width = 0
            colLp.weight = 1f
            row.gravity = Gravity.BOTTOM
            fBar.visibility = View.GONE
            col.translationX = 0f
            col.translationY = 0f
            col.clipToOutline = false
            col.background = if (resizeMode) {
                GradientDrawable().apply {
                    setColor(palette.keyboardBg)
                    setStroke((2.2f * density).toInt(), palette.actionKeyBg)
                }
            } else {
                null
            }
        }
        col.layoutParams = colLp

        // 3. Interactive Resize top drag bar
        rBar.visibility = if (resizeMode) View.VISIBLE else View.GONE
        resizeLabelView?.text = "══ Drag ↕ ${settings.heightScalePercent}% ══"

        col.requestLayout()
        keyboardView?.requestLayout()
        rootContainer?.requestLayout()
    }

    override fun onInsertText(text: String) {
        runCatching {
            commitComposingIfNeeded(learn = false)
            currentInputConnection?.commitText(text, 1)
        }
        if (canCountStats() && text.isNotEmpty() && text.none { it.isLetterOrDigit() }) {
            com.nox.keyboard.data.TypingStatsStore.onEmoji(this)
        }
    }

    // ===================== v1.2.0 menu actions =====================

    override fun onToggleIncognito() {
        onKeyFeedback(true)
        val next = !settings.incognito
        settings = settings.copy(incognito = next)
        incognitoNow = next || (currentInputEditorInfo?.let {
            (it.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        } == true)
        serviceScope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.INCOGNITO, next) }
        topStrip?.showStatusPill(if (next) "🕶 Incognito ON — nothing is learned or saved" else "Incognito OFF")
        if (next) topStrip?.clearClipboardSuggestion()
        openPanel(ToolPanelType.NONE)
        refreshKeyboardUi()
    }

    override fun onToggleSenior() {
        onKeyFeedback(true)
        val next = !settings.seniorMode
        settings = settings.copy(seniorMode = next)
        palette = NoxThemeCatalog.resolve(this, settings)
        serviceScope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SENIOR_MODE, next) }
        topStrip?.showStatusPill(if (next) "Senior mode ON — big keys & letters" else "Senior mode OFF")
        openPanel(ToolPanelType.NONE)
        refreshKeyboardUi()
    }

    override fun onReadAloud() {
        onKeyFeedback(true)
        val ic = currentInputConnection
        val selected = runCatching { ic?.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
        val text = selected.ifBlank {
            runCatching { ic?.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString() }.getOrNull().orEmpty()
        }.trim()
        if (isSensitiveField || text.isBlank()) {
            topStrip?.showStatusPill(if (isSensitiveField) "Read aloud is off in password fields" else "Nothing to read — type or select text first")
            return
        }
        openPanel(ToolPanelType.NONE)
        speak(text.take(3500))
    }

    private fun speak(text: String) {
        val isBangla = text.any { it in '\u0980'..'\u09FF' }
        val doSpeak: () -> Unit = {
            val engine = tts
            if (engine != null) {
                val locale = if (isBangla) java.util.Locale("bn", "BD") else java.util.Locale.US
                var res = engine.setLanguage(locale)
                if (isBangla && res < android.speech.tts.TextToSpeech.LANG_AVAILABLE) {
                    res = engine.setLanguage(java.util.Locale("bn", "IN"))
                }
                if (res < android.speech.tts.TextToSpeech.LANG_AVAILABLE) {
                    topStrip?.showStatusPill(if (isBangla) "Bangla voice not installed — add it in Text-to-speech settings" else "Voice not available")
                } else {
                    engine.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "nox_read_aloud")
                    topStrip?.showStatusPill("🔊 Reading aloud…")
                }
            }
        }
        if (tts != null && ttsReady) {
            doSpeak()
            return
        }
        topStrip?.showStatusPill("Preparing voice…")
        tts = android.speech.tts.TextToSpeech(this) { status ->
            ttsReady = status == android.speech.tts.TextToSpeech.SUCCESS
            if (ttsReady) {
                rootContainer?.post { doSpeak() }
            } else {
                rootContainer?.post { topStrip?.showStatusPill("Text-to-speech is not available on this phone") }
            }
        }
    }

    override fun onOpenAppScreen(screen: String) {
        onKeyFeedback(true)
        openPanel(ToolPanelType.NONE)
        requestHideSelf(0)
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("start_screen", screen)
        }
        runCatching { startActivity(intent) }
    }

    override fun onInsertImageUri(uriString: String) {
        onKeyFeedback(true)
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        val mime = runCatching { contentResolver.getType(uri) }.getOrNull() ?: "image/png"
        val ok = commitContentUri(uri, mime, "Screenshot")
        if (!ok) {
            topStrip?.showStatusPill("This app does not support image paste here")
        }
    }

    override fun onSendBanglaSticker(item: BanglaStickerItem) {
        onKeyFeedback(true)
        val editorInfo = currentInputEditorInfo
        val supported: Array<String> = editorInfo
            ?.let { ei -> runCatching { EditorInfoCompat.getContentMimeTypes(ei) }.getOrNull() }
            ?: emptyArray<String>()
        val format = BanglaStickerEngine.pickFormat(supported)
        if (format == null) {
            onInsertText(item.fallbackText)
            topStrip?.showStatusPill("Stickers not supported here — sent as text")
            return
        }
        serviceScope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching { BanglaStickerEngine.getOrCreateStickerFile(this@NoxInputMethodService, item, format) }.getOrNull()
            }
            if (file != null && file.exists()) {
                commitMediaFile(file, format.mime, item.titleBn, item.fallbackText, "Stickers not supported here — sent as text")
            } else {
                onInsertText(item.fallbackText)
            }
        }
    }

    override fun onSendMySticker(path: String) {
        onKeyFeedback(true)
        val editorInfo = currentInputEditorInfo
        val supported: Array<String> = editorInfo
            ?.let { ei -> runCatching { EditorInfoCompat.getContentMimeTypes(ei) }.getOrNull() }
            ?: emptyArray<String>()
        val format = BanglaStickerEngine.pickFormat(supported)
        if (format == null) {
            topStrip?.showStatusPill("This app doesn't accept stickers here")
            return
        }
        serviceScope.launch {
            val file = withContext(Dispatchers.IO) {
                BanglaStickerEngine.exportUserSticker(this@NoxInputMethodService, File(path), format)
            }
            if (file != null && file.exists()) {
                commitMediaFile(file, format.mime, "Sticker", "", "This app doesn't accept stickers here")
            } else {
                topStrip?.showStatusPill("Could not load sticker")
            }
        }
    }

    override fun onSendGiphyGif(item: GifItem) {
        onKeyFeedback(true)
        topStrip?.showStatusPill("Sending GIF…")
        serviceScope.launch {
            val file = GiphyClient.downloadGifToCache(this@NoxInputMethodService, item).getOrNull()
            if (file != null && file.exists()) {
                commitMediaFile(file, "image/gif", item.title, item.gifUrl)
            } else {
                topStrip?.showStatusPill("Could not load GIF")
            }
        }
    }

    override fun onSelectTypingFont(fontId: String) {
        onKeyFeedback(true)
        settings = settings.copy(typingFontId = fontId)
        serviceScope.launch {
            prefsRepo.updateString(NoxPreferencesRepository.Keys.TYPING_FONT_ID, fontId)
        }
        val fontName = StylishFontEngine.findById(fontId).name
        topStrip?.showStatusPill("Font: $fontName")
    }

    private fun commitMediaFile(
        file: File,
        mimeType: String,
        description: String,
        fallbackText: String,
        fallbackNotice: String = "App doesn't support GIFs; sent text"
    ) {
        val contentUri = runCatching {
            FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        }.getOrNull()
        if (contentUri != null && commitContentUri(contentUri, mimeType, description)) {
            return
        }
        // Fallback for apps that only accept plain text (e.g. SMS/search fields)
        onInsertText(fallbackText)
        topStrip?.showStatusPill(fallbackNotice)
    }

    private fun commitContentUri(uri: Uri, mimeType: String, description: String): Boolean {
        val ic = currentInputConnection ?: return false
        val editorInfo = currentInputEditorInfo ?: return false
        val supported = EditorInfoCompat.getContentMimeTypes(editorInfo)
        val mimeSupported = supported.any { pattern ->
            ClipDescription.compareMimeTypes(mimeType, pattern)
        }
        if (!mimeSupported) return false

        val desc = ClipDescription(description, arrayOf(mimeType))
        val info = InputContentInfoCompat(uri, desc, null)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        } else {
            0
        }
        val targetPkg = editorInfo.packageName
        if (!targetPkg.isNullOrBlank()) {
            runCatching { grantUriPermission(targetPkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        return runCatching {
            InputConnectionCompat.commitContent(ic, editorInfo, info, flags, null)
        }.getOrDefault(false)
    }

    private var lastScreenshotScanAtMs: Long = 0L

    /** ClipDescription.timestamp is in elapsedRealtime (ms since boot) — convert it to wall-clock time. */
    private fun clipWallTimeMs(desc: ClipDescription?): Long {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || desc == null) return System.currentTimeMillis()
        val ts = runCatching { desc.timestamp }.getOrDefault(0L)
        if (ts <= 0L) return System.currentTimeMillis()
        val ageMs = (android.os.SystemClock.elapsedRealtime() - ts).coerceAtLeast(0L)
        return System.currentTimeMillis() - ageMs
    }

    private fun isSensitiveClip(desc: ClipDescription?): Boolean {
        val extras = runCatching { desc?.extras }.getOrNull() ?: return false
        return extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
    }

    private fun syncSystemClipboard(showPillIfNew: Boolean): Boolean {
        return try {
            syncSystemClipboardInternal(showPillIfNew)
        } catch (t: Throwable) {
            com.nox.keyboard.diag.NoxCrashReporter.recordNonFatal("Clipboard sync", t)
            false
        }
    }

    private fun syncSystemClipboardInternal(showPillIfNew: Boolean): Boolean {
        if (!settings.clipboardEnabled || isSensitiveField || incognitoNow) {
            topStrip?.clearClipboardSuggestion()
            return false
        }
        var foundClip = false
        var savedItem: ClipboardItem? = null
        var signature = ""

        runCatching {
            val cm = getClipboardMgr() ?: return@runCatching
            val clip = cm.primaryClip
            if (clip != null && clip.itemCount > 0) {
                foundClip = true
                val item = clip.getItemAt(0)
                val desc = clip.description
                val clipWallTime = clipWallTimeMs(desc)
                val clipStamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runCatching { desc?.timestamp ?: 0L }.getOrDefault(0L)
                } else {
                    0L
                }

                // Passwords / OTPs copied from password managers are marked sensitive (Android 13+):
                // never store them or show them in the suggestion bar (same as Gboard).
                if (isSensitiveClip(desc)) {
                    return@runCatching
                }

                // 1. Image / screenshot URI in the system clipboard
                val uri = item?.uri
                val isImageClip = (desc != null && desc.hasMimeType("image/*")) ||
                    (uri != null && runCatching { contentResolver.getType(uri)?.startsWith("image/") == true }.getOrDefault(false))

                if (isImageClip && uri != null) {
                    val uriStr = uri.toString()
                    signature = "IMG:$uriStr:$clipStamp"
                    if (signature != lastSeenClipSignature) {
                        savedItem = clipboardStore.addImageClip(uriStr, "Screenshot")
                        lastSeenClipSignature = signature
                        lastClipCapturedAtMs = clipWallTime
                        lastCapturedClipItem = savedItem
                    } else {
                        savedItem = lastCapturedClipItem
                    }
                } else if (item != null) {
                    val rawText = when {
                        !item.text.isNullOrBlank() -> item.text.toString()
                        !item.htmlText.isNullOrBlank() -> runCatching {
                            HtmlCompat.fromHtml(item.htmlText, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
                        }.getOrDefault("")
                        else -> runCatching { item.coerceToText(this)?.toString() }.getOrNull().orEmpty()
                    }.trim()

                    if (rawText.isNotBlank()) {
                        signature = "TXT:${rawText.hashCode()}:${rawText.length}:$clipStamp"
                        if (signature != lastSeenClipSignature) {
                            savedItem = clipboardStore.addClip(rawText)
                                // Very long clips aren't stored, but still offer the 1-tap paste pill
                                ?: ClipboardItem(
                                    id = -1L,
                                    text = rawText,
                                    pinned = false,
                                    createdAt = clipWallTime,
                                    clipType = ClipboardStore.detectClipType(rawText)
                                )
                            lastSeenClipSignature = signature
                            lastClipCapturedAtMs = clipWallTime
                            lastCapturedClipItem = savedItem
                        } else {
                            savedItem = lastCapturedClipItem
                        }
                    }
                }
            }
        }

        // 2. Recent Power+VolDown screenshots via MediaStore (throttled: max once every 2s)
        val now = System.currentTimeMillis()
        if (settings.clipboardScreenshots && now - lastScreenshotScanAtMs > 2_000L &&
            ScreenshotHelper.hasMediaPermission(this)
        ) {
            lastScreenshotScanAtMs = now
            val recentShot = runCatching { ScreenshotHelper.findRecentScreenshotUri(this, maxAgeMs = 120_000L) }.getOrNull()
            if (recentShot != null) {
                val (shotUri, shotTimeMs) = recentShot
                val shotSig = "IMG:$shotUri:$shotTimeMs"
                if (shotSig != lastSeenClipSignature && shotTimeMs >= lastClipCapturedAtMs) {
                    val shotItem = clipboardStore.addImageClip(shotUri, "Screenshot")
                    if (shotItem != null) {
                        savedItem = shotItem
                        lastSeenClipSignature = shotSig
                        lastClipCapturedAtMs = shotTimeMs
                        lastCapturedClipItem = shotItem
                        signature = shotSig
                        foundClip = true
                    }
                }
            }
        }

        if (activePanel == ToolPanelType.CLIPBOARD) {
            runCatching {
                panelHost?.showClipboard(
                    palette,
                    clipboardStore.getAllClips(settings.clipboardRetentionHours),
                    settings.clipboardEnabled
                )
            }
        }

        // Gboard-style 1-tap paste pill in the suggestion bar for anything copied in the last 15 min
        val clipItem = savedItem
        val isRecent = (System.currentTimeMillis() - lastClipCapturedAtMs) in 0L..CLIP_PILL_WINDOW_MS
        if (showPillIfNew && clipItem != null && isRecent && signature.isNotEmpty() &&
            signature != dismissedClipSignature && composingRaw.isEmpty()
        ) {
            val (icon, preview) = when (clipItem.clipType) {
                ClipItemType.IMAGE -> "🖼️" to "Screenshot"
                ClipItemType.URL -> "🔗" to clipItem.text.removePrefix("https://").removePrefix("http://")
                ClipItemType.CODE -> "🔢" to clipItem.text
                ClipItemType.TEXT -> "📋" to clipItem.text
            }
            val cleanPreview = preview.replace('\n', ' ').replace('\r', ' ').trim().take(80)
            val currentSig = signature
            topStrip?.showClipboardSuggestion(
                icon = icon,
                label = cleanPreview,
                forceShow = true,
                onPaste = {
                    dismissedClipSignature = currentSig
                    if (clipItem.clipType == ClipItemType.IMAGE && clipItem.imageUri.isNotBlank()) {
                        onInsertImageUri(clipItem.imageUri)
                    } else {
                        onInsertText(clipItem.text)
                    }
                    updateSuggestions()
                },
                onDismiss = {
                    dismissedClipSignature = currentSig
                    updateSuggestions()
                }
            )
        } else if (!isRecent && topStrip?.hasPendingClipboardPill() == true) {
            // Old copy: drop the stale pill so normal suggestions come back
            topStrip?.clearClipboardSuggestion()
        }
        return foundClip
    }

    override fun onSwitchLayout(layout: KeyboardLayoutId) {
        commitComposingIfNeeded(learn = true)
        activeLayout = layout
        symbolPage = 0
        serviceScope.launch { prefsRepo.setActiveLayout(layout) }
        refreshKeyboardUi()
        updateSuggestions()
    }

    override fun onSelectPanel(panel: ToolPanelType) {
        openPanel(panel)
    }

    private fun refreshClipboardPanel(): Int {
        val items = clipboardStore.getAllClips(settings.clipboardRetentionHours)
        runCatching { panelHost?.showClipboard(palette, items, settings.clipboardEnabled) }
        return items.size
    }

    override fun onToggleClipboardPin(id: Long) {
        onKeyFeedback(true)
        clipboardStore.togglePin(id)
        refreshClipboardPanel()
    }

    override fun onDeleteClipboardItem(id: Long) {
        onKeyFeedback(true)
        clipboardStore.deleteClip(id)
        refreshClipboardPanel()
    }

    override fun onClearClipboard() {
        onKeyFeedback(true)
        clipboardStore.clearUnpinned()
        refreshClipboardPanel()
        topStrip?.showStatusPill("Unpinned clips cleared")
    }

    override fun onRefreshClipboard() {
        onKeyFeedback(true)
        val got = syncSystemClipboard(showPillIfNew = false)
        val count = refreshClipboardPanel()
        topStrip?.showStatusPill(if (got) "Clipboard synced ($count)" else "No new system clip")
    }

    override fun onCursorMove(dx: Int, dy: Int, selecting: Boolean) {
        val ic = currentInputConnection ?: return
        val keyCode = when {
            dx < 0 -> KeyEvent.KEYCODE_DPAD_LEFT
            dx > 0 -> KeyEvent.KEYCODE_DPAD_RIGHT
            dy < 0 -> KeyEvent.KEYCODE_DPAD_UP
            else -> KeyEvent.KEYCODE_DPAD_DOWN
        }
        val meta = if (selecting) KeyEvent.META_SHIFT_ON else 0
        val now = android.os.SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    override fun onEditorCommand(cmd: String) {
        val ic = currentInputConnection ?: return
        when (cmd) {
            "select_all" -> ic.performContextMenuAction(android.R.id.selectAll)
            "copy" -> ic.performContextMenuAction(android.R.id.copy)
            "cut" -> ic.performContextMenuAction(android.R.id.cut)
            "paste" -> ic.performContextMenuAction(android.R.id.paste)
            "home" -> {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MOVE_HOME))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MOVE_HOME))
            }
            "end" -> {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MOVE_END))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MOVE_END))
            }
        }
    }

    override fun onVoiceStart() {
        startVoiceRecognition()
    }

    override fun onVoiceStop() {
        stopVoiceRecognition()
        panelHost?.showVoice(palette, "Tap the button below to speak (${activeLayout.spaceLabel})", false)
    }

    // ==================== TranslateBarView.Listener ====================

    override fun onTranslateClose() {
        onKeyFeedback(true)
        closeTranslateMode(commit = true)
    }

    override fun onTranslateLanguagesChanged(sourceCode: String, targetCode: String) {
        onKeyFeedback(true)
        scheduleLiveTranslation(immediate = true)
    }

    override fun onTranslateCommitNow() {
        onKeyFeedback(true)
        val ic = currentInputConnection
        if (ic != null) {
            val finalOut = lastTranslatedOutput.ifBlank { getFullTranslateSourceText() }
            if (finalOut.isNotBlank()) {
                ic.commitText("$finalOut ", 1)
            } else {
                ic.finishComposingText()
            }
        }
        translateJob?.cancel()
        translateBuffer.clear()
        composingRaw.clear()
        lastTranslatedOutput = ""
        translateBar?.updateBuffer("", "")
    }

    // ==================== Emoji search (v1.1.0) ====================
    override fun onOpenEmojiSearch() {
        mediaSearchTarget = 0
        startSearchMode()
    }

    override fun onOpenMediaSearch(target: Int) {
        mediaSearchTarget = target.coerceIn(0, 2)
        startSearchMode()
    }

    private fun startSearchMode() {
        onKeyFeedback(true)
        commitComposingIfNeeded(learn = true)
        if (isTranslateMode) closeTranslateMode(commit = true)
        isEmojiSearchMode = true
        emojiSearchQuery.clear()
        activePanel = ToolPanelType.NONE
        panelHost?.visibility = View.GONE
        topStrip?.visibility = View.GONE
        keyboardView?.visibility = View.VISIBLE
        // Keywords are English, Banglish and Bangla, so any layout can search
        emojiSearchBar?.applyTheme(palette)
        emojiSearchBar?.visibility = View.VISIBLE
        refreshEmojiSearch()
    }

    private fun refreshEmojiSearch() {
        val q = emojiSearchQuery.toString()
        if (mediaSearchTarget != 0) {
            val placeholder = if (mediaSearchTarget == 1) "Search GIF — hasi, হাসি, birthday…" else "Search sticker — eid, দোয়া, love…"
            val chips = if (q.isBlank()) {
                if (mediaSearchTarget == 1) listOf("হাসি", "ভালোবাসা", "জন্মদিন", "ঈদ মোবারক", "ধন্যবাদ", "নাচ")
                else listOf("ঈদ", "দোয়া", "ধন্যবাদ", "ভালোবাসা", "শুভেচ্ছা", "মজা")
            } else {
                val english = com.nox.keyboard.engine.BanglaSearchTranslator.toEnglish(q)
                listOf("🔎 ${q.trim()}") + if (mediaSearchTarget == 1 && english != q.trim().lowercase()) listOf("🔎 $english") else emptyList()
            }
            emojiSearchBar?.updateMedia(q, placeholder, chips)
            return
        }
        val raw = com.nox.keyboard.engine.EmojiSearchEngine.search(q)
        // Avro users may type Banglish: also search the Bangla conversion
        val results = if (raw.size < 6 && activeLayout == KeyboardLayoutId.BN_AVRO && q.isNotBlank()) {
            (raw + com.nox.keyboard.engine.EmojiSearchEngine.search(AvroPhoneticEngine.transliterate(q.trim()))).distinct()
        } else raw
        emojiSearchBar?.update(q, if (q.isBlank()) com.nox.keyboard.engine.EmojiSearchEngine.popular else results)
    }

    override fun onEmojiSearchPick(emoji: String) {
        onKeyFeedback(false)
        if (mediaSearchTarget != 0) {
            runMediaSearch(emoji.removePrefix("🔎 ").trim())
            return
        }
        runCatching { currentInputConnection?.commitText(emoji, 1) }
        panelHost?.recordRecentEmojiPublic(emoji)
        if (canCountStats()) com.nox.keyboard.data.TypingStatsStore.onEmoji(this)
    }

    /** Enter in GIF / Sticker search, or a tapped search chip. */
    private fun runMediaSearch(rawQuery: String) {
        val q = rawQuery.trim()
        val target = mediaSearchTarget
        closeEmojiSearch(backToEmojiPanel = false)
        if (target == 1) {
            openPanel(ToolPanelType.GIF)
            if (q.isNotEmpty()) panelHost?.searchGifs(palette, q)
        } else {
            openPanel(ToolPanelType.STICKER)
            if (q.isNotEmpty()) panelHost?.searchStickers(palette, q)
        }
    }

    override fun onEmojiSearchClose() {
        onKeyFeedback(true)
        closeEmojiSearch(backToEmojiPanel = true)
    }

    private fun closeEmojiSearch(backToEmojiPanel: Boolean) {
        val target = mediaSearchTarget
        isEmojiSearchMode = false
        mediaSearchTarget = 0
        emojiSearchQuery.clear()
        emojiSearchBar?.visibility = View.GONE
        topStrip?.visibility = View.VISIBLE
        topStrip?.applyTheme(palette, ToolPanelType.NONE)
        if (backToEmojiPanel) {
            openPanel(
                when (target) {
                    1 -> ToolPanelType.GIF
                    2 -> ToolPanelType.STICKER
                    else -> ToolPanelType.EMOJI
                }
            )
        }
    }

    private fun openTranslateMode() {
        if (isSensitiveField) {
            topStrip?.showStatusPill("Translate disabled in password fields")
            return
        }
        commitComposingIfNeeded(learn = true)
        isTranslateMode = true
        activePanel = ToolPanelType.NONE
        translateBuffer.clear()
        composingRaw.clear()
        lastTranslatedOutput = ""
        topStrip?.visibility = View.GONE
        panelHost?.visibility = View.GONE
        keyboardView?.visibility = View.VISIBLE
        translateBar?.apply {
            applyTheme(palette)
            updateBuffer("", "")
            visibility = View.VISIBLE
        }
    }

    private fun closeTranslateMode(commit: Boolean) {
        translateJob?.cancel()
        if (commit && lastTranslatedOutput.isNotBlank()) {
            currentInputConnection?.commitText(lastTranslatedOutput, 1)
        } else {
            currentInputConnection?.finishComposingText()
        }
        isTranslateMode = false
        translateBuffer.clear()
        composingRaw.clear()
        lastTranslatedOutput = ""
        translateBar?.visibility = View.GONE
        topStrip?.visibility = View.VISIBLE
        topStrip?.applyTheme(palette, ToolPanelType.NONE)
    }

    private fun getFullTranslateSourceText(): String {
        val tail = if (composingRaw.isNotEmpty() && activeLayout == KeyboardLayoutId.BN_AVRO) {
            AvroPhoneticEngine.transliterate(composingRaw.toString())
        } else {
            composingRaw.toString()
        }
        return translateBuffer.toString() + tail
    }

    private fun handleTranslateKeyOutput(text: String) {
        val isWordChar = text.length == 1 && (text[0].isLetter() || text[0] in '\u0980'..'\u09FF')
        if (symbolPage == 0 && activeLayout == KeyboardLayoutId.BN_AVRO && (isWordChar || text in listOf("`", "^", ":"))) {
            composingRaw.append(text)
        } else {
            if (composingRaw.isNotEmpty()) {
                translateBuffer.append(
                    if (activeLayout == KeyboardLayoutId.BN_AVRO) AvroPhoneticEngine.transliterate(composingRaw.toString())
                    else composingRaw.toString()
                )
                composingRaw.clear()
            }
            translateBuffer.append(text)
        }
        if (shifted && !capsLocked) {
            shifted = false
            refreshKeyboardUi()
        }
        scheduleLiveTranslation(immediate = false)
    }

    private fun handleTranslateSpace() {
        if (composingRaw.isNotEmpty()) {
            translateBuffer.append(
                if (activeLayout == KeyboardLayoutId.BN_AVRO) AvroPhoneticEngine.transliterate(composingRaw.toString())
                else composingRaw.toString()
            )
            composingRaw.clear()
        }
        translateBuffer.append(' ')
        scheduleLiveTranslation(immediate = true)
    }

    private fun handleTranslateBackspace() {
        if (composingRaw.isNotEmpty()) {
            composingRaw.deleteCharAt(composingRaw.length - 1)
        } else if (translateBuffer.isNotEmpty()) {
            translateBuffer.deleteCharAt(translateBuffer.length - 1)
        } else {
            currentInputConnection?.deleteSurroundingText(1, 0)
            return
        }
        scheduleLiveTranslation(immediate = false)
    }

    private fun scheduleLiveTranslation(immediate: Boolean) {
        val sourceText = getFullTranslateSourceText()
        if (sourceText.isBlank()) {
            translateJob?.cancel()
            lastTranslatedOutput = ""
            currentInputConnection?.setComposingText("", 1)
            translateBar?.updateBuffer("", "")
            return
        }
        translateBar?.updateBuffer(sourceText, "…")
        translateJob?.cancel()
        translateJob = serviceScope.launch {
            if (!immediate) delay(420L)
            val bar = translateBar ?: return@launch
            val result = TranslateEngine.translate(sourceText, bar.sourceCode(), bar.targetCode())
            result.onSuccess { translated ->
                lastTranslatedOutput = translated
                currentInputConnection?.setComposingText(translated, 1)
                bar.updateBuffer(sourceText, "✓")
            }.onFailure {
                lastTranslatedOutput = sourceText
                currentInputConnection?.setComposingText(sourceText, 1)
                bar.updateBuffer(sourceText, "Offline")
            }
        }
    }

    // ==================== Internal helpers ====================

    private fun openPanel(panel: ToolPanelType) {
        if (isEmojiSearchMode) {
            closeEmojiSearch(backToEmojiPanel = false)
        }
        if (panel == ToolPanelType.TRANSLATE) {
            openTranslateMode()
            return
        }
        if (isTranslateMode) {
            closeTranslateMode(commit = true)
        }
        if (activePanel == ToolPanelType.MENU && panel != ToolPanelType.MENU && panel != ToolPanelType.NONE) {
            openedPanelFromMenu = true
        } else if (panel == ToolPanelType.NONE || panel == ToolPanelType.MENU) {
            openedPanelFromMenu = false
        }
        if (activePanel == ToolPanelType.VOICE && panel != ToolPanelType.VOICE) {
            stopVoiceRecognition()
        }
        activePanel = panel
        val kb = keyboardView ?: return
        val host = panelHost ?: return

        if (panel == ToolPanelType.NONE) {
            host.visibility = View.GONE
            kb.visibility = View.VISIBLE
        } else {
            // Exact same height as keyboard -> zero screen jump!
            val targetH = kb.height.takeIf { it > 0 } ?: kb.getCalculatedHeightPx()
            host.setPanelHeight(targetH)
            kb.visibility = View.GONE
            host.visibility = View.VISIBLE
            when (panel) {
                ToolPanelType.MENU -> {
                    host.setToggleStates(incognitoNow, settings.seniorMode)
                    host.showMenu(palette, activeLayout, oneHandedMode, floatingMode)
                }
                ToolPanelType.EMOJI -> host.showEmoji(palette)
                ToolPanelType.GIF -> host.showGif(palette)
                ToolPanelType.STICKER -> host.showStickers(palette)
                ToolPanelType.KAOMOJI -> host.showKaomoji(palette)
                ToolPanelType.FONTS -> host.showFonts(palette, settings.typingFontId)
                ToolPanelType.TRANSLATE -> host.showTranslate(palette, activeLayout)
                ToolPanelType.CLIPBOARD -> {
                    // Show saved history first, then pull the latest system clip.
                    // Any failure falls back to an empty panel instead of crashing the keyboard.
                    runCatching {
                        host.showClipboard(
                            palette,
                            clipboardStore.getAllClips(settings.clipboardRetentionHours),
                            settings.clipboardEnabled
                        )
                    }.onFailure {
                        runCatching { host.showClipboard(palette, emptyList(), settings.clipboardEnabled) }
                    }
                    syncSystemClipboard(showPillIfNew = false)
                    // Also re-sync shortly after panel opens in case focus stabilized slightly late
                    serviceScope.launch {
                        delay(180L)
                        if (activePanel == ToolPanelType.CLIPBOARD) {
                            syncSystemClipboard(showPillIfNew = false)
                        }
                    }
                }
                ToolPanelType.TEXT_EDIT -> host.showTextEdit(palette)
                ToolPanelType.VOICE -> {
                    host.showVoice(palette, "Tap the 3D orb to speak (${activeLayout.spaceLabel})", false)
                    startVoiceRecognition()
                }
                ToolPanelType.PHRASES -> host.showPhrases(palette, com.nox.keyboard.data.QuickPhraseStore.getAll(this))
                ToolPanelType.CALCULATOR -> host.showCalculator(palette)
                ToolPanelType.NONE -> Unit
            }
        }
        rootContainer?.apply {
            setBackgroundColor(if (floatingMode) 0x00000000 else palette.keyboardBg)
            clipToOutline = false
        }
        resizeTopBar?.apply {
            setBackgroundColor(palette.topBarBg)
            (getChildAt(0) as? TextView)?.apply {
                setTextColor(palette.keyText)
                background = GradientDrawable().apply {
                    setColor(palette.functionalKeyBg)
                    cornerRadius = 14f * resources.displayMetrics.density
                }
            }
            (getChildAt(1) as? TextView)?.setTextColor(palette.actionKeyBg)
            (getChildAt(2) as? TextView)?.apply {
                setTextColor(palette.actionKeyText)
                background = GradientDrawable().apply {
                    setColor(palette.actionKeyBg)
                    cornerRadius = 14f * resources.displayMetrics.density
                }
            }
        }
        floatingHandleBar?.apply {
            setBackgroundColor(palette.topBarBg)
            (getChildAt(0) as? TextView)?.setTextColor(palette.hintText)
            (getChildAt(1) as? TextView)?.apply {
                setTextColor(palette.actionKeyText)
                background = GradientDrawable().apply {
                    setColor(palette.actionKeyBg)
                    cornerRadius = 14f * resources.displayMetrics.density
                }
            }
        }
        rebuildOneHandSideDock()
        applyNavBarThemeCompat()
        topStrip?.applyTheme(palette, activePanel)
        translateBar?.applyTheme(palette)
        updateSuggestions()
    }

    private fun cycleLanguage(direction: Int) {
        commitComposingIfNeeded(learn = true)
        val enabled = settings.enabledLayouts()
        if (enabled.size <= 1) return
        val curIdx = enabled.indexOf(activeLayout).coerceAtLeast(0)
        val nextIdx = (curIdx + direction + enabled.size) % enabled.size
        activeLayout = enabled[nextIdx]
        symbolPage = 0
        serviceScope.launch { prefsRepo.setActiveLayout(activeLayout) }
        refreshKeyboardUi()
        updateSuggestions()
    }

    private fun canLearn(): Boolean = settings.learnUserWords && !isSensitiveField && !incognitoNow

    private fun canCountStats(): Boolean = !isSensitiveField && !incognitoNow

    private fun commitComposingIfNeeded(learn: Boolean) {
        val ic = currentInputConnection ?: return
        if (pendingPreKar != null) {
            ic.commitText(pendingPreKar, 1)
            pendingPreKar = null
        }
        if (composingRaw.isEmpty()) return
        val raw = composingRaw.toString()
        composingRaw.clear()
        var finalWord = if (activeLayout == KeyboardLayoutId.BN_AVRO) {
            AvroPhoneticEngine.transliterate(raw)
        } else {
            raw
        }
        // English auto-correct (only "sure" fixes) when the word is finished with space / punctuation
        val grammarOn = learn && activeLayout == KeyboardLayoutId.ENGLISH && settings.grammarCheck &&
            !isSensitiveField && settings.typingFontId == "normal"
        var corrected = false
        if (grammarOn) {
            com.nox.keyboard.engine.EnglishGrammarFixer.autoCorrect(raw)?.let { fix ->
                finalWord = fix
                corrected = true
            }
        }
        ic.commitText(finalWord, 1)
        lastAutoCorrect = if (corrected) raw to finalWord else null
        if (grammarOn) applyArticleFix(finalWord)
        if (grammarOn && com.nox.keyboard.engine.EnglishGrammarFixer.isRepeatedWord(lastCommittedWord, finalWord)) {
            topStrip?.showStatusPill("Repeated word: “$finalWord $finalWord”")
        }
        lastCommittedWord = finalWord
        if (learn && canLearn()) {
            userDictStore.learnWord(finalWord)
        }
        if (learn && canCountStats()) com.nox.keyboard.data.TypingStatsStore.onWord(this)
    }

    /** "a apple" → "an apple", "an book" → "a book" (right after the word is finished). */
    private fun applyArticleFix(word: String) {
        val ic = currentInputConnection ?: return
        val before = runCatching { ic.getTextBeforeCursor(word.length + 5, 0)?.toString() }.getOrNull() ?: return
        val m = Regex("(^|\\s)(a|an|A|An|AN) " + Regex.escape(word) + "$").find(before) ?: return
        val article = m.groupValues[2]
        val fix = com.nox.keyboard.engine.EnglishGrammarFixer.articleFix(article, word) ?: return
        val fixed = if (article == "AN") fix.uppercase() else fix
        runCatching {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(article.length + 1 + word.length, 0)
            ic.commitText("$fixed $word", 1)
            ic.endBatchEdit()
        }
    }

    private fun shouldAutoCapitalize(): Boolean {
        if (!settings.autoCapitalize || activeLayout != KeyboardLayoutId.ENGLISH || isSensitiveField) return false
        val ic = currentInputConnection ?: return false
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
        if (extracted.isNullOrEmpty()) return true
        val before = ic.getTextBeforeCursor(3, 0)?.toString().orEmpty()
        if (before.isEmpty()) return true
        return before.endsWith(". ") || before.endsWith("! ") || before.endsWith("? ") || before.endsWith("\n")
    }

    private fun updateSuggestions() {
        val strip = topStrip ?: return
        specialSuggestions.clear()
        if (!settings.showSuggestions || isSensitiveField || activePanel != ToolPanelType.NONE) {
            strip.showSuggestions(emptyList(), isActivelyComposing = false)
            return
        }
        val beforeText = runCatching {
            currentInputConnection?.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        }.getOrDefault("")
        val isMathExpr = beforeText.trimEnd().endsWith("=")
        // Keep un-dismissed Gboard-style Clipboard pill visible while field is idle (not composing a word)
        if (composingRaw.isEmpty() && !isMathExpr && strip.hasPendingClipboardPill()) {
            strip.showSuggestions(emptyList(), isActivelyComposing = false)
            return
        }
        val base = suggestionEngine.getSuggestions(
            composingRaw = composingRaw.toString(),
            previousWord = lastCommittedWord,
            layoutId = activeLayout,
            allowNextWord = settings.nextWordPrediction,
            textBeforeCursor = beforeText
        )
        val words = runCatching { decorateSuggestions(base, beforeText, isMathExpr) }.getOrDefault(base)
        strip.showSuggestions(words, isActivelyComposing = composingRaw.isNotEmpty() || isMathExpr || specialSuggestions.isNotEmpty())
    }

    /** Arrow-key row (optional) and the 🕶 Incognito mark on the space bar. */
    private fun decorateRows(rows: List<List<KeySpec>>): List<List<KeySpec>> {
        var out = rows
        if (settings.arrowRow && symbolPage in 0..2 && out.size >= 2) {
            val arrows = listOf(
                KeySpec(label = "⇤", action = KeyAction.CURSOR_HOME, weight = 1f, isFunctional = true),
                KeySpec(label = "←", action = KeyAction.CURSOR_LEFT, weight = 1.25f, isFunctional = true),
                KeySpec(label = "↑", action = KeyAction.CURSOR_UP, weight = 1.25f, isFunctional = true),
                KeySpec(label = "↓", action = KeyAction.CURSOR_DOWN, weight = 1.25f, isFunctional = true),
                KeySpec(label = "→", action = KeyAction.CURSOR_RIGHT, weight = 1.25f, isFunctional = true),
                KeySpec(label = "⇥", action = KeyAction.CURSOR_END, weight = 1f, isFunctional = true)
            )
            out = out.dropLast(1) + listOf(arrows) + listOf(out.last())
        }
        if (incognitoNow && symbolPage == 0) {
            out = out.map { row ->
                row.map { k -> if (k.action == KeyAction.SPACE) k.copy(label = "🕶 ${k.label}") else k }
            }
        }
        return out
    }

    private fun isEmojiChip(s: String): Boolean = s.isNotEmpty() && s.none { it.isLetterOrDigit() } && s.length <= 12

    /**
     * v1.2.0 extras on top of the normal suggestions:
     * grammar fix first, emoji that keeps your word ("love" → "love ❤️"),
     * Bangla date / month / number converter.
     */
    private fun decorateSuggestions(base: List<String>, beforeText: String, isMathExpr: Boolean): List<String> {
        val raw = composingRaw.toString()
        val out = ArrayList<String>(base)

        // 1. English spelling fix goes first
        if (raw.isNotEmpty() && activeLayout == KeyboardLayoutId.ENGLISH && settings.grammarCheck) {
            com.nox.keyboard.engine.EnglishGrammarFixer.suggestFix(raw)?.let { fix ->
                if (fix != raw) {
                    out.remove(fix)
                    out.add(0, fix)
                }
            }
        }

        // 2. Emoji chips keep the typed word: "love" + ❤️ → "love ❤️ "
        if (raw.isNotEmpty()) {
            out.filter { isEmojiChip(it) }.forEach { emo ->
                specialSuggestions[emo] = {
                    commitComposingIfNeeded(learn = true)
                    currentInputConnection?.commitText(" $emo ", 1)
                    if (canCountStats()) com.nox.keyboard.data.TypingStatsStore.onEmoji(this)
                }
            }
        }

        // 3. Avro (Gboard style): the English word you typed is always one tap away — no layout switch needed
        if (raw.length >= 2 && activeLayout == KeyboardLayoutId.BN_AVRO && raw.all { it in 'a'..'z' || it in 'A'..'Z' }) {
            val english = raw
            if (english !in out) {
                specialSuggestions[english] = {
                    composingRaw.clear()
                    pendingPreKar = null
                    currentInputConnection?.commitText("$english ", 1)
                    lastCommittedWord = english
                    if (canCountStats()) com.nox.keyboard.data.TypingStatsStore.onWord(this)
                }
                // Keep it as the 3rd chip so the Bangla words stay first
                out.add(minOf(2, out.size), english)
            }
        }

        // 4. Bangla converter
        if (settings.banglaConverter) {
            if (raw.isNotEmpty()) {
                val conv = com.nox.keyboard.engine.BanglaConverter.suggestionsFor(raw)
                if (conv.isNotEmpty()) {
                    conv.forEach { c ->
                        specialSuggestions[c] = {
                            composingRaw.clear()
                            pendingPreKar = null
                            currentInputConnection?.commitText("$c ", 1)
                            lastCommittedWord = c
                        }
                    }
                    val insertAt = if (out.isEmpty()) 0 else 1
                    conv.asReversed().forEach { c ->
                        out.remove(c)
                        out.add(insertAt.coerceAtMost(out.size), c)
                    }
                }
            } else if (!isMathExpr) {
                val token = com.nox.keyboard.engine.BanglaConverter.trailingNumber(beforeText)
                val converted = token?.let { com.nox.keyboard.engine.BanglaConverter.convertNumber(it) }
                val tokenIsBangla = token?.any { it in '০'..'৯' } == true
                if (token != null && converted != null && (activeLayout.isBengali || tokenIsBangla)) {
                    specialSuggestions[converted] = {
                        currentInputConnection?.let { ic ->
                            ic.beginBatchEdit()
                            ic.deleteSurroundingText(token.length, 0)
                            ic.commitText(converted, 1)
                            ic.endBatchEdit()
                        }
                    }
                    out.remove(converted)
                    out.add(0, converted)
                }
            }
        }
        return out.distinct().take(4)
    }

    private fun refreshKeyboardUi() {
        val rows = decorateRows(
            BengaliLayouts.buildRows(
                layoutId = activeLayout,
                shifted = shifted || capsLocked,
                symbolPage = symbolPage,
                showNumberRow = settings.numberRow,
                actionLabel = editorActionLabel
            )
        )
        rootContainer?.apply {
            setBackgroundColor(if (floatingMode) 0x00000000 else palette.keyboardBg)
            clipToOutline = false
        }
        resizeTopBar?.apply {
            setBackgroundColor(palette.topBarBg)
            (getChildAt(0) as? TextView)?.apply {
                setTextColor(palette.keyText)
                background = GradientDrawable().apply {
                    setColor(palette.functionalKeyBg)
                    cornerRadius = 14f * resources.displayMetrics.density
                }
            }
            (getChildAt(1) as? TextView)?.setTextColor(palette.actionKeyBg)
            (getChildAt(2) as? TextView)?.apply {
                setTextColor(palette.actionKeyText)
                background = GradientDrawable().apply {
                    setColor(palette.actionKeyBg)
                    cornerRadius = 14f * resources.displayMetrics.density
                }
            }
        }
        floatingHandleBar?.apply {
            setBackgroundColor(palette.topBarBg)
            (getChildAt(0) as? TextView)?.setTextColor(palette.hintText)
            (getChildAt(1) as? TextView)?.apply {
                setTextColor(palette.actionKeyText)
                background = GradientDrawable().apply {
                    setColor(palette.actionKeyBg)
                    cornerRadius = 14f * resources.displayMetrics.density
                }
            }
        }
        rebuildOneHandSideDock()
        applyNavBarThemeCompat()
        topStrip?.applyTheme(palette, activePanel)
        translateBar?.applyTheme(palette)
        keyboardView?.updateState(
            newRows = rows,
            newPalette = palette,
            newSettings = settings,
            isCapsLocked = capsLocked,
            backgroundBitmap = if (settings.themeId == "custom") customBgBitmap else null
        )
    }

    private fun applyNavBarThemeCompat() {
        runCatching {
            val win = window?.window ?: return
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                win.navigationBarColor = palette.keyboardBg
            }
            WindowCompat.getInsetsController(win, win.decorView).isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    private fun loadCustomPhotoIfNeeded(uriStr: String) {
        if (uriStr == lastLoadedPhotoUri) return
        lastLoadedPhotoUri = uriStr
        customBgBitmap?.recycle()
        customBgBitmap = null
        if (uriStr.isBlank()) return
        runCatching {
            val uri = Uri.parse(uriStr)
            contentResolver.openInputStream(uri)?.use { stream ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                customBgBitmap = BitmapFactory.decodeStream(stream, null, opts)
            }
        }
    }

    private fun performHaptic(durationMs: Long) {
        val now = SystemClock.uptimeMillis()
        if (now - lastVibrateAtMs < 14L) return
        lastVibrateAtMs = now
        val ms = durationMs.coerceIn(5L, 60L)
        val vib = cachedVibrator
        if (vib != null && vib.hasVibrator()) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE), attrs)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE), audioAttrs)
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(ms)
                }
                return
            }
        }
        @Suppress("DEPRECATION")
        keyboardView?.performHapticFeedback(
            HapticFeedbackConstants.KEYBOARD_TAP,
            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
        )
    }

    private var voiceLanguageTag: String = "bn-BD"
    private var voiceFallbackTried = false
    private var voiceLiveText = ""

    private fun voiceErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "No internet — Bangla voice needs internet (or the offline Bangla pack in Google app)."
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Didn't catch that. Tap the orb and speak again."
        SpeechRecognizer.ERROR_AUDIO -> "Microphone problem. Try again."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice service is busy. Try again in a moment."
        else -> "Could not hear clearly. Tap to try again."
    }

    private fun startVoiceRecognition(languageTag: String? = null) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            panelHost?.showVoice(palette, "Microphone permission required. Please grant access.", false)
            val intent = Intent(this, VoicePermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            panelHost?.showVoice(palette, "Speech recognition service not available on this device.", false)
            return
        }
        stopVoiceRecognition()
        if (languageTag == null) {
            voiceLanguageTag = if (activeLayout.isBengali) "bn-BD" else "en-US"
            voiceFallbackTried = false
        } else {
            voiceLanguageTag = languageTag
        }
        voiceLiveText = ""
        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(this) }.getOrNull()
        if (recognizer == null) {
            panelHost?.showVoice(palette, "Voice input is unavailable on this device.", false)
            return
        }
        speechRecognizer = recognizer
        val langLabel = if (voiceLanguageTag.startsWith("bn")) "বাংলা" else "English"
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isVoiceListening = true
                panelHost?.showVoice(palette, "Listening… ($langLabel)", true)
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                isVoiceListening = false
                panelHost?.showVoice(palette, "Processing speech…", false)
            }
            override fun onError(error: Int) {
                isVoiceListening = false
                runCatching { currentInputConnection?.finishComposingText() }
                // Some phones don't have bn-BD: retry once with bn-IN (same Bangla language)
                if (voiceLanguageTag == "bn-BD" && !voiceFallbackTried &&
                    (error == SpeechRecognizer.ERROR_CLIENT || error == 12 /* LANGUAGE_NOT_SUPPORTED */ ||
                        error == 13 /* LANGUAGE_UNAVAILABLE */)
                ) {
                    voiceFallbackTried = true
                    serviceScope.launch { startVoiceRecognition("bn-IN") }
                    return
                }
                panelHost?.showVoice(palette, voiceErrorMessage(error), false)
            }
            override fun onResults(results: Bundle?) {
                isVoiceListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                val ic = currentInputConnection
                if (!text.isNullOrBlank()) {
                    if (voiceLiveText.isNotEmpty()) {
                        // Replace the live (grey) text with the final result
                        ic?.setComposingText(text, 1)
                        ic?.finishComposingText()
                        ic?.commitText(" ", 1)
                    } else {
                        commitComposingIfNeeded(learn = false)
                        ic?.commitText("$text ", 1)
                    }
                    panelHost?.showVoice(palette, "✓ $text", false)
                } else {
                    ic?.finishComposingText()
                    panelHost?.showVoice(palette, "No speech detected. Tap to speak.", false)
                }
                voiceLiveText = ""
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    // Words appear in the text box live while you speak
                    if (voiceLiveText.isEmpty()) commitComposingIfNeeded(learn = false)
                    voiceLiveText = partial
                    runCatching { currentInputConnection?.setComposingText(partial, 1) }
                    panelHost?.showVoice(palette, partial, true)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLanguageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, voiceLanguageTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, voiceLanguageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            // Give people time to think between words
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        }
        runCatching { recognizer.startListening(intent) }.onFailure {
            panelHost?.showVoice(palette, "Voice input could not start. Try again.", false)
        }
    }

    private fun stopVoiceRecognition() {
        isVoiceListening = false
        if (voiceLiveText.isNotEmpty()) {
            runCatching { currentInputConnection?.finishComposingText() }
            voiceLiveText = ""
        }
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }
}
