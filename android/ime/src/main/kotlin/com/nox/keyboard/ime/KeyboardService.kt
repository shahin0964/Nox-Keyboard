package com.nox.keyboard.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import com.nox.keyboard.ai.AiActionType
import com.nox.keyboard.ai.AiPrivacyConfig
import com.nox.keyboard.ai.AiWritingResult
import com.nox.keyboard.ai.AiWritingService
import com.nox.keyboard.ai.BackendGatewayAiService
import com.nox.keyboard.clipboard.ClipboardCategory
import com.nox.keyboard.clipboard.ClipboardDatabase
import com.nox.keyboard.clipboard.ClipboardItem
import com.nox.keyboard.clipboard.ClipboardManagerEngine
import com.nox.keyboard.clipboard.ClipboardSensitivityDetector
import com.nox.keyboard.clipboard.RoomClipboardStorage
import com.nox.keyboard.core.analytics.LocalTypingAnalytics
import com.nox.keyboard.core.config.NoxIdentity
import com.nox.keyboard.core.media.EmojiCategory
import com.nox.keyboard.core.media.EmojiHistoryStore
import com.nox.keyboard.core.media.MediaContentCapability
import com.nox.keyboard.core.media.MediaHistoryStore
import com.nox.keyboard.core.media.MediaItem
import com.nox.keyboard.core.media.MediaKind
import com.nox.keyboard.core.media.MediaPrivacyConfig
import com.nox.keyboard.core.media.MediaProvider
import com.nox.keyboard.core.media.MediaResult
import com.nox.keyboard.core.media.SkinToneModifier
import com.nox.keyboard.core.media.TenorMediaProvider
import com.nox.keyboard.core.storage.NoxPreferencesStore
import com.nox.keyboard.core.storage.noxDataStore
import com.nox.keyboard.engine.AsyncSmartTypingEngine
import com.nox.keyboard.engine.TypingContext
import com.nox.keyboard.engine.swipe.KeyCenter
import com.nox.keyboard.engine.swipe.SwipeLanguageSupport
import com.nox.keyboard.engine.swipe.SwipePoint
import com.nox.keyboard.engine.swipe.SwipeWordRecognizer
import com.nox.keyboard.languages.InputMethodKind
import com.nox.keyboard.languages.LanguagePackManager
import com.nox.keyboard.languages.TextComposer
import com.nox.keyboard.themes.ThemeStudioRepository
import com.nox.keyboard.themes.ThemeSyncMode
import com.nox.keyboard.voice.AndroidSpeechVoiceController
import com.nox.keyboard.voice.VoiceRecognitionCallbacks
import com.nox.keyboard.voice.VoiceUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Production Android system keyboard service for Nox Keyboard (`com.nox.keyboard`).
 *
 * Uses pure native Android Views via [NoxKeyboardView], global multilingual composition
 * via [LanguagePackManager], and non-blocking offline smart typing via [AsyncSmartTypingEngine].
 * Never launches a Flutter engine and never logs typed user text.
 */
class KeyboardService : InputMethodService(),
    NoxKeyboardView.KeyboardActionListener,
    VoiceRecognitionCallbacks,
    VoiceTypingPanelView.PanelCallbacks,
    ClipboardPanelView.PanelCallbacks,
    EmojiMediaPanelView.PanelCallbacks,
    AiAssistantPanelView.PanelCallbacks,
    ToolbarMenuPanelView.PanelCallbacks {

    private val stateController = KeyboardStateController()
    private val languageManager = LanguagePackManager()
    private val themeRepository = ThemeStudioRepository()
    private val smartTyping = AsyncSmartTypingEngine()
    private val swipeRecognizer = SwipeWordRecognizer(smartTyping.engine.stores)
    private val swipeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeSwipeJob: Job? = null
    private var lastSwipedCommittedWord: String? = null

    private var voiceController: AndroidSpeechVoiceController? = null
    private var isVoicePanelVisible: Boolean = false

    private var clipboardDatabase: ClipboardDatabase? = null
    private var clipboardEngine: ClipboardManagerEngine? = null
    private val localAnalytics = LocalTypingAnalytics()
    private var isClipboardPanelVisible: Boolean = false
    private var activeClipboardCategory: ClipboardCategory = ClipboardCategory.ALL
    private var displayedClipboardItems: List<ClipboardItem> = emptyList()

    private val emojiHistory = EmojiHistoryStore()
    private val mediaHistory = MediaHistoryStore()
    private val mediaProvider: MediaProvider = TenorMediaProvider()
    private var mediaPrivacyConfig = MediaPrivacyConfig()
    private var isEmojiPanelVisible: Boolean = false
    private var emojiPanelState = EmojiMediaPanelState()

    private val aiWritingService: AiWritingService = BackendGatewayAiService()
    private var aiPrivacyConfig = AiPrivacyConfig()
    private var isAiPanelVisible: Boolean = false
    private var aiPanelState = AiPanelState()
    private var activeAiJob: Job? = null
    private var lastAiSubmittedText: String = ""
    private var isToolsMenuVisible: Boolean = false

    private var activeComposer: TextComposer = languageManager.activePack().composerFactory()
    private var currentCandidates: List<String> = emptyList()
    private val recentCommittedWords = ArrayDeque<String>(4)
    private var previousCharWasSpace: Boolean = false

    private var keyboardView: NoxKeyboardView? = null
    private var feedbackController: KeyFeedbackController? = null

    private var currentInputType: Int = 0
    private var selectionStart: Int = -1
    private var selectionEnd: Int = -1

    override fun onCreate() {
        super.onCreate()
        feedbackController = KeyFeedbackController(this)
        voiceController = AndroidSpeechVoiceController(this, this)
        val clipDb = ClipboardDatabase.create(this)
        clipboardDatabase = clipDb
        clipboardEngine = ClipboardManagerEngine(RoomClipboardStorage(clipDb.clipboardEntryDao())).also { engine ->
            swipeScope.launch { engine.initialize() }
        }
        stateController.reset()
        activeComposer = languageManager.activePack().composerFactory()
        observeDataStorePreferences()
    }

    private fun observeDataStorePreferences() {
        swipeScope.launch {
            noxDataStore.data.collect { prefs ->
                val cfg = stateController.config
                val updatedConfig = cfg.copy(
                    showNumberRow = prefs[NoxPreferencesStore.Keys.SHOW_NUMBER_ROW] ?: cfg.showNumberRow,
                    autoCapitalization = prefs[NoxPreferencesStore.Keys.AUTO_CAPITALIZATION] ?: cfg.autoCapitalization,
                    soundEnabled = prefs[NoxPreferencesStore.Keys.SOUND_ENABLED] ?: cfg.soundEnabled,
                    hapticEnabled = prefs[NoxPreferencesStore.Keys.HAPTIC_ENABLED] ?: cfg.hapticEnabled,
                    swipeConfig = cfg.swipeConfig.copy(
                        enabled = prefs[NoxPreferencesStore.Keys.SWIPE_TYPING_ENABLED] ?: cfg.swipeConfig.enabled,
                        showTrail = prefs[NoxPreferencesStore.Keys.SWIPE_TRAIL_ENABLED] ?: cfg.swipeConfig.showTrail,
                    ),
                )
                stateController.updateConfig(updatedConfig)

                smartTyping.engine.config = smartTyping.engine.config.copy(
                    suggestionsEnabled = prefs[NoxPreferencesStore.Keys.SUGGESTIONS_ENABLED] ?: smartTyping.engine.config.suggestionsEnabled,
                    autocorrectEnabled = prefs[NoxPreferencesStore.Keys.AUTOCORRECT_ENABLED] ?: smartTyping.engine.config.autocorrectEnabled,
                    autoCapitalizationEnabled = prefs[NoxPreferencesStore.Keys.AUTO_CAPITALIZATION] ?: smartTyping.engine.config.autoCapitalizationEnabled,
                    autoPunctuationEnabled = prefs[NoxPreferencesStore.Keys.AUTO_PUNCTUATION_ENABLED] ?: smartTyping.engine.config.autoPunctuationEnabled,
                    personalizationEnabled = prefs[NoxPreferencesStore.Keys.PERSONALIZATION_ENABLED] ?: smartTyping.engine.config.personalizationEnabled,
                )

                clipboardEngine?.let { ce ->
                    ce.config = ce.config.copy(
                        historyEnabled = prefs[NoxPreferencesStore.Keys.CLIPBOARD_HISTORY_ENABLED] ?: ce.config.historyEnabled,
                    )
                }

                localAnalytics.analyticsEnabled =
                    prefs[NoxPreferencesStore.Keys.ANALYTICS_ENABLED] ?: localAnalytics.analyticsEnabled

                mediaPrivacyConfig = mediaPrivacyConfig.copy(
                    onlineMediaEnabled = prefs[NoxPreferencesStore.Keys.ONLINE_MEDIA_ENABLED] ?: mediaPrivacyConfig.onlineMediaEnabled,
                )

                prefs[NoxPreferencesStore.Keys.ACTIVE_LOCALE]?.let { locId ->
                    if (locId != languageManager.activePack().metadata.id && languageManager.setActiveLanguage(locId)) {
                        activeComposer = languageManager.activePack().composerFactory()
                    }
                }

                prefs[NoxPreferencesStore.Keys.ACTIVE_THEME_ID]?.let { themeId ->
                    themeRepository.applyTheme(themeId)
                }
                prefs[NoxPreferencesStore.Keys.THEME_SYNC_MODE]?.let { modeName ->
                    runCatching { ThemeSyncMode.valueOf(modeName) }.getOrNull()?.let { mode ->
                        themeRepository.setSyncMode(mode)
                    }
                }

                withContext(Dispatchers.Main.immediate) {
                    if (keyboardView != null) {
                        renderKeyboard()
                    }
                }
            }
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onComputeInsets(outInsets: Insets?) {
        super.onComputeInsets(outInsets)
        if (outInsets != null && !isFullscreenMode) {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_CONTENT
        }
    }

    override fun onCreateInputView(): View {
        // Guarantee the IME dialog window stays strictly anchored to the bottom of the screen.
        window?.window?.let { win ->
            win.setGravity(Gravity.BOTTOM)
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val feedback = feedbackController ?: KeyFeedbackController(this).also {
            feedbackController = it
        }
        val view = NoxKeyboardView(this, this, feedback)
        keyboardView = view
        renderKeyboard()
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        currentInputType = attribute?.inputType ?: 0
        val profile = EditorInputClassifier.classify(attribute)
        stateController.onStartInput(profile, restarting)
        if (!restarting) {
            smartTyping.cancelPending()
            smartTyping.engine.clearUndoCorrection()
            activeComposer.reset()
            currentCandidates = emptyList()
            recentCommittedWords.clear()
            previousCharWasSpace = false
        }
        selectionStart = attribute?.initialSelStart ?: -1
        selectionEnd = attribute?.initialSelEnd ?: -1
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentInputType = info?.inputType ?: currentInputType
        val profile = EditorInputClassifier.classify(info)
        stateController.onStartInput(profile, restarting)
        selectionStart = info?.initialSelStart ?: selectionStart
        selectionEnd = info?.initialSelEnd ?: selectionEnd
        refreshAutoCap()
        renderKeyboard()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd,
        )
        selectionStart = newSelStart
        selectionEnd = newSelEnd
        if (refreshAutoCap()) {
            renderKeyboard()
        }
    }

    override fun onEvaluateInputViewShown(): Boolean {
        val superResult = super.onEvaluateInputViewShown()
        val config = resources.configuration
        val hasHardwareKeyboard = config.keyboard != Configuration.KEYBOARD_NOKEYS &&
            config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
        if (hasHardwareKeyboard) {
            return false
        }
        return superResult
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        keyboardView?.rerenderForConfigurationChange()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        closeTransientPanels()
        smartTyping.cancelPending()
        flushActiveComposition()
        keyboardView?.stopBackspaceRepeat()
        keyboardView?.dismissAlternativesPopup()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        closeTransientPanels()
        smartTyping.cancelPending()
        flushActiveComposition()
        keyboardView?.stopBackspaceRepeat()
        keyboardView?.dismissAlternativesPopup()
        super.onWindowHidden()
    }

    override fun onFinishInput() {
        closeTransientPanels()
        smartTyping.cancelPending()
        smartTyping.engine.clearUndoCorrection()
        activeComposer.reset()
        currentCandidates = emptyList()
        recentCommittedWords.clear()
        previousCharWasSpace = false
        keyboardView?.stopBackspaceRepeat()
        keyboardView?.dismissAlternativesPopup()
        selectionStart = -1
        selectionEnd = -1
        stateController.reset()
        super.onFinishInput()
    }

    override fun onDestroy() {
        closeTransientPanels()
        voiceController?.release()
        voiceController = null
        clipboardDatabase?.close()
        clipboardDatabase = null
        clipboardEngine = null
        activeSwipeJob?.cancel()
        swipeScope.cancel()
        smartTyping.close()
        activeComposer.reset()
        currentCandidates = emptyList()
        recentCommittedWords.clear()
        lastSwipedCommittedWord = null
        keyboardView?.stopBackspaceRepeat()
        keyboardView?.dismissAlternativesPopup()
        keyboardView?.cancelSwipeGesture()
        keyboardView = null
        feedbackController = null
        super.onDestroy()
    }

    private fun closeTransientPanels() {
        closeVoiceSession()
        activeAiJob?.cancel()
        activeAiJob = null
        lastAiSubmittedText = ""
        isToolsMenuVisible = false
        isAiPanelVisible = false
        isClipboardPanelVisible = false
        isEmojiPanelVisible = false
        aiPanelState = AiPanelState()
    }

    override fun onKeyAction(action: KeyAction) {
        val ic = currentInputConnection
        val pack = languageManager.activePack()
        val isSensitive = stateController.profile.isSensitive
        val useComposer = stateController.mode == KeyboardMode.QWERTY &&
            !isSensitive &&
            (pack.inputMethod != InputMethodKind.DIRECT || stateController.profile.allowPrediction)

        when (action) {
            is KeyAction.Text -> {
                smartTyping.engine.clearUndoCorrection()
                previousCharWasSpace = false

                if (useComposer) {
                    val result = activeComposer.onInput(action.value, pack.dictionary)
                    if (result.committedText.isNotEmpty()) {
                        ic?.commitText(result.committedText, 1)
                        recordRecentWordIfAllowed(result.committedText)
                        requestAsyncSuggestions("")
                    } else if (result.composingText.isNotEmpty()) {
                        ic?.setComposingText(result.composingText, 1)
                        if (pack.inputMethod == InputMethodKind.DIRECT) {
                            requestAsyncSuggestions(result.composingText)
                        } else {
                            currentCandidates = result.candidates
                        }
                    }
                } else {
                    InputConnectionEditor.commitText(ic, action.value)
                }

                val previousShift = stateController.shiftState
                stateController.onTextCommitted(action.value)
                val autoCapChanged = refreshAutoCap()
                if (stateController.shiftState != previousShift || autoCapChanged || useComposer) {
                    renderKeyboard()
                }
            }
            KeyAction.Space -> {
                val composingWord = activeComposer.currentState().composingText
                val boundary = smartTyping.engine.onWordBoundary(
                    context = buildTypingContext(composingWord),
                    separator = " ",
                    dictionary = pack.dictionary,
                    previousCharWasSpace = previousCharWasSpace,
                )

                when {
                    boundary.insertedAutoPunctuation && boundary.replacementText != null -> {
                        ic?.deleteSurroundingText(1, 0)
                        ic?.commitText(boundary.replacementText, 1)
                        previousCharWasSpace = false
                    }
                    useComposer && composingWord.isNotEmpty() -> {
                        val finalWord = boundary.replacementText ?: activeComposer.flush().committedText
                        if (boundary.replacementText != null) {
                            activeComposer.reset()
                        }
                        ic?.commitText("$finalWord ", 1)
                        recordRecentWordIfAllowed(finalWord)
                        previousCharWasSpace = true
                    }
                    else -> {
                        InputConnectionEditor.commitText(ic, " ")
                        previousCharWasSpace = true
                    }
                }

                requestAsyncSuggestions("")
                refreshAutoCap()
                renderKeyboard()
            }
            KeyAction.Backspace -> {
                previousCharWasSpace = false
                val undoRecord = smartTyping.engine.consumeUndoCorrection()
                if (undoRecord != null && !isSensitive) {
                    val toDelete = undoRecord.correctedWord.length + undoRecord.trailingSeparator.length
                    ic?.deleteSurroundingText(toDelete, 0)
                    ic?.commitText(undoRecord.originalWord, 1)
                    renderKeyboard()
                    return
                }

                if (useComposer && activeComposer.currentState().composingText.isNotEmpty()) {
                    val result = activeComposer.onBackspace(pack.dictionary)
                    if (result.composingText.isNotEmpty()) {
                        ic?.setComposingText(result.composingText, 1)
                        if (pack.inputMethod == InputMethodKind.DIRECT) {
                            requestAsyncSuggestions(result.composingText)
                        } else {
                            currentCandidates = result.candidates
                        }
                    } else {
                        ic?.commitText("", 1)
                        currentCandidates = emptyList()
                    }
                    renderKeyboard()
                } else {
                    InputConnectionEditor.deleteBackward(ic, selectionStart, selectionEnd)
                }
                if (refreshAutoCap()) {
                    renderKeyboard()
                }
            }
            KeyAction.UndoAutocorrect -> {
                val undoRecord = smartTyping.engine.consumeUndoCorrection()
                if (undoRecord != null && !isSensitive) {
                    val toDelete = undoRecord.correctedWord.length + undoRecord.trailingSeparator.length
                    ic?.deleteSurroundingText(toDelete, 0)
                    ic?.commitText(undoRecord.originalWord, 1)
                    renderKeyboard()
                }
            }
            is KeyAction.SelectCandidate -> {
                smartTyping.engine.clearUndoCorrection()
                val swipedToReplace = lastSwipedCommittedWord
                lastSwipedCommittedWord = null
                if (swipedToReplace != null && activeComposer.currentState().composingText.isEmpty()) {
                    // Replace previously committed swipe word with the tapped alternative candidate
                    ic?.deleteSurroundingText(swipedToReplace.length, 0)
                    ic?.commitText(action.candidate, 1)
                    recordRecentWordIfAllowed(action.candidate)
                    currentCandidates = emptyList()
                    refreshAutoCap()
                    renderKeyboard()
                } else {
                    val result = activeComposer.onSelectCandidate(action.candidate)
                    val suffix = if (pack.inputMethod == InputMethodKind.PINYIN_IME || pack.inputMethod == InputMethodKind.ROMAJI_IME) "" else " "
                    ic?.commitText(result.committedText + suffix, 1)
                    recordRecentWordIfAllowed(result.committedText)
                    previousCharWasSpace = suffix == " "
                    requestAsyncSuggestions("")
                    refreshAutoCap()
                    renderKeyboard()
                }
            }
            KeyAction.Shift -> {
                stateController.onShiftTap(SystemClock.elapsedRealtime())
                renderKeyboard()
            }
            KeyAction.EditorAction -> {
                flushActiveComposition()
                InputConnectionEditor.performEditorAction(ic, stateController.profile)
                previousCharWasSpace = false
                if (refreshAutoCap()) {
                    renderKeyboard()
                }
            }
            is KeyAction.SwitchMode -> {
                flushActiveComposition()
                stateController.onSwitchMode(action.targetMode)
                renderKeyboard()
            }
            KeyAction.SwitchLanguage -> {
                flushActiveComposition()
                if (languageManager.activePacks().size > 1) {
                    val nextPack = languageManager.switchToNextLanguage()
                    activeComposer = nextPack.composerFactory()
                    currentCandidates = emptyList()
                    renderKeyboard()
                } else {
                    switchToNextKeyboard()
                }
            }
            KeyAction.SwitchIme -> {
                flushActiveComposition()
                switchToNextKeyboard()
            }
            KeyAction.HideKeyboard -> {
                flushActiveComposition()
                requestHideSelf(0)
            }
            KeyAction.CursorLeft -> {
                flushActiveComposition()
                onCursorMove(-1)
            }
            KeyAction.CursorRight -> {
                flushActiveComposition()
                onCursorMove(1)
            }
            KeyAction.CycleAlphaLayout -> {
                flushActiveComposition()
                stateController.cycleAlphaLayout()
                renderKeyboard()
            }
            KeyAction.ToggleNumberRow -> {
                stateController.toggleNumberRow()
                renderKeyboard()
            }
            KeyAction.ToggleOneHanded -> {
                stateController.toggleOneHanded()
                renderKeyboard()
            }
            KeyAction.SwitchOneHandedSide -> {
                stateController.switchOneHandedSide()
                renderKeyboard()
            }
            KeyAction.ToggleFloating -> {
                stateController.toggleFloating()
                renderKeyboard()
            }
            KeyAction.OpenVoiceTyping -> {
                if (!stateController.profile.isSensitive) {
                    flushActiveComposition()
                    isClipboardPanelVisible = false
                    isVoicePanelVisible = true
                    val locale = languageManager.activePack().metadata.localeTag
                    voiceController?.startListening(locale)
                    renderKeyboard()
                }
            }
            KeyAction.OpenClipboard -> {
                flushActiveComposition()
                closeVoiceSession()
                isEmojiPanelVisible = false
                isClipboardPanelVisible = !isClipboardPanelVisible
                if (isClipboardPanelVisible) {
                    syncSystemClipboardIfOptedIn()
                    refreshClipboardList()
                } else {
                    renderKeyboard()
                }
            }
            KeyAction.OpenEmojiPanel -> {
                flushActiveComposition()
                closeVoiceSession()
                isClipboardPanelVisible = false
                isAiPanelVisible = false
                isEmojiPanelVisible = !isEmojiPanelVisible
                if (isEmojiPanelVisible) {
                    syncEmojiPanelCapabilities()
                }
                renderKeyboard()
            }
            KeyAction.OpenAiPanel -> {
                if (!stateController.profile.isSensitive) {
                    flushActiveComposition()
                    closeVoiceSession()
                    isToolsMenuVisible = false
                    isClipboardPanelVisible = false
                    isEmojiPanelVisible = false
                    isAiPanelVisible = !isAiPanelVisible
                    if (!isAiPanelVisible) {
                        activeAiJob?.cancel()
                    } else {
                        aiPanelState = AiPanelState()
                    }
                    renderKeyboard()
                }
            }
            KeyAction.OpenToolsMenu -> {
                flushActiveComposition()
                closeVoiceSession()
                isAiPanelVisible = false
                isClipboardPanelVisible = false
                isEmojiPanelVisible = false
                isToolsMenuVisible = !isToolsMenuVisible
                renderKeyboard()
            }
        }
    }

    override fun onSwitchImeLongPress() {
        showSystemInputMethodPicker()
    }

    override fun onCursorMove(delta: Int) {
        InputConnectionEditor.moveCursor(
            inputConnection = currentInputConnection,
            delta = delta,
            selectionStart = selectionStart,
            selectionEnd = selectionEnd,
        )
    }

    override fun onFloatingPositionChanged(offsetXFraction: Float, offsetYDp: Int) {
        stateController.updateFloatingPosition(offsetXFraction, offsetYDp)
    }

    override fun onSwipeGestureCompleted(points: List<SwipePoint>, keyCenters: List<KeyCenter>) {
        if (stateController.profile.isSensitive || stateController.mode != KeyboardMode.QWERTY) {
            return
        }
        val pack = languageManager.activePack()
        val swipeConfig = stateController.config.swipeConfig
        if (!swipeConfig.enabled || !SwipeLanguageSupport.isSupported(pack.metadata.id)) {
            return
        }

        val prevWord = recentCommittedWords.lastOrNull()
        val currentShift = stateController.shiftState
        activeSwipeJob?.cancel()
        activeSwipeJob = swipeScope.launch {
            val candidates = swipeRecognizer.recognize(
                rawPoints = points,
                keyCenters = keyCenters,
                dictionary = pack.dictionary,
                packId = pack.metadata.id,
                localeTag = pack.metadata.localeTag,
                previousWord = prevWord,
                config = swipeConfig,
                maxCandidates = 5,
            )
            if (candidates.isEmpty()) return@launch

            val topWord = when (currentShift) {
                ShiftState.CAPS_LOCK -> candidates.first().word.uppercase()
                ShiftState.SHIFT_ONCE -> candidates.first().word.replaceFirstChar { it.uppercase() }
                ShiftState.OFF -> candidates.first().word
            }
            val rankedWords = candidates.mapIndexed { idx, c ->
                if (idx == 0) topWord else c.word
            }

            withContext(Dispatchers.Main.immediate) {
                val ic = currentInputConnection ?: return@withContext
                flushActiveComposition()
                val before = ic.getTextBeforeCursor(1, 0)
                val needsLeadingSpace = !before.isNullOrEmpty() && !before.last().isWhitespace()
                val textToInsert = if (needsLeadingSpace) " $topWord" else topWord
                ic.commitText(textToInsert, 1)

                lastSwipedCommittedWord = topWord
                previousCharWasSpace = false
                recordRecentWordIfAllowed(topWord)
                stateController.onTextCommitted(topWord)
                currentCandidates = rankedWords
                refreshAutoCap()
                renderKeyboard()
            }
        }
    }

    private fun buildTypingContext(currentWord: String): TypingContext {
        val pack = languageManager.activePack()
        return TypingContext(
            localeTag = pack.metadata.localeTag,
            currentWord = currentWord,
            previousWords = recentCommittedWords.toList(),
            isSensitiveField = stateController.profile.isSensitive,
            allowPrediction = stateController.profile.allowPrediction,
        )
    }

    private fun requestAsyncSuggestions(currentWord: String) {
        val pack = languageManager.activePack()
        smartTyping.requestSuggestions(
            context = buildTypingContext(currentWord),
            dictionary = pack.dictionary,
        ) { scored ->
            currentCandidates = scored.map { it.text }
            renderKeyboard()
        }
    }

    private fun recordRecentWordIfAllowed(word: String) {
        if (stateController.profile.isSensitive) return
        val clean = word.trim()
        if (clean.isEmpty()) return
        if (recentCommittedWords.size >= 3) {
            recentCommittedWords.removeFirst()
        }
        recentCommittedWords.addLast(clean)
        val dayKey = (System.currentTimeMillis() / 86_400_000L).toString()
        localAnalytics.recordWordCommitted(
            dayKey = dayKey,
            localeTag = languageManager.activePack().metadata.localeTag,
            nowEpochMs = System.currentTimeMillis(),
            isSensitiveField = stateController.profile.isSensitive,
        )
    }

    private fun flushActiveComposition() {
        val pending = activeComposer.flush().committedText
        if (pending.isNotEmpty()) {
            currentInputConnection?.commitText(pending, 1)
            recordRecentWordIfAllowed(pending)
        }
        currentCandidates = emptyList()
    }

    private fun refreshAutoCap(): Boolean {
        val ic = currentInputConnection ?: return false
        val capsMode = ic.getCursorCapsMode(currentInputType)
        return stateController.evaluateAutoCap(capsMode)
    }

    private fun switchToNextKeyboard() {
        val switched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            switchToNextInputMethod(false)
        } else {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            @Suppress("DEPRECATION")
            val token = window?.window?.attributes?.token
            if (imm != null && token != null) {
                @Suppress("DEPRECATION")
                imm.switchToNextInputMethod(token, false)
            } else {
                false
            }
        }
        if (!switched) {
            showSystemInputMethodPicker()
        }
    }

    private fun showSystemInputMethodPicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    // --- VoiceRecognitionCallbacks & VoiceTypingPanelView.PanelCallbacks ---

    override fun onPartialTranscript(text: String) {
        if (!stateController.profile.isSensitive && text.isNotEmpty()) {
            currentInputConnection?.setComposingText(text, 1)
        }
    }

    override fun onFinalTranscript(text: String) {
        if (stateController.profile.isSensitive || text.isEmpty()) return
        val ic = currentInputConnection
        val before = ic?.getTextBeforeCursor(1, 0)
        val needsLeadingSpace = !before.isNullOrEmpty() && !before.last().isWhitespace()
        val toCommit = if (needsLeadingSpace) " $text" else text
        ic?.commitText(toCommit, 1)
        // Return to keyboard immediately so user can manually edit/correct recognized text.
        isVoicePanelVisible = false
        refreshAutoCap()
        renderKeyboard()
    }

    override fun onStateChanged(state: VoiceUiState) {
        if (isVoicePanelVisible) {
            renderKeyboard()
        }
    }

    override fun onMicPermissionRequired() {
        val intent = Intent().apply {
            setClassName(NoxIdentity.PACKAGE_NAME, "${NoxIdentity.PACKAGE_NAME}.VoicePermissionActivity")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    override fun onVoiceStart() {
        if (!stateController.profile.isSensitive) {
            voiceController?.startListening(languageManager.activePack().metadata.localeTag)
        }
    }

    override fun onVoicePause() {
        voiceController?.pauseListening()
    }

    override fun onVoiceStop() {
        voiceController?.stopListening()
    }

    override fun onVoiceCancel() {
        voiceController?.cancelListening()
        currentInputConnection?.setComposingText("", 1)
        isVoicePanelVisible = false
        renderKeyboard()
    }

    override fun onVoiceSwitchLanguage() {
        voiceController?.cancelListening()
        if (languageManager.activePacks().size > 1) {
            val next = languageManager.switchToNextLanguage()
            activeComposer = next.composerFactory()
            voiceController?.startListening(next.metadata.localeTag)
            renderKeyboard()
        }
    }

    override fun onVoiceClose() {
        closeVoiceSession()
        renderKeyboard()
    }

    private fun closeVoiceSession() {
        if (isVoicePanelVisible) {
            voiceController?.cancelListening()
            isVoicePanelVisible = false
        }
    }

    // --- ClipboardPanelView.PanelCallbacks ---

    override fun onClipboardToggleHistory() {
        val engine = clipboardEngine ?: return
        engine.config = engine.config.copy(historyEnabled = !engine.config.historyEnabled)
        if (engine.config.historyEnabled) {
            syncSystemClipboardIfOptedIn()
        }
        refreshClipboardList()
    }

    override fun onClipboardSelectCategory(category: ClipboardCategory) {
        activeClipboardCategory = category
        refreshClipboardList()
    }

    override fun onClipboardQuickPaste(item: ClipboardItem) {
        InputConnectionEditor.commitText(currentInputConnection, item.text)
        val engine = clipboardEngine ?: return
        swipeScope.launch {
            engine.markUsed(item.id)
            withContext(Dispatchers.Main.immediate) {
                refreshClipboardList()
            }
        }
    }

    override fun onClipboardTogglePin(item: ClipboardItem) {
        val engine = clipboardEngine ?: return
        swipeScope.launch {
            engine.setPinned(item.id, !item.isPinned)
            withContext(Dispatchers.Main.immediate) {
                refreshClipboardList()
            }
        }
    }

    override fun onClipboardDelete(item: ClipboardItem) {
        val engine = clipboardEngine ?: return
        swipeScope.launch {
            engine.deleteEntry(item.id)
            withContext(Dispatchers.Main.immediate) {
                refreshClipboardList()
            }
        }
    }

    override fun onClipboardClearHistory() {
        val engine = clipboardEngine ?: return
        swipeScope.launch {
            engine.clearUnpinned()
            withContext(Dispatchers.Main.immediate) {
                refreshClipboardList()
            }
        }
    }

    override fun onTextToolSelectAll() {
        InputConnectionEditor.performSelectAll(currentInputConnection)
    }

    override fun onTextToolCopy() {
        InputConnectionEditor.performCopy(currentInputConnection)
        syncSystemClipboardIfOptedIn()
    }

    override fun onTextToolCut() {
        InputConnectionEditor.performCut(currentInputConnection)
        syncSystemClipboardIfOptedIn()
    }

    override fun onTextToolPaste() {
        InputConnectionEditor.performPaste(currentInputConnection)
    }

    override fun onTextToolCursorMove(delta: Int) {
        onCursorMove(delta)
    }

    override fun onClipboardClose() {
        isClipboardPanelVisible = false
        renderKeyboard()
    }

    private fun syncSystemClipboardIfOptedIn() {
        val engine = clipboardEngine ?: return
        if (!engine.config.historyEnabled || stateController.profile.isSensitive) return
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return
        val isMarkedSensitive = ClipboardSensitivityDetector.isMarkedSensitiveByAndroid(clip.description)
        val text = clip.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        if (text.isBlank()) return
        swipeScope.launch {
            engine.captureText(
                rawText = text,
                isMarkedSensitiveByOs = isMarkedSensitive,
                isActiveFieldSensitive = stateController.profile.isSensitive,
            )
            withContext(Dispatchers.Main.immediate) {
                if (isClipboardPanelVisible) refreshClipboardList()
            }
        }
    }

    private fun refreshClipboardList() {
        val engine = clipboardEngine ?: return
        swipeScope.launch {
            val items = engine.search(query = "", category = activeClipboardCategory)
            withContext(Dispatchers.Main.immediate) {
                displayedClipboardItems = items
                renderKeyboard()
            }
        }
    }

    // --- EmojiMediaPanelView.PanelCallbacks ---

    override fun onSelectTab(tab: MediaPanelTab) {
        emojiPanelState = emojiPanelState.copy(activeTab = tab, statusBanner = null)
        if (tab == MediaPanelTab.GIF) {
            loadOnlineMedia(MediaKind.GIF)
        } else if (tab == MediaPanelTab.STICKER) {
            loadOnlineMedia(MediaKind.STICKER)
        } else {
            renderKeyboard()
        }
    }

    override fun onSelectEmojiCategory(category: EmojiCategory) {
        emojiPanelState = emojiPanelState.copy(
            emojiCategory = category,
            recentEmojis = emojiHistory.recentEmojis(),
            favoriteEmojis = emojiHistory.favoriteEmojis(),
            statusBanner = null,
        )
        renderKeyboard()
    }

    override fun onSelectSkinTone(tone: SkinToneModifier) {
        emojiPanelState = emojiPanelState.copy(skinTone = tone, statusBanner = null)
        renderKeyboard()
    }

    override fun onInsertEmoji(unicode: String) {
        InputConnectionEditor.commitText(currentInputConnection, unicode)
        emojiHistory.recordUsed(unicode)
        emojiPanelState = emojiPanelState.copy(recentEmojis = emojiHistory.recentEmojis())
    }

    override fun onToggleFavoriteEmoji(unicode: String) {
        val added = emojiHistory.toggleFavorite(unicode)
        emojiPanelState = emojiPanelState.copy(
            favoriteEmojis = emojiHistory.favoriteEmojis(),
            statusBanner = if (added) "Added $unicode to Favorites" else "Removed $unicode from Favorites",
        )
        renderKeyboard()
    }

    override fun onInsertKaomoji(text: String) {
        InputConnectionEditor.commitText(currentInputConnection, text)
    }

    override fun onSelectMediaItem(item: MediaItem) {
        val committed = MediaContentCapability.commitRichMedia(
            inputConnection = currentInputConnection,
            editorInfo = currentInputEditorInfo,
            contentUri = Uri.parse(item.contentUrl),
            mimeType = item.mimeType,
            description = item.title.ifBlank { item.kind.name },
            linkUri = Uri.parse(item.contentUrl),
        )
        if (committed) {
            mediaHistory.recordUsed(item)
            emojiPanelState = emojiPanelState.copy(
                recentMedia = mediaHistory.recentByKind(item.kind),
                statusBanner = null,
            )
        } else {
            emojiPanelState = emojiPanelState.copy(
                statusBanner = "Target app declined ${item.mimeType} insertion.",
            )
        }
        renderKeyboard()
    }

    override fun onRetryMediaLoad(kind: MediaKind) {
        loadOnlineMedia(kind)
    }

    override fun onBackspaceFromPanel() {
        InputConnectionEditor.deleteBackward(currentInputConnection, selectionStart, selectionEnd)
    }

    override fun onCloseEmojiPanel() {
        isEmojiPanelVisible = false
        renderKeyboard()
    }

    private fun syncEmojiPanelCapabilities() {
        val info = currentInputEditorInfo
        emojiPanelState = emojiPanelState.copy(
            recentEmojis = emojiHistory.recentEmojis(),
            favoriteEmojis = emojiHistory.favoriteEmojis(),
            targetSupportsGif = MediaContentCapability.supportsMimeType(info, MediaKind.GIF.mimeType),
            targetSupportsSticker = MediaContentCapability.supportsMimeType(info, MediaKind.STICKER.mimeType),
            statusBanner = null,
        )
    }

    private fun loadOnlineMedia(kind: MediaKind) {
        emojiPanelState = emojiPanelState.copy(isMediaLoading = true, statusBanner = null)
        renderKeyboard()
        swipeScope.launch {
            val result = mediaProvider.featured(kind, mediaPrivacyConfig)
            withContext(Dispatchers.Main.immediate) {
                emojiPanelState = emojiPanelState.copy(
                    isMediaLoading = false,
                    mediaResult = result,
                    recentMedia = mediaHistory.recentByKind(kind),
                )
                renderKeyboard()
            }
        }
    }

    // --- AiAssistantPanelView.PanelCallbacks ---

    override fun onAiActionSelected(action: AiActionType) {
        if (stateController.profile.isSensitive) {
            aiPanelState = AiPanelState(selectedAction = action, result = AiWritingResult.BlockedSensitiveField)
            renderKeyboard()
            return
        }

        val ic = currentInputConnection
        val selected = ic?.getSelectedText(0)?.toString().orEmpty()
        val sourceText = if (selected.isNotBlank()) {
            selected
        } else {
            ic?.getTextBeforeCursor(1000, 0)?.toString().orEmpty()
        }
        lastAiSubmittedText = sourceText
        launchAiRequest(action, sourceText)
    }

    override fun onAiCancelRequest() {
        activeAiJob?.cancel()
        activeAiJob = null
        aiPanelState = aiPanelState.copy(isProcessing = false, result = AiWritingResult.Cancelled)
        renderKeyboard()
    }

    override fun onAiRetryRequest() {
        val action = aiPanelState.selectedAction ?: return
        launchAiRequest(action, lastAiSubmittedText)
    }

    override fun onAiInsertResult(text: String) {
        InputConnectionEditor.commitText(currentInputConnection, text)
        isAiPanelVisible = false
        aiPanelState = AiPanelState()
        renderKeyboard()
    }

    override fun onAiReplaceWithResult(text: String) {
        val ic = currentInputConnection
        val selected = ic?.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText(text, 1)
        } else if (lastAiSubmittedText.isNotEmpty()) {
            ic?.deleteSurroundingText(lastAiSubmittedText.length, 0)
            ic?.commitText(text, 1)
        } else {
            ic?.commitText(text, 1)
        }
        isAiPanelVisible = false
        aiPanelState = AiPanelState()
        renderKeyboard()
    }

    override fun onAiCopyResult(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Nox AI Result", text))
        isAiPanelVisible = false
        aiPanelState = AiPanelState()
        renderKeyboard()
    }

    override fun onAiClosePanel() {
        activeAiJob?.cancel()
        activeAiJob = null
        isAiPanelVisible = false
        aiPanelState = AiPanelState()
        renderKeyboard()
    }

    private fun launchAiRequest(action: AiActionType, sourceText: String) {
        activeAiJob?.cancel()
        aiPanelState = AiPanelState(selectedAction = action, isProcessing = true, result = null)
        renderKeyboard()

        val locale = languageManager.activePack().metadata.localeTag
        val sensitive = stateController.profile.isSensitive
        activeAiJob = swipeScope.launch {
            val result = aiWritingService.execute(
                action = action,
                sourceText = sourceText,
                isSensitiveField = sensitive,
                config = aiPrivacyConfig,
                sourceLocale = locale,
            )
            withContext(Dispatchers.Main.immediate) {
                aiPanelState = AiPanelState(
                    selectedAction = action,
                    isProcessing = false,
                    result = result,
                )
                renderKeyboard()
            }
        }
    }

    // --- ToolbarMenuPanelView.PanelCallbacks ---

    override fun onSelectMenuTool(tool: ToolbarMenuTool) {
        isToolsMenuVisible = false
        when (tool) {
            ToolbarMenuTool.EMOJI -> {
                isEmojiPanelVisible = true
                emojiPanelState = emojiPanelState.copy(activeTab = MediaPanelTab.EMOJI)
                syncEmojiPanelCapabilities()
                renderKeyboard()
            }
            ToolbarMenuTool.GIF -> {
                isEmojiPanelVisible = true
                syncEmojiPanelCapabilities()
                onSelectTab(MediaPanelTab.GIF)
            }
            ToolbarMenuTool.STICKERS -> {
                isEmojiPanelVisible = true
                syncEmojiPanelCapabilities()
                onSelectTab(MediaPanelTab.STICKER)
            }
            ToolbarMenuTool.CLIPBOARD, ToolbarMenuTool.TEXT_TOOLS -> {
                isClipboardPanelVisible = true
                syncSystemClipboardIfOptedIn()
                refreshClipboardList()
            }
            ToolbarMenuTool.TRANSLATE -> {
                if (!stateController.profile.isSensitive) {
                    isAiPanelVisible = true
                    onAiActionSelected(AiActionType.TRANSLATE)
                }
            }
            ToolbarMenuTool.AI_ASSISTANT -> {
                if (!stateController.profile.isSensitive) {
                    isAiPanelVisible = true
                    aiPanelState = AiPanelState()
                    renderKeyboard()
                }
            }
            ToolbarMenuTool.VOICE_TYPING -> {
                onKeyAction(KeyAction.OpenVoiceTyping)
            }
            ToolbarMenuTool.DICTIONARY, ToolbarMenuTool.SETTINGS -> {
                val intent = Intent().apply {
                    setClassName(NoxIdentity.PACKAGE_NAME, "${NoxIdentity.PACKAGE_NAME}.MainActivity")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { startActivity(intent) }
                renderKeyboard()
            }
        }
    }

    override fun onCloseMenu() {
        isToolsMenuVisible = false
        renderKeyboard()
    }

    private fun renderKeyboard() {
        val systemIsDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val activeTheme = themeRepository.resolveActiveTheme(systemIsDark)
        keyboardView?.setActiveTheme(activeTheme)

        val activePack = languageManager.activePack()
        if (isToolsMenuVisible) {
            keyboardView?.renderToolsMenuPanel(stateController.profile.isSensitive, this)
            return
        }
        if (isAiPanelVisible && !stateController.profile.isSensitive) {
            keyboardView?.renderAiPanel(aiPanelState, this)
            return
        }
        if (isEmojiPanelVisible) {
            keyboardView?.renderEmojiMediaPanel(emojiPanelState, this)
            return
        }
        if (isClipboardPanelVisible) {
            keyboardView?.renderClipboardPanel(
                items = displayedClipboardItems,
                historyEnabled = clipboardEngine?.config?.historyEnabled == true,
                activeCategory = activeClipboardCategory,
                panelCallbacks = this,
            )
            return
        }
        if (isVoicePanelVisible && !stateController.profile.isSensitive) {
            val voiceState = voiceController?.uiState?.value ?: VoiceUiState()
            keyboardView?.renderVoicePanel(
                state = voiceState,
                languageDisplayName = activePack.metadata.nativeName,
                panelCallbacks = this,
            )
            return
        }
        val rows = KeyboardLayoutBuilder.buildRows(
            mode = stateController.mode,
            shiftState = stateController.shiftState,
            profile = stateController.profile,
            config = stateController.config,
            languagePack = activePack,
        )
        val undoLabel = if (stateController.profile.isSensitive) {
            null
        } else {
            smartTyping.engine.lastAutocorrect?.originalWord
        }
        val allowSwipe = !stateController.profile.isSensitive &&
            stateController.mode == KeyboardMode.QWERTY &&
            stateController.config.swipeConfig.enabled &&
            SwipeLanguageSupport.isSupported(activePack.metadata.id)

        keyboardView?.render(
            rows = rows,
            isSensitiveField = stateController.profile.isSensitive,
            config = stateController.config,
            candidates = if (stateController.profile.isSensitive) emptyList() else currentCandidates,
            undoLabel = undoLabel,
            allowSwipeGesture = allowSwipe,
            languageLabel = activePack.metadata.nativeName,
        )
    }
}
