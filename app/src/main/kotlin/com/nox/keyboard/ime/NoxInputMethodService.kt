package com.nox.keyboard.ime

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.nox.keyboard.data.ClipboardStore
import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette
import com.nox.keyboard.data.UserDictionaryStore
import com.nox.keyboard.engine.AvroPhoneticEngine
import com.nox.keyboard.engine.BengaliLayouts
import com.nox.keyboard.engine.SuggestionEngine
import com.nox.keyboard.engine.TranslateEngine
import com.nox.keyboard.ui.MainActivity
import com.nox.keyboard.ui.VoicePermissionActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NoxInputMethodService : InputMethodService(),
    NoxCanvasKeyboardView.Listener,
    TopStripView.Listener,
    ToolsPanelHost.Listener,
    TranslateBarView.Listener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var prefsRepo: NoxPreferencesRepository
    private lateinit var userDictStore: UserDictionaryStore
    private lateinit var clipboardStore: ClipboardStore
    private lateinit var suggestionEngine: SuggestionEngine

    private var rootContainer: LinearLayout? = null
    private var topStrip: TopStripView? = null
    private var translateBar: TranslateBarView? = null
    private var keyboardView: NoxCanvasKeyboardView? = null
    private var panelHost: ToolsPanelHost? = null

    private var isTranslateMode: Boolean = false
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
    private var symbolPage: Int = 0 // 0=alpha, 1=?123, 2==\<, 3=numpad
    private var activePanel: ToolPanelType = ToolPanelType.NONE

    private var isSensitiveField: Boolean = false
    private var editorActionLabel: String = "↵"
    private var currentImeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED
    private var oneHandedMode: Boolean = false
    private var floatingMode: Boolean = false

    // Composing state (Avro phonetic raw Latin buffer OR direct word buffer)
    private val composingRaw = StringBuilder()
    private var lastCommittedWord: String = ""
    // Jatiyo smart pre-kar buffer (e.g. pressing ি before consonant)
    private var pendingPreKar: String? = null

    private var clipboardManager: ClipboardManager? = null
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!settings.clipboardEnabled || isSensitiveField) return@OnPrimaryClipChangedListener
        val clip = clipboardManager?.primaryClip ?: return@OnPrimaryClipChangedListener
        if (clip.itemCount > 0) {
            val txt = clip.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
            if (txt.isNotBlank()) {
                clipboardStore.addClip(txt)
                if (activePanel == ToolPanelType.CLIPBOARD) {
                    panelHost?.showClipboard(palette, clipboardStore.getAllClips(settings.clipboardRetentionHours), true)
                }
            }
        }
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var isVoiceListening: Boolean = false

    override fun onCreate() {
        super.onCreate()
        prefsRepo = NoxPreferencesRepository(this)
        userDictStore = UserDictionaryStore(this)
        clipboardStore = ClipboardStore(this)
        suggestionEngine = SuggestionEngine(userDictStore)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipboardListener) }

        serviceScope.launch {
            prefsRepo.settingsFlow.collectLatest { updated ->
                settings = updated
                val enabled = updated.enabledLayouts()
                activeLayout = if (updated.activeLayout in enabled) updated.activeLayout else enabled.first()
                palette = NoxThemeCatalog.resolve(this@NoxInputMethodService, updated)
                loadCustomPhotoIfNeeded(updated.customPhotoUri)
                refreshKeyboardUi()
            }
        }
    }

    override fun onDestroy() {
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipboardListener) }
        stopVoiceRecognition()
        keyboardView?.dismissPopups()
        customBgBitmap?.recycle()
        customBgBitmap = null
        userDictStore.close()
        clipboardStore.close()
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

        val strip = TopStripView(this).apply {
            listener = this@NoxInputMethodService
        }
        val tBar = TranslateBarView(this).apply {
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

        root.addView(strip)
        root.addView(tBar)
        root.addView(kb)
        root.addView(host)

        val density = resources.displayMetrics.density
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
        topStrip = strip
        translateBar = tBar
        keyboardView = kb
        panelHost = host

        palette = NoxThemeCatalog.resolve(this, settings)
        refreshKeyboardUi()
        return root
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

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        window?.window?.setGravity(Gravity.BOTTOM)
        composingRaw.clear()
        pendingPreKar = null
        activePanel = ToolPanelType.NONE

        val inputType = info?.inputType ?: InputType.TYPE_CLASS_TEXT
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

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
        refreshKeyboardUi()
        updateSuggestions()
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
        commitComposingIfNeeded(learn = false)
        keyboardView?.dismissPopups()
        stopVoiceRecognition()
        activePanel = ToolPanelType.NONE
        super.onFinishInputView(finishingInput)
    }

    // ==================== NoxCanvasKeyboardView.Listener ====================

    override fun onKeyOutput(text: String) {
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
                if (isTranslateMode) {
                    handleTranslateBackspace()
                    return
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
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val fx = if (isFunctional) AudioManager.FX_KEYPRESS_DELETE else AudioManager.FX_KEYPRESS_STANDARD
            val vol = (settings.soundVolumePercent.coerceIn(5, 100) / 100f)
            am?.playSoundEffect(fx, vol)
        }
    }

    override fun onLongPressEmojiKey() {
        openPanel(ToolPanelType.EMOJI)
    }

    // ==================== TopStripView.Listener ====================

    override fun onSuggestionClicked(word: String) {
        val ic = currentInputConnection ?: return
        composingRaw.clear()
        pendingPreKar = null
        ic.commitText("$word ", 1)
        lastCommittedWord = word
        if (!isSensitiveField && settings.learnUserWords) {
            userDictStore.learnWord(word)
        }
        shifted = shouldAutoCapitalize()
        refreshKeyboardUi()
        updateSuggestions()
    }

    override fun onTogglePanel(panel: ToolPanelType) {
        onKeyFeedback(true)
        val next = if (activePanel == panel) ToolPanelType.NONE else panel
        openPanel(next)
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
        applyKeyboardLayoutMode()
        openPanel(ToolPanelType.NONE)
        topStrip?.showStatusPill(if (oneHandedMode) "One-handed: ON" else "One-handed: OFF")
    }

    override fun onToggleFloating() {
        onKeyFeedback(true)
        floatingMode = !floatingMode
        if (floatingMode) oneHandedMode = false
        applyKeyboardLayoutMode()
        openPanel(ToolPanelType.NONE)
        topStrip?.showStatusPill(if (floatingMode) "Floating: ON" else "Floating: OFF")
    }

    override fun onCycleResize() {
        onKeyFeedback(true)
        val nextScale = when {
            settings.heightScalePercent < 95 -> 100
            settings.heightScalePercent < 110 -> 115
            settings.heightScalePercent < 122 -> 125
            else -> 90
        }
        settings = settings.copy(heightScalePercent = nextScale)
        openPanel(ToolPanelType.NONE)
        refreshKeyboardUi()
        keyboardView?.requestLayout()
        rootContainer?.requestLayout()
        topStrip?.showStatusPill("Height: $nextScale%")
        serviceScope.launch {
            prefsRepo.updateInt(NoxPreferencesRepository.Keys.HEIGHT_SCALE, nextScale)
        }
    }

    override fun onUndo() {
        onKeyFeedback(true)
        val ic = currentInputConnection
        if (ic != null) {
            val now = android.os.SystemClock.uptimeMillis()
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON))
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON))
        }
        openPanel(ToolPanelType.NONE)
        topStrip?.showStatusPill("Undo")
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
        val kb = keyboardView ?: return
        val density = resources.displayMetrics.density
        val lp = kb.layoutParams as? LinearLayout.LayoutParams ?: return
        val screenW = resources.displayMetrics.widthPixels
        when {
            oneHandedMode -> {
                lp.width = (screenW * 0.82f).toInt()
                lp.gravity = Gravity.END
                lp.setMargins(0, 0, (6 * density).toInt(), 0)
            }
            floatingMode -> {
                lp.width = (screenW * 0.88f).toInt()
                lp.gravity = Gravity.CENTER_HORIZONTAL
                lp.setMargins(0, 0, 0, (12 * density).toInt())
            }
            else -> {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                lp.gravity = Gravity.CENTER_HORIZONTAL
                lp.setMargins(0, 0, 0, 0)
            }
        }
        kb.layoutParams = lp
        kb.requestLayout()
        kb.invalidate()
        rootContainer?.requestLayout()
    }

    override fun onInsertText(text: String) {
        commitComposingIfNeeded(learn = false)
        currentInputConnection?.commitText(text, 1)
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

    override fun onToggleClipboardPin(id: Long) {
        clipboardStore.togglePin(id)
        panelHost?.showClipboard(palette, clipboardStore.getAllClips(settings.clipboardRetentionHours), settings.clipboardEnabled)
    }

    override fun onDeleteClipboardItem(id: Long) {
        clipboardStore.deleteClip(id)
        panelHost?.showClipboard(palette, clipboardStore.getAllClips(settings.clipboardRetentionHours), settings.clipboardEnabled)
    }

    override fun onClearClipboard() {
        clipboardStore.clearUnpinned()
        panelHost?.showClipboard(palette, clipboardStore.getAllClips(settings.clipboardRetentionHours), settings.clipboardEnabled)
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
        if (panel == ToolPanelType.TRANSLATE) {
            openTranslateMode()
            return
        }
        if (isTranslateMode) {
            closeTranslateMode(commit = true)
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
                ToolPanelType.MENU -> host.showMenu(palette, activeLayout, oneHandedMode, floatingMode)
                ToolPanelType.EMOJI -> host.showEmoji(palette)
                ToolPanelType.TRANSLATE -> host.showTranslate(palette, activeLayout)
                ToolPanelType.CLIPBOARD -> {
                    runCatching {
                        if (settings.clipboardEnabled && !isSensitiveField) {
                            val clip = clipboardManager?.primaryClip
                            if (clip != null && clip.itemCount > 0) {
                                val latest = clip.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
                                if (latest.isNotBlank()) clipboardStore.addClip(latest)
                            }
                        }
                        val items = clipboardStore.getAllClips(settings.clipboardRetentionHours)
                        host.showClipboard(palette, items, settings.clipboardEnabled)
                    }.onFailure {
                        host.showClipboard(palette, emptyList(), settings.clipboardEnabled)
                    }
                }
                ToolPanelType.TEXT_EDIT -> host.showTextEdit(palette)
                ToolPanelType.VOICE -> {
                    host.showVoice(palette, "Tap the 3D orb to speak (${activeLayout.spaceLabel})", false)
                    startVoiceRecognition()
                }
                ToolPanelType.NONE -> Unit
            }
        }
        rootContainer?.apply {
            setBackgroundColor(palette.keyboardBg)
            clipToOutline = false
        }
        @Suppress("DEPRECATION")
        runCatching { window?.window?.navigationBarColor = palette.keyboardBg }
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

    private fun commitComposingIfNeeded(learn: Boolean) {
        val ic = currentInputConnection ?: return
        if (pendingPreKar != null) {
            ic.commitText(pendingPreKar, 1)
            pendingPreKar = null
        }
        if (composingRaw.isEmpty()) return
        val raw = composingRaw.toString()
        composingRaw.clear()
        val finalWord = if (activeLayout == KeyboardLayoutId.BN_AVRO) {
            AvroPhoneticEngine.transliterate(raw)
        } else {
            raw
        }
        ic.commitText(finalWord, 1)
        lastCommittedWord = finalWord
        if (learn && !isSensitiveField && settings.learnUserWords) {
            userDictStore.learnWord(finalWord)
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
        if (!settings.showSuggestions || isSensitiveField || activePanel != ToolPanelType.NONE) {
            strip.showSuggestions(emptyList())
            return
        }
        val words = suggestionEngine.getSuggestions(
            composingRaw = composingRaw.toString(),
            previousWord = lastCommittedWord,
            layoutId = activeLayout,
            allowNextWord = settings.nextWordPrediction
        )
        strip.showSuggestions(words)
    }

    private fun refreshKeyboardUi() {
        val rows = BengaliLayouts.buildRows(
            layoutId = activeLayout,
            shifted = shifted || capsLocked,
            symbolPage = symbolPage,
            showNumberRow = settings.numberRow,
            actionLabel = editorActionLabel
        )
        rootContainer?.apply {
            setBackgroundColor(palette.keyboardBg)
            clipToOutline = false
        }
        @Suppress("DEPRECATION")
        runCatching { window?.window?.navigationBarColor = palette.keyboardBg }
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
        val ms = durationMs.coerceIn(5L, 60L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(ms)
                }
            }
        }
    }

    private fun startVoiceRecognition() {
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
        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(this) }.getOrNull()
        if (recognizer == null) {
            panelHost?.showVoice(palette, "Voice input is unavailable on this device.", false)
            return
        }
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isVoiceListening = true
                panelHost?.showVoice(palette, "Listening (${activeLayout.spaceLabel})…", true)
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
                panelHost?.showVoice(palette, "Could not hear clearly. Tap to try again.", false)
            }
            override fun onResults(results: Bundle?) {
                isVoiceListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    commitComposingIfNeeded(learn = false)
                    currentInputConnection?.commitText("$text ", 1)
                    panelHost?.showVoice(palette, "Inserted: \"$text\"", false)
                } else {
                    panelHost?.showVoice(palette, "No speech detected. Tap to speak.", false)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    panelHost?.showVoice(palette, partial, true)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (activeLayout.isBengali) "bn-BD" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { recognizer.startListening(intent) }
    }

    private fun stopVoiceRecognition() {
        isVoiceListening = false
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }
}
