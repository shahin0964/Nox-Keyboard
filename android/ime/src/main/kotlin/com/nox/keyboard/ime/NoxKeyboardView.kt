package com.nox.keyboard.ime

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.nox.keyboard.clipboard.ClipboardCategory
import com.nox.keyboard.clipboard.ClipboardItem
import com.nox.keyboard.engine.swipe.KeyCenter
import com.nox.keyboard.engine.swipe.SwipePoint
import com.nox.keyboard.themes.KeyPressAnimation
import com.nox.keyboard.themes.NoxDesignTokens
import com.nox.keyboard.themes.NoxFontFamily
import com.nox.keyboard.themes.NoxThemePalette
import com.nox.keyboard.themes.NoxThemeSpec
import com.nox.keyboard.themes.SafeBackgroundImageLoader
import com.nox.keyboard.voice.VoiceUiState
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure native Android View keyboard renderer (Patch 03).
 *
 * Supports QWERTY/AZERTY/QWERTZ/Alphabet, optional number row, long-press alternatives popup,
 * customizable toolbar, cursor controls, one-handed mode, draggable floating mode,
 * orientation/tablet responsive scaling, sound/haptic feedback, and edge-to-edge WindowInsets.
 * Never initializes a Flutter engine.
 */
class NoxKeyboardView(
    context: Context,
    private val listener: KeyboardActionListener,
    private val feedbackController: KeyFeedbackController = KeyFeedbackController(context),
) : FrameLayout(context) {

    interface KeyboardActionListener {
        fun onKeyAction(action: KeyAction)
        fun onSwitchImeLongPress()
        fun onCursorMove(delta: Int)
        fun onFloatingPositionChanged(offsetXFraction: Float, offsetYDp: Int)
        fun onSwipeGestureCompleted(points: List<SwipePoint>, keyCenters: List<KeyCenter>)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong().coerceAtLeast(320L)

    private val swipeTrailPath = Path()
    private val swipeTrailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            4.5f,
            resources.displayMetrics,
        )
    }
    private val letterKeyViews = ArrayList<Pair<String, View>>()
    private val activeSwipePoints = ArrayList<SwipePoint>(64)
    private var activeSwipePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var isSwiping: Boolean = false
    private var swipeDownX: Float = 0f
    private var swipeDownY: Float = 0f
    private var swipeEnabledForCurrentRender: Boolean = false
    private var activeLanguageLabel: String = "English"

    private var isBackspaceRepeating = false
    private var alternativesPopup: PopupWindow? = null
    private var keyPreviewPopup: PopupWindow? = null
    private var pendingLongPressRunnable: Runnable? = null

    private var insetLeftPx = 0
    private var insetRightPx = 0
    private var insetBottomPx = 0

    private var lastRows: List<List<KeySpec>> = emptyList()
    private var lastSensitive: Boolean = false
    private var lastConfig: KeyboardLayoutConfig = KeyboardLayoutConfig()
    private var lastCandidates: List<String> = emptyList()
    private var lastUndoLabel: String? = null
    private var activeThemeSpec: NoxThemeSpec? = null
    private var cachedBgPath: String? = null
    private var cachedBgDrawable: BitmapDrawable? = null

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!isBackspaceRepeating) return
            feedbackController.performKeyFeedback(this@NoxKeyboardView, KeyAction.Backspace, lastConfig)
            listener.onKeyAction(KeyAction.Backspace)
            mainHandler.postDelayed(this, BACKSPACE_REPEAT_INTERVAL_MS)
        }
    }

    init {
        isClickable = true
        isFocusable = false
        contentDescription = "Nox Keyboard"
        // Strict WRAP_CONTENT height prevents Android IME FrameLayout from expanding to top of screen.
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val navAndCutout = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or
                    WindowInsetsCompat.Type.displayCutout(),
            )
            insetLeftPx = navAndCutout.left
            insetRightPx = navAndCutout.right
            insetBottomPx = navAndCutout.bottom
            if (lastRows.isNotEmpty()) {
                render(lastRows, lastSensitive, lastConfig)
            }
            insets
        }
    }

    fun render(
        rows: List<List<KeySpec>>,
        isSensitiveField: Boolean,
        config: KeyboardLayoutConfig = KeyboardLayoutConfig(),
        candidates: List<String> = emptyList(),
        undoLabel: String? = null,
        allowSwipeGesture: Boolean = false,
        languageLabel: String = activeLanguageLabel,
    ) {
        stopActiveGestures()
        lastRows = rows
        lastSensitive = isSensitiveField
        lastConfig = config
        lastCandidates = candidates
        lastUndoLabel = undoLabel
        activeLanguageLabel = languageLabel
        swipeEnabledForCurrentRender = allowSwipeGesture && config.swipeConfig.enabled && !isSensitiveField
        letterKeyViews.clear()

        val palette = resolvePalette()
        swipeTrailPaint.color = palette.accentArgb.toInt()
        swipeTrailPaint.alpha = 190
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val screenWidthPx = resources.displayMetrics.widthPixels
        val metrics = ResponsiveLayoutCalculator.calculate(
            screenWidthPx = screenWidthPx,
            density = resources.displayMetrics.density,
            isLandscape = isLandscape,
            config = config,
        )

        removeAllViews()

        val keyboardBody = buildKeyboardBody(rows, isSensitiveField, config, palette, metrics, candidates, undoLabel)

        when {
            config.floatingMode -> {
                setBackgroundColor(Color.TRANSPARENT)
                val floatingCard = buildFloatingContainer(keyboardBody, config, palette, metrics, screenWidthPx)
                addView(floatingCard)
            }
            config.oneHandedMode != OneHandedMode.OFF && !isLandscape -> {
                setBackgroundColor(palette.backgroundArgb.toInt())
                val oneHandedRow = buildOneHandedContainer(keyboardBody, config, palette, metrics)
                addView(oneHandedRow)
            }
            else -> {
                setBackgroundColor(palette.backgroundArgb.toInt())
                val centeredParams = LayoutParams(metrics.keyboardWidthPx, LayoutParams.WRAP_CONTENT).apply {
                    gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                }
                keyboardBody.layoutParams = centeredParams
                keyboardBody.setPadding(
                    dp(4) + insetLeftPx,
                    dp(4),
                    dp(4) + insetRightPx,
                    dp(8) + insetBottomPx,
                )
                addView(keyboardBody)
            }
        }
    }

    fun renderToolsMenuPanel(
        isSensitiveField: Boolean,
        panelCallbacks: ToolbarMenuPanelView.PanelCallbacks,
    ) {
        stopActiveGestures()
        swipeEnabledForCurrentRender = false
        val palette = resolvePalette()
        setBackgroundColor(palette.backgroundArgb.toInt())
        removeAllViews()

        val panel = ToolbarMenuPanelView(context, panelCallbacks).apply {
            render(isSensitiveField, palette)
            setPadding(
                dp(10) + insetLeftPx,
                dp(8),
                dp(10) + insetRightPx,
                dp(10) + insetBottomPx,
            )
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM
            }
        }
        addView(panel)
    }

    fun renderAiPanel(
        state: AiPanelState,
        panelCallbacks: AiAssistantPanelView.PanelCallbacks,
    ) {
        stopActiveGestures()
        swipeEnabledForCurrentRender = false
        val palette = resolvePalette()
        setBackgroundColor(palette.backgroundArgb.toInt())
        removeAllViews()

        val panel = AiAssistantPanelView(context, panelCallbacks).apply {
            render(state, palette)
            setPadding(
                dp(10) + insetLeftPx,
                dp(8),
                dp(10) + insetRightPx,
                dp(10) + insetBottomPx,
            )
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        addView(panel)
    }

    fun renderEmojiMediaPanel(
        state: EmojiMediaPanelState,
        panelCallbacks: EmojiMediaPanelView.PanelCallbacks,
    ) {
        stopActiveGestures()
        swipeEnabledForCurrentRender = false
        val palette = resolvePalette()
        setBackgroundColor(palette.backgroundArgb.toInt())
        removeAllViews()

        val panel = EmojiMediaPanelView(context, panelCallbacks).apply {
            render(state, palette)
            setPadding(
                dp(8) + insetLeftPx,
                dp(6),
                dp(8) + insetRightPx,
                dp(8) + insetBottomPx,
            )
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        addView(panel)
    }

    fun renderClipboardPanel(
        items: List<ClipboardItem>,
        historyEnabled: Boolean,
        activeCategory: ClipboardCategory,
        panelCallbacks: ClipboardPanelView.PanelCallbacks,
    ) {
        stopActiveGestures()
        swipeEnabledForCurrentRender = false
        val palette = resolvePalette()
        setBackgroundColor(palette.backgroundArgb.toInt())
        removeAllViews()

        val panel = ClipboardPanelView(context, panelCallbacks).apply {
            render(items, historyEnabled, activeCategory, palette)
            setPadding(
                dp(10) + insetLeftPx,
                dp(8),
                dp(10) + insetRightPx,
                dp(10) + insetBottomPx,
            )
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        addView(panel)
    }

    fun renderVoicePanel(
        state: VoiceUiState,
        languageDisplayName: String,
        panelCallbacks: VoiceTypingPanelView.PanelCallbacks,
    ) {
        stopActiveGestures()
        swipeEnabledForCurrentRender = false
        val palette = resolvePalette()
        setBackgroundColor(palette.backgroundArgb.toInt())
        removeAllViews()

        val panel = VoiceTypingPanelView(context, panelCallbacks).apply {
            render(state, languageDisplayName, palette)
            setPadding(
                dp(14) + insetLeftPx,
                dp(12),
                dp(14) + insetRightPx,
                dp(14) + insetBottomPx,
            )
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        addView(panel)
    }

    fun rerenderForConfigurationChange() {
        if (lastRows.isNotEmpty()) {
            render(lastRows, lastSensitive, lastConfig, lastCandidates, lastUndoLabel, swipeEnabledForCurrentRender)
        }
    }

    fun cancelSwipeGesture() {
        isSwiping = false
        activeSwipePointerId = MotionEvent.INVALID_POINTER_ID
        activeSwipePoints.clear()
        swipeTrailPath.reset()
        invalidate()
    }

    private fun updateSwipeTrailPath() {
        swipeTrailPath.reset()
        if (activeSwipePoints.size < 2) {
            invalidate()
            return
        }
        swipeTrailPath.moveTo(activeSwipePoints[0].x, activeSwipePoints[0].y)
        for (i in 1 until activeSwipePoints.size) {
            val prev = activeSwipePoints[i - 1]
            val curr = activeSwipePoints[i]
            val midX = (prev.x + curr.x) * 0.5f
            val midY = (prev.y + curr.y) * 0.5f
            swipeTrailPath.quadTo(prev.x, prev.y, midX, midY)
        }
        val last = activeSwipePoints.last()
        swipeTrailPath.lineTo(last.x, last.y)
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (!swipeTrailPath.isEmpty && lastConfig.swipeConfig.showTrail) {
            canvas.drawPath(swipeTrailPath, swipeTrailPaint)
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!swipeEnabledForCurrentRender || letterKeyViews.isEmpty()) {
            return false
        }
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (isPointInsideAnyLetterKey(ev.x, ev.y)) {
                    activeSwipePointerId = ev.getPointerId(0)
                    swipeDownX = ev.x
                    swipeDownY = ev.y
                    isSwiping = false
                    activeSwipePoints.clear()
                    activeSwipePoints.add(SwipePoint(ev.x, ev.y, ev.eventTime))
                } else {
                    cancelSwipeGesture()
                }
                return false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                // Multi-touch (e.g. fast two-thumb tap typing): immediately cancel swipe to prevent accidental insertion.
                cancelSwipeGesture()
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                if (activeSwipePointerId == MotionEvent.INVALID_POINTER_ID) return false
                val idx = ev.findPointerIndex(activeSwipePointerId)
                if (idx < 0) {
                    cancelSwipeGesture()
                    return false
                }
                val x = ev.getX(idx)
                val y = ev.getY(idx)
                val slop = (dp(20) / lastConfig.swipeConfig.safeSensitivity).coerceIn(dp(12).toFloat(), dp(36).toFloat())
                if (!isSwiping && hypot(x - swipeDownX, y - swipeDownY) >= slop) {
                    isSwiping = true
                    dismissAlternativesPopup()
                    activeSwipePoints.add(SwipePoint(x, y, ev.eventTime))
                    if (lastConfig.swipeConfig.showTrail) {
                        updateSwipeTrailPath()
                    }
                    return true
                }
                return false
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!isSwiping) {
                    cancelSwipeGesture()
                }
                return false
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isSwiping) return super.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                cancelSwipeGesture()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = event.findPointerIndex(activeSwipePointerId)
                if (idx < 0) {
                    cancelSwipeGesture()
                    return true
                }
                val x = event.getX(idx)
                val y = event.getY(idx)
                val prev = activeSwipePoints.lastOrNull()
                if (prev == null || hypot(x - prev.x, y - prev.y) >= dp(4)) {
                    activeSwipePoints.add(SwipePoint(x, y, event.eventTime))
                    if (lastConfig.swipeConfig.showTrail) {
                        updateSwipeTrailPath()
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val captured = activeSwipePoints.toList()
                val centers = collectKeyCenters()
                cancelSwipeGesture()
                if (captured.size >= 3 && centers.isNotEmpty()) {
                    listener.onSwipeGestureCompleted(captured, centers)
                }
                return true
            }
        }
        return true
    }

    private fun isPointInsideAnyLetterKey(x: Float, y: Float): Boolean {
        val rootLoc = IntArray(2)
        val keyLoc = IntArray(2)
        getLocationInWindow(rootLoc)
        for ((_, view) in letterKeyViews) {
            if (view.width <= 0 || view.height <= 0) continue
            view.getLocationInWindow(keyLoc)
            val left = (keyLoc[0] - rootLoc[0]).toFloat()
            val top = (keyLoc[1] - rootLoc[1]).toFloat()
            if (x in left..(left + view.width) && y in top..(top + view.height)) {
                return true
            }
        }
        return false
    }

    private fun collectKeyCenters(): List<KeyCenter> {
        val rootLoc = IntArray(2)
        val keyLoc = IntArray(2)
        getLocationInWindow(rootLoc)
        return letterKeyViews.mapNotNull { (label, view) ->
            if (view.width <= 0 || view.height <= 0) return@mapNotNull null
            view.getLocationInWindow(keyLoc)
            val left = (keyLoc[0] - rootLoc[0]).toFloat()
            val top = (keyLoc[1] - rootLoc[1]).toFloat()
            KeyCenter(
                keyChar = label.lowercase(),
                centerX = left + view.width * 0.5f,
                centerY = top + view.height * 0.5f,
                width = view.width.toFloat(),
                height = view.height.toFloat(),
            )
        }
    }

    fun stopBackspaceRepeat() {
        isBackspaceRepeating = false
        mainHandler.removeCallbacks(backspaceRepeatRunnable)
    }

    fun dismissAlternativesPopup() {
        pendingLongPressRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingLongPressRunnable = null
        alternativesPopup?.dismiss()
        alternativesPopup = null
    }

    fun dismissKeyPreviewPopup() {
        keyPreviewPopup?.dismiss()
        keyPreviewPopup = null
    }

    private fun showKeyPreviewPopup(anchor: View, label: String, palette: NoxThemePalette) {
        dismissKeyPreviewPopup()
        if (label.length != 1) return
        val preview = TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            typeface = resolveTypeface(bold = false)
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(palette.surfaceElevatedArgb.toInt())
                setStroke(dp(1), palette.borderSubtleArgb.toInt())
            }
            elevation = dp(8).toFloat()
        }
        val popupWidth = (anchor.width * 1.25f).roundToInt().coerceAtLeast(dp(44))
        val popupHeight = dp(56)
        val popup = PopupWindow(preview, popupWidth, popupHeight, false).apply {
            isTouchable = false
            isFocusable = false
        }
        keyPreviewPopup = popup
        val xOffset = (anchor.width - popupWidth) / 2
        val yOffset = -anchor.height - popupHeight - dp(4)
        runCatching { popup.showAsDropDown(anchor, xOffset, yOffset) }
    }

    private fun stopActiveGestures() {
        stopBackspaceRepeat()
        dismissAlternativesPopup()
        dismissKeyPreviewPopup()
        cancelSwipeGesture()
    }

    override fun onDetachedFromWindow() {
        stopActiveGestures()
        super.onDetachedFromWindow()
    }

    private fun buildKeyboardBody(
        rows: List<List<KeySpec>>,
        isSensitiveField: Boolean,
        config: KeyboardLayoutConfig,
        palette: NoxThemePalette,
        metrics: ResponsiveMetrics,
        candidates: List<String>,
        undoLabel: String?,
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            if (isSensitiveField) {
                addView(buildPrivacyStrip(palette))
            }
            if ((candidates.isNotEmpty() || undoLabel != null) && !isSensitiveField) {
                addView(buildCandidateStrip(candidates, undoLabel, config, palette, metrics))
            } else {
                addView(buildToolbar(config, isSensitiveField, palette, metrics))
            }

            rows.forEachIndexed { rowIndex, row ->
                val rowLayout = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        topMargin = if (rowIndex == 0) dp(4) else metrics.verticalGapPx
                    }
                }

                // Symmetrical 0.5-key spacers for 9-key middle rows so letters align accurately on every screen width
                val isMiddleAlphaRow = row.size == 9 && rows.size in 4..5
                if (isMiddleAlphaRow) {
                    rowLayout.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, 1, 0.5f)
                    })
                }

                row.forEach { key ->
                    rowLayout.addView(buildKeyView(key, config, palette, metrics))
                }

                if (isMiddleAlphaRow) {
                    rowLayout.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, 1, 0.5f)
                    })
                }
                addView(rowLayout)
            }
        }
    }

    private fun buildCandidateStrip(
        candidates: List<String>,
        undoLabel: String?,
        config: KeyboardLayoutConfig,
        palette: NoxThemePalette,
        metrics: ResponsiveMetrics,
    ): View {
        val strip = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36),
            ).apply {
                bottomMargin = dp(2)
            }
        }

        if (undoLabel != null) {
            val undoBtn = TextView(context).apply {
                text = "↶ $undoLabel"
                contentDescription = "Undo autocorrect to $undoLabel"
                gravity = Gravity.CENTER
                maxLines = 1
                setTextSize(TypedValue.COMPLEX_UNIT_SP, metrics.labelTextSizeSp)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(palette.accentArgb.toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener { v ->
                    feedbackController.performKeyFeedback(v, KeyAction.UndoAutocorrect, config)
                    listener.onKeyAction(KeyAction.UndoAutocorrect)
                }
            }
            strip.addView(undoBtn)
        }

        candidates.take(if (undoLabel != null) 4 else 6).forEachIndexed { index, candidate ->
            val chip = TextView(context).apply {
                text = candidate
                contentDescription = "Candidate $candidate"
                gravity = Gravity.CENTER
                maxLines = 1
                setTextSize(TypedValue.COMPLEX_UNIT_SP, metrics.labelTextSizeSp + 1f)
                typeface = if (index == 0) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(
                    if (index == 0) palette.accentArgb.toInt() else palette.textPrimaryArgb.toInt(),
                )
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener { v ->
                    val action = KeyAction.SelectCandidate(candidate)
                    feedbackController.performKeyFeedback(v, action, config)
                    listener.onKeyAction(action)
                }
            }
            strip.addView(chip)
        }
        return strip
    }

    /**
     * Compact, uncluttered Patch 17 toolbar displaying ONLY:
     * 1. Four-square tools menu button (⊞)
     * 2. Active language indicator pill
     * 3. Optional AI shortcut (✦) when not in a sensitive field
     */
    private fun buildToolbar(
        config: KeyboardLayoutConfig,
        isSensitiveField: Boolean,
        palette: NoxThemePalette,
        metrics: ResponsiveMetrics,
    ): View {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(38),
            ).apply {
                bottomMargin = dp(2)
            }
        }

        // 1. Four-square menu button
        val menuBtn = TextView(context).apply {
            text = "⊞"
            contentDescription = "Open keyboard tools menu"
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(palette.textPrimaryArgb.toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(palette.surfaceArgb.toInt())
                setStroke(dp(1), palette.borderSubtleArgb.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(32))
            setOnClickListener { v ->
                feedbackController.performKeyFeedback(v, KeyAction.OpenToolsMenu, config)
                listener.onKeyAction(KeyAction.OpenToolsMenu)
            }
        }
        bar.addView(menuBtn)

        // 2. Center active language pill
        val langContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }
        val langPill = TextView(context).apply {
            text = activeLanguageLabel
            contentDescription = "Switch language, current $activeLanguageLabel"
            gravity = Gravity.CENTER
            maxLines = 1
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, metrics.labelTextSizeSp - 1f)
            setTextColor(palette.textSecondaryArgb.toInt())
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setOnClickListener { v ->
                feedbackController.performKeyFeedback(v, KeyAction.SwitchLanguage, config)
                listener.onKeyAction(KeyAction.SwitchLanguage)
            }
        }
        langContainer.addView(langPill)
        bar.addView(langContainer)

        // 3. Right side: Optional AI shortcut + Microphone button (hidden in sensitive fields)
        if (!isSensitiveField) {
            val aiBtn = TextView(context).apply {
                text = "✦"
                contentDescription = "Open AI writing assistant"
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTextColor(palette.accentArgb.toInt())
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(32))
                setOnClickListener { v ->
                    feedbackController.performKeyFeedback(v, KeyAction.OpenAiPanel, config)
                    listener.onKeyAction(KeyAction.OpenAiPanel)
                }
            }
            val micBtn = TextView(context).apply {
                text = "🎤"
                contentDescription = "Voice typing"
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTextColor(palette.textPrimaryArgb.toInt())
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(32))
                setOnClickListener { v ->
                    feedbackController.performKeyFeedback(v, KeyAction.OpenVoiceTyping, config)
                    listener.onKeyAction(KeyAction.OpenVoiceTyping)
                }
            }
            bar.addView(aiBtn)
            bar.addView(micBtn)
        } else {
            val spacer = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(32))
            }
            bar.addView(spacer)
        }

        return bar
    }

    private fun buildOneHandedContainer(
        keyboardBody: LinearLayout,
        config: KeyboardLayoutConfig,
        palette: NoxThemePalette,
        metrics: ResponsiveMetrics,
    ): View {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding(dp(4) + insetLeftPx, dp(4), dp(4) + insetRightPx, dp(8) + insetBottomPx)
        }

        val sideRail = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }

        val switchSideBtn = TextView(context).apply {
            text = if (config.oneHandedMode == OneHandedMode.RIGHT) "◀" else "▶"
            contentDescription = "Switch one-handed side"
            gravity = Gravity.CENTER
            setTextColor(palette.textPrimaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setPadding(dp(6), dp(12), dp(6), dp(12))
            setOnClickListener { v ->
                feedbackController.performKeyFeedback(v, KeyAction.SwitchOneHandedSide, config)
                listener.onKeyAction(KeyAction.SwitchOneHandedSide)
            }
        }

        val expandBtn = TextView(context).apply {
            text = "⤢"
            contentDescription = "Exit one-handed mode"
            gravity = Gravity.CENTER
            setTextColor(palette.accentArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setPadding(dp(6), dp(12), dp(6), dp(12))
            setOnClickListener { v ->
                feedbackController.performKeyFeedback(v, KeyAction.ToggleOneHanded, config)
                listener.onKeyAction(KeyAction.ToggleOneHanded)
            }
        }

        sideRail.addView(switchSideBtn)
        sideRail.addView(expandBtn)

        keyboardBody.layoutParams = LinearLayout.LayoutParams(metrics.keyboardWidthPx, LinearLayout.LayoutParams.WRAP_CONTENT)

        if (config.oneHandedMode == OneHandedMode.RIGHT) {
            wrapper.addView(sideRail)
            wrapper.addView(keyboardBody)
        } else {
            wrapper.addView(keyboardBody)
            wrapper.addView(sideRail)
        }
        return wrapper
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildFloatingContainer(
        keyboardBody: LinearLayout,
        config: KeyboardLayoutConfig,
        palette: NoxThemePalette,
        metrics: ResponsiveMetrics,
        screenWidthPx: Int,
    ): View {
        val availableX = (screenWidthPx - metrics.keyboardWidthPx).coerceAtLeast(0)
        val leftMarginPx = (availableX * config.floatingPosition.clampedXFraction).roundToInt()
        val bottomMarginPx = dp(config.floatingPosition.clampedYDp) + insetBottomPx

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(palette.backgroundArgb.toInt())
                setStroke(dp(1), palette.borderSubtleArgb.toInt())
            }
            elevation = dp(8).toFloat()
            setPadding(dp(6), dp(4), dp(6), dp(8))
            layoutParams = LayoutParams(metrics.keyboardWidthPx, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.START or Gravity.BOTTOM
                this.leftMargin = leftMarginPx
                this.bottomMargin = bottomMarginPx
            }
        }

        val dragBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(28),
            )
        }

        val dragHandle = TextView(context).apply {
            text = "≡  Drag to move"
            contentDescription = "Drag floating keyboard"
            gravity = Gravity.CENTER
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }

        var downRawX = 0f
        var downRawY = 0f
        var initialLeftMargin = leftMarginPx
        var initialBottomMargin = bottomMarginPx

        dragHandle.setOnTouchListener { _, event ->
            val lp = card.layoutParams as LayoutParams
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    initialLeftMargin = lp.leftMargin
                    initialBottomMargin = lp.bottomMargin
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).roundToInt()
                    val dy = (event.rawY - downRawY).roundToInt()
                    lp.leftMargin = (initialLeftMargin + dx).coerceIn(0, availableX)
                    lp.bottomMargin = (initialBottomMargin - dy).coerceIn(insetBottomPx, dp(240) + insetBottomPx)
                    card.layoutParams = lp
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val newXFraction = if (availableX > 0) lp.leftMargin.toFloat() / availableX else 0.5f
                    val newYDp = ((lp.bottomMargin - insetBottomPx) / resources.displayMetrics.density).roundToInt()
                    listener.onFloatingPositionChanged(newXFraction, newYDp)
                    true
                }
                else -> false
            }
        }

        val dockButton = TextView(context).apply {
            text = "Dock"
            contentDescription = "Dock keyboard"
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.accentArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(10), 0, dp(6), 0)
            setOnClickListener { v ->
                feedbackController.performKeyFeedback(v, KeyAction.ToggleFloating, config)
                listener.onKeyAction(KeyAction.ToggleFloating)
            }
        }

        dragBar.addView(dragHandle)
        dragBar.addView(dockButton)
        card.addView(dragBar)
        card.addView(keyboardBody)
        return card
    }

    private fun buildPrivacyStrip(palette: NoxThemePalette): View {
        return TextView(context).apply {
            text = "Private input · Learning disabled"
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(2), dp(8), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildKeyView(
        key: KeySpec,
        config: KeyboardLayoutConfig,
        palette: NoxThemePalette,
        metrics: ResponsiveMetrics,
    ): View {
        val normalBgColor = when (key.style) {
            KeyStyle.PRIMARY -> palette.keyPrimaryArgb.toInt()
            KeyStyle.SECONDARY -> palette.keySecondaryArgb.toInt()
            KeyStyle.ACCENT -> palette.accentArgb.toInt()
        }
        val pressedBgColor = when (key.style) {
            KeyStyle.ACCENT -> adjustAlpha(palette.accentArgb.toInt(), 0.80f)
            else -> palette.surfaceElevatedArgb.toInt()
        }
        val textColor = when (key.style) {
            KeyStyle.ACCENT -> Color.WHITE
            else -> palette.textPrimaryArgb.toInt()
        }

        val keyView = TextView(context).apply {
            text = key.label
            contentDescription = key.contentDescription
            gravity = Gravity.CENTER
            maxLines = 1
            typeface = if (key.style == KeyStyle.ACCENT || key.label.length > 1) {
                Typeface.DEFAULT_BOLD
            } else {
                Typeface.DEFAULT
            }
            setTextColor(textColor)
            setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                if (key.label.length > 1) metrics.labelTextSizeSp else metrics.letterTextSizeSp,
            )
            background = createKeyDrawable(normalBgColor, palette.borderSubtleArgb.toInt(), key)
            layoutParams = LinearLayout.LayoutParams(0, metrics.keyHeightPx, key.weight).apply {
                setMargins(metrics.horizontalGapPx, 0, metrics.horizontalGapPx, 0)
            }
        }

        when (key.action) {
            KeyAction.Backspace -> {
                keyView.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.background = createKeyDrawable(pressedBgColor, palette.borderSubtleArgb.toInt())
                            feedbackController.performKeyFeedback(v, KeyAction.Backspace, config)
                            listener.onKeyAction(KeyAction.Backspace)
                            isBackspaceRepeating = true
                            mainHandler.postDelayed(backspaceRepeatRunnable, BACKSPACE_INITIAL_DELAY_MS)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.background = createKeyDrawable(normalBgColor, palette.borderSubtleArgb.toInt())
                            stopBackspaceRepeat()
                            true
                        }
                        else -> false
                    }
                }
            }
            KeyAction.Space -> {
                var startX = 0f
                var lastStepX = 0f
                var didDragCursor = false
                val dragThresholdPx = dp(18).toFloat()

                keyView.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            startX = event.x
                            lastStepX = event.x
                            didDragCursor = false
                            v.background = createKeyDrawable(pressedBgColor, palette.borderSubtleArgb.toInt())
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val deltaFromLast = event.x - lastStepX
                            if (abs(event.x - startX) >= dragThresholdPx && abs(deltaFromLast) >= dragThresholdPx) {
                                val steps = (deltaFromLast / dragThresholdPx).toInt()
                                if (steps != 0) {
                                    didDragCursor = true
                                    lastStepX += steps * dragThresholdPx
                                    listener.onCursorMove(steps)
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.background = createKeyDrawable(normalBgColor, palette.borderSubtleArgb.toInt())
                            if (!didDragCursor) {
                                feedbackController.performKeyFeedback(v, KeyAction.Space, config)
                                listener.onKeyAction(KeyAction.Space)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.background = createKeyDrawable(normalBgColor, palette.borderSubtleArgb.toInt())
                            true
                        }
                        else -> false
                    }
                }
            }
            KeyAction.SwitchIme, KeyAction.SwitchLanguage -> {
                keyView.setOnClickListener { v ->
                    feedbackController.performKeyFeedback(v, key.action, config)
                    listener.onKeyAction(key.action)
                }
                keyView.setOnLongClickListener {
                    listener.onSwitchImeLongPress()
                    true
                }
            }
            else -> {
                var longPressTriggered = false
                keyView.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            longPressTriggered = false
                            v.background = createKeyDrawable(pressedBgColor, palette.borderSubtleArgb.toInt(), key)
                            applyKeyPressVisual(v, true)
                            if (key.action is KeyAction.Text && key.label.length == 1 && key.label[0].isLetterOrDigit()) {
                                showKeyPreviewPopup(v, key.label, palette)
                            }
                            if (key.alternatives.isNotEmpty()) {
                                val runnable = Runnable {
                                    longPressTriggered = true
                                    dismissKeyPreviewPopup()
                                    showAlternativesPopup(v, key.alternatives, palette, config)
                                }
                                pendingLongPressRunnable = runnable
                                mainHandler.postDelayed(runnable, longPressTimeoutMs)
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.background = createKeyDrawable(normalBgColor, palette.borderSubtleArgb.toInt(), key)
                            applyKeyPressVisual(v, false)
                            dismissKeyPreviewPopup()
                            pendingLongPressRunnable?.let { mainHandler.removeCallbacks(it) }
                            pendingLongPressRunnable = null
                            if (!longPressTriggered) {
                                feedbackController.performKeyFeedback(v, key.action, config)
                                listener.onKeyAction(key.action)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.background = createKeyDrawable(normalBgColor, palette.borderSubtleArgb.toInt(), key)
                            applyKeyPressVisual(v, false)
                            dismissKeyPreviewPopup()
                            pendingLongPressRunnable?.let { mainHandler.removeCallbacks(it) }
                            pendingLongPressRunnable = null
                            true
                        }
                        else -> false
                    }
                }
            }
        }

        if (key.action is KeyAction.Text && key.label.length == 1 && key.label[0].isLetter()) {
            letterKeyViews.add(key.label to keyView)
        }

        return keyView
    }

    private fun showAlternativesPopup(
        anchor: View,
        alternatives: List<String>,
        palette: NoxThemePalette,
        config: KeyboardLayoutConfig,
    ) {
        dismissAlternativesPopup()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(palette.surfaceArgb.toInt())
                setStroke(dp(1), palette.borderSubtleArgb.toInt())
            }
            elevation = dp(6).toFloat()
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        alternatives.forEach { alt ->
            val altBtn = TextView(context).apply {
                text = alt
                contentDescription = "Alternative $alt"
                gravity = Gravity.CENTER
                setTextColor(palette.textPrimaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener { v ->
                    val action = KeyAction.Text(alt)
                    feedbackController.performKeyFeedback(v, action, config)
                    listener.onKeyAction(action)
                    dismissAlternativesPopup()
                }
            }
            container.addView(altBtn)
        }

        val popup = PopupWindow(
            container,
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            false,
        ).apply {
            isOutsideTouchable = true
            elevation = dp(8).toFloat()
        }

        alternativesPopup = popup
        popup.showAsDropDown(anchor, 0, -anchor.height - dp(54))
    }

    private fun createKeyDrawable(
        fillColor: Int,
        strokeColor: Int,
        key: KeySpec? = null,
    ): GradientDrawable {
        val spec = activeThemeSpec
        val isPillKey = key?.action is KeyAction.EditorAction ||
            key?.action is KeyAction.SwitchMode ||
            key?.action is KeyAction.Space
        val radiusDp = when {
            isPillKey -> 22f
            spec != null -> spec.keyShape.cornerRadiusDp
            else -> 10f
        }
        val opacity = spec?.safeKeyOpacity ?: 1.0f
        // Gboard-inspired clean borderless keycaps by default unless custom non-built-in theme enables borders
        val showBorder = spec?.let { !it.isBuiltIn && it.showKeyBorders } ?: false
        val borderWidthPx = if (showBorder) {
            dp((spec?.safeBorderWidthDp ?: 1f).roundToInt().coerceAtLeast(1))
        } else {
            0
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp.roundToInt()).toFloat()
            setColor(adjustAlpha(fillColor, opacity))
            if (borderWidthPx > 0) {
                setStroke(borderWidthPx, strokeColor)
            }
        }
    }

    fun setActiveTheme(spec: NoxThemeSpec?) {
        activeThemeSpec = spec
        val imagePath = spec?.backgroundImage?.imagePath
        if (imagePath != cachedBgPath) {
            cachedBgPath = imagePath
            cachedBgDrawable = imagePath?.let { path ->
                SafeBackgroundImageLoader.decodeDownsampled(path)?.let { bmp ->
                    BitmapDrawable(resources, bmp)
                }
            }
        }
    }

    private fun resolvePalette(): NoxThemePalette {
        activeThemeSpec?.let { return it.toPalette() }
        val uiMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (uiMode == Configuration.UI_MODE_NIGHT_YES) {
            NoxDesignTokens.Dark
        } else {
            NoxDesignTokens.Light
        }
    }

    private fun resolveTypeface(bold: Boolean): Typeface {
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        val base = when (activeThemeSpec?.fontFamily) {
            NoxFontFamily.SYSTEM_SERIF -> Typeface.SERIF
            NoxFontFamily.SYSTEM_MONOSPACE -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
        return Typeface.create(base, style)
    }

    private fun applyKeyPressVisual(view: View, pressed: Boolean) {
        if (activeThemeSpec?.keyPressAnimation == KeyPressAnimation.SCALE_PULSE) {
            val scale = if (pressed) 0.94f else 1.0f
            view.scaleX = scale
            view.scaleY = scale
        }
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }

    companion object {
        private const val BACKSPACE_INITIAL_DELAY_MS = 380L
        private const val BACKSPACE_REPEAT_INTERVAL_MS = 55L
    }
}
