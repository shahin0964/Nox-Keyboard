package com.nox.keyboard.ime

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.NoxThemePalette
import com.nox.keyboard.data.SpaceSwipeMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ridmik / AOSP-style ultra-fast single-View Canvas keyboard renderer.
 * Supports multi-touch rollover, corner hint labels, key-press popup bubbles,
 * long-press sub-key pickers, spacebar language/cursor swipe, and backspace repeat.
 */
class NoxCanvasKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onKeyOutput(text: String)
        fun onGlideWord(visitedLetters: String)
        fun onAction(action: KeyAction)
        fun onSpaceSwipe(direction: Int) // -1 left, +1 right
        fun onCursorStep(delta: Int)
        fun onBackspaceSwipeWord()
        fun onKeyFeedback(isFunctional: Boolean)
        fun onLongPressEmojiKey()
    }

    var listener: Listener? = null

    private var rows: List<List<KeySpec>> = emptyList()
    private var measuredKeys: List<MeasuredKey> = emptyList()
    private var palette: NoxThemePalette = NoxThemeCatalog.classicDark
    private var settings: NoxSettings = NoxSettings()
    private var bgBitmap: Bitmap? = null
    private var capsLocked: Boolean = false

    private val density = resources.displayMetrics.density
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val extrudePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val animBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val webPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val spiderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rgbWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val glideTrailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glideTrail = mutableListOf<Pair<Float, Float>>()

    private data class LightningBolt(
        val cx: Float,
        val cy: Float,
        val startMs: Long,
        val seed: Int
    )

    private val lightningBolts = mutableListOf<LightningBolt>()
    private val matrixTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }

    private data class RgbWave(
        val cx: Float,
        val cy: Float,
        val startMs: Long,
        val hueSeed: Float
    )

    private data class HangingSpider(
        val xFrac: Float,
        val restLenFrac: Float,
        val swingPhase: Float,
        val swingSpeed: Float,
        var dropStartMs: Long = 0L
    )

    private val rgbWaves = mutableListOf<RgbWave>()
    private var nextWaveHue: Float = 0f
    private val hangingSpiders = listOf(
        HangingSpider(0.08f, 0.16f, 0.0f, 1.4f),
        HangingSpider(0.24f, 0.24f, 1.3f, 1.1f),
        HangingSpider(0.41f, 0.14f, 2.5f, 1.6f),
        HangingSpider(0.59f, 0.22f, 3.8f, 1.2f),
        HangingSpider(0.76f, 0.15f, 4.9f, 1.5f),
        HangingSpider(0.92f, 0.25f, 5.7f, 1.3f)
    )

    private var animPhase: Float = 0f
    private val bgAnimator = ValueAnimator.ofFloat(0f, (Math.PI * 2.0).toFloat()).apply {
        duration = 6000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            animPhase = it.animatedValue as Float
            if (palette.animatedStyle != null && isShown) invalidate()
        }
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val spacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    // Per-pointer multi-touch state for ultra-accurate two-thumb typing & Shift+letter chording
    private data class PointerState(
        var key: MeasuredKey,
        val downX: Float,
        val downY: Float,
        var lastX: Float,
        var swiped: Boolean = false,
        var longPressed: Boolean = false,
        var isGliding: Boolean = false,
        val glideLetters: StringBuilder = StringBuilder()
    )

    private val activePointers = LinkedHashMap<Int, PointerState>()
    private var primaryPointerId: Int = -1
    private var spaceSwipeOffsetX: Float = 0f
    private var keyFadeAlpha: Float = 1f
    private var spaceGlideAnimator: ValueAnimator? = null
    private var keyFadeAnimator: ValueAnimator? = null

    private val handler = Handler(Looper.getMainLooper())
    private var previewPopup: PopupWindow? = null
    private var previewTextView: TextView? = null
    private var subKeysPopup: PopupWindow? = null

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            val active = activePointers[primaryPointerId]?.key
            if (active?.spec?.action == KeyAction.BACKSPACE) {
                listener?.onAction(KeyAction.BACKSPACE)
                listener?.onKeyFeedback(true)
                handler.postDelayed(this, 55L)
            }
        }
    }

    private val longPressRunnable = Runnable {
        val state = activePointers[primaryPointerId] ?: return@Runnable
        if (state.swiped) return@Runnable
        val active = state.key
        if (active.spec.output == "," && active.spec.hint == "😀") {
            state.longPressed = true
            dismissPreview()
            listener?.onKeyFeedback(true)
            listener?.onLongPressEmojiKey()
            return@Runnable
        }
        val subs = active.spec.subKeys
        if (subs.isNotEmpty()) {
            state.longPressed = true
            dismissPreview()
            showSubKeysPopup(active, subs)
        }
    }

    fun updateState(
        newRows: List<List<KeySpec>>,
        newPalette: NoxThemePalette,
        newSettings: NoxSettings,
        isCapsLocked: Boolean = false,
        backgroundBitmap: Bitmap? = null
    ) {
        val rowCountChanged = rows.size != newRows.size || settings.heightScalePercent != newSettings.heightScalePercent ||
            settings.seniorMode != newSettings.seniorMode || settings.splitMode != newSettings.splitMode
        rows = newRows
        palette = newPalette
        settings = newSettings
        capsLocked = isCapsLocked
        bgBitmap = backgroundBitmap
        applyFontStyle(newSettings.fontStyle)
        updateAnimatorState()
        if (rowCountChanged) {
            requestLayout()
        }
        computeKeyGeometry(width, height)
        invalidate()
    }

    private fun updateAnimatorState() {
        if (palette.animatedStyle != null && isAttachedToWindow) {
            if (!bgAnimator.isStarted) bgAnimator.start()
        } else {
            if (bgAnimator.isStarted) bgAnimator.cancel()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimatorState()
    }

    override fun onDetachedFromWindow() {
        bgAnimator.cancel()
        super.onDetachedFromWindow()
    }

    private fun applyFontStyle(style: String) {
        val tf = when (style) {
            "bold" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            "serif" -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            "monospace" -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            "italic" -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            else -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        labelPaint.typeface = tf
        spacePaint.typeface = tf
    }

    fun getCalculatedHeightPx(): Int {
        val rowCount = rows.size.coerceAtLeast(4)
        val isLandscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val baseRowDp = if (isLandscape) 46f else 62f
        val seniorBoost = if (settings.seniorMode) 1.18f else 1f
        val scaledRowDp = baseRowDp * (settings.heightScalePercent / 100f) * seniorBoost
        val extraPaddingDp = 16f
        return ((rowCount * scaledRowDp + extraPaddingDp) * density).toInt()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = getCalculatedHeightPx()
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        computeKeyGeometry(w, h)
    }

    private fun computeKeyGeometry(viewW: Int, viewH: Int) {
        if (viewW <= 0 || viewH <= 0 || rows.isEmpty()) {
            measuredKeys = emptyList()
            return
        }

        val hPad = 4f * density
        val vPad = 6f * density
        val keyGapX = 4.5f * density
        val keyGapY = 7f * density

        val usableW = viewW - hPad * 2f
        val usableH = viewH - vPad * 2f
        val rowCount = rows.size
        val rowH = (usableH - keyGapY * (rowCount - 1)) / rowCount

        val out = ArrayList<MeasuredKey>(48)
        val split = isSplitActive(viewW)
        rows.forEachIndexed { rowIdx, row ->
            val top = vPad + rowIdx * (rowH + keyGapY)
            val bottom = top + rowH
            if (split) {
                layoutSplitRow(row, top, bottom, hPad, usableW, keyGapX, out)
                return@forEachIndexed
            }
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            // Symmetrical inset for 9-key home rows (Ridmik / Gboard look)
            val isNineLetterRow = row.size == 9 && row.all { it.action == KeyAction.CHARACTER }
            val sideInset = if (isNineLetterRow) (usableW / 10f) * 0.5f else 0f
            val rowUsableW = usableW - sideInset * 2f
            val totalGaps = keyGapX * (row.size - 1)
            val unitW = (rowUsableW - totalGaps) / totalWeight

            var curX = hPad + sideInset

            for (spec in row) {
                val kw = unitW * spec.weight
                out.add(MeasuredKey(spec, RectF(curX, top, curX + kw, bottom)))
                curX += kw + keyGapX
            }
        }
        measuredKeys = out
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE && palette.animatedStyle != null) {
            if (!bgAnimator.isStarted) bgAnimator.start()
        } else {
            if (bgAnimator.isRunning) bgAnimator.cancel()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 1. Background color, live 3D animated wave, or custom photo
        canvas.drawColor(palette.keyboardBg)
        palette.bgGradient?.takeIf { it.size >= 2 }?.let { colors ->
            val h = height.toFloat().coerceAtLeast(1f)
            val w = width.toFloat().coerceAtLeast(1f)
            val gKey = colors.hashCode() * 31 + height * 7 + width
            if (gradientCacheKey != gKey) {
                gradientCacheKey = gKey
                gradientBgPaint.shader = LinearGradient(0f, 0f, w * 0.35f, h, colors.toIntArray(), null, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w, h, gradientBgPaint)
        }
        palette.animatedStyle?.let { style ->
            drawAnimated3dBackground(canvas, style)
        }
        bgBitmap?.let { bmp ->
            val dst = RectF(0f, 0f, width.toFloat(), height.toFloat())
            val alphaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = ((settings.customPhotoAlpha.coerceIn(10, 100) / 100f) * 255).toInt()
            }
            canvas.drawBitmap(bmp, null, dst, alphaPaint)
        }

        val pressedKeys = activePointers.values.map { it.key }.toSet()
        neonColorNow = currentNeonColor()
        if (neonColorNow != 0) {
            // Glowing frame around the whole keyboard (like the neon demo themes)
            val inset = 1.6f * density
            neonFrameRect.set(inset, inset, width - inset, height - inset)
            drawNeonOutline(canvas, neonFrameRect, 14f * density, neonColorNow)
        }

        for (mk in measuredKeys) {
            val spec = mk.spec
            val r = mk.rect
            val isPressed = mk in pressedKeys

            // Key background
            val bgColor = when {
                isPressed -> palette.keyPressedBg
                spec.isAction -> palette.actionKeyBg
                spec.action == KeyAction.SHIFT && capsLocked -> palette.actionKeyBg
                spec.isFunctional -> palette.functionalKeyBg
                else -> palette.keyBg
            }

            val pressDy = if (palette.isPure3dGlossy && isPressed) 2.2f * density else 0f

            if (palette.isPure3dGlossy) {
                val corner = if (spec.isAction || spec.action == KeyAction.SPACE) r.height() * 0.45f else 11f * density
                drawPure3dFloatingKey(canvas, r, corner, bgColor, isPressed, pressDy)
            } else if (palette.keyBorders || isPressed || spec.isAction || spec.action == KeyAction.SPACE || palette.is3d) {
                val corner = if (spec.isAction || spec.action == KeyAction.SPACE) r.height() * 0.45f else 9f * density
                if (palette.is3d && !isPressed) {
                    // 3D raised bottom bevel lip + crisp top neon specular rim
                    shadowPaint.color = 0x55000000
                    canvas.drawRoundRect(
                        r.left, r.top + 2.4f * density, r.right, r.bottom + 2.4f * density,
                        corner, corner, shadowPaint
                    )
                    keyPaint.color = bgColor
                    canvas.drawRoundRect(r, corner, corner, keyPaint)
                    rimPaint.color = (palette.dividerColor and 0x00FFFFFF) or 0x66000000
                    canvas.drawRoundRect(r, corner, corner, rimPaint)
                } else {
                    if (palette.keyBorders && !isPressed && !palette.isDark) {
                        shadowPaint.color = 0x1E000000
                        canvas.drawRoundRect(
                            r.left, r.top + 1.2f * density, r.right, r.bottom + 1.2f * density,
                            corner, corner, shadowPaint
                        )
                    }
                    keyPaint.color = bgColor
                    canvas.drawRoundRect(r, corner, corner, keyPaint)
                }
            }

            // Neon Glow themes: soft glowing outline around every key (3 layered strokes = GPU friendly glow)
            if (neonColorNow != 0) {
                val corner = if (spec.isAction || spec.action == KeyAction.SPACE) r.height() * 0.45f else 9f * density
                drawNeonOutline(canvas, r, corner, if (isPressed) 0xFFFFFFFF.toInt() else neonColorNow)
            }

            // Corner hint label (top-right)
            if (settings.showHintLabels && spec.hint.isNotEmpty()) {
                hintPaint.color = palette.hintText
                hintPaint.textSize = 10.5f * density * (if (settings.seniorMode) 1.2f else 1f)
                canvas.drawText(
                    spec.hint,
                    r.right - 4.5f * density,
                    r.top + 12.5f * density + pressDy,
                    hintPaint
                )
            }

            // Primary key label
            val textColor = when {
                spec.isAction -> palette.actionKeyText
                spec.action == KeyAction.SHIFT && capsLocked -> palette.actionKeyText
                else -> palette.keyText
            }
            if (spec.action == KeyAction.SPACE) {
                spacePaint.color = palette.hintText
                spacePaint.textSize = 14f * density * (if (settings.seniorMode) 1.2f else 1f)
                val slideFraction = (abs(spaceSwipeOffsetX) / (56f * density)).coerceIn(0f, 1f)
                spacePaint.alpha = ((1f - slideFraction * 0.55f) * 255).toInt().coerceIn(80, 255)
                val baseY = r.centerY() - (spacePaint.descent() + spacePaint.ascent()) / 2f + pressDy
                canvas.save()
                canvas.clipRect(r.left + 8f * density, r.top, r.right - 8f * density, r.bottom)
                canvas.drawText(spec.label, r.centerX() + spaceSwipeOffsetX, baseY, spacePaint)
                canvas.restore()
                spacePaint.alpha = 255
            } else {
                labelPaint.color = textColor
                labelPaint.alpha = if (spec.action == KeyAction.CHARACTER) (keyFadeAlpha * 255).toInt().coerceIn(70, 255) else 255
                val seniorScale = if (settings.seniorMode) 1.28f else 1f
                labelPaint.textSize = seniorScale * when {
                    spec.label.length >= 3 -> 14.5f * density
                    spec.isFunctional -> 19.5f * density
                    else -> 22.5f * density
                }
                val baseY = r.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2f + pressDy
                canvas.drawText(spec.label, r.centerX(), baseY, labelPaint)
                labelPaint.alpha = 255
            }
        }

        // Foreground 3D interactive overlays + Glide Typing neon trail
        when (palette.animatedStyle) {
            "spider" -> {
                drawSpiderRgbWaves(canvas)
                drawHangingSpiders(canvas)
            }
            "matrix" -> drawSpiderRgbWaves(canvas)
            "sakura" -> drawSakuraPetals(canvas)
            "lightning" -> drawLightningBolts(canvas)
        }
        if (glideTrail.size >= 2) {
            drawGlideTrail(canvas)
        }
        drawKeyEffects(canvas)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionIndex = event.actionIndex
        val pointerId = event.getPointerId(actionIndex)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                dismissSubKeys()
                val x = event.getX(actionIndex)
                val y = event.getY(actionIndex)
                val hit = findKeyAt(x, y) ?: return true

                // Ultra-accurate multi-touch rollover:
                // Commit any earlier non-SHIFT finger's CHARACTER or SPACE key immediately while preserving Shift chording!
                if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN && activePointers.isNotEmpty()) {
                    val toCommitIds = activePointers.entries
                        .filter { it.value.key.spec.action == KeyAction.CHARACTER || it.value.key.spec.action == KeyAction.SPACE }
                        .map { it.key }
                    for (oldId in toCommitIds) {
                        val oldState = activePointers.remove(oldId) ?: continue
                        if (!oldState.longPressed) {
                            when (oldState.key.spec.action) {
                                KeyAction.CHARACTER -> listener?.onKeyOutput(oldState.key.spec.output)
                                KeyAction.SPACE -> if (!oldState.swiped) listener?.onAction(KeyAction.SPACE)
                                else -> Unit
                            }
                        }
                    }
                    cancelPendingRunnables()
                    dismissPreview()
                }

                primaryPointerId = pointerId
                val pState = PointerState(
                    key = hit,
                    downX = x,
                    downY = y,
                    lastX = x
                )
                if (hit.spec.action == KeyAction.CHARACTER && hit.spec.output.length == 1 && hit.spec.output[0].isLetter()) {
                    pState.glideLetters.append(hit.spec.output[0])
                    if (activePointers.isEmpty()) {
                        glideTrail.clear()
                        glideTrail.add(x to y)
                    }
                }
                activePointers[pointerId] = pState

                when (palette.animatedStyle) {
                    "spider", "matrix" -> triggerSpiderTapEffects(hit.rect.centerX(), hit.rect.centerY())
                    "lightning" -> triggerLightningTap(hit.rect.centerX(), hit.rect.centerY())
                }
                spawnKeyEffect(hit.rect)

                listener?.onKeyFeedback(hit.spec.isFunctional || hit.spec.isAction)

                if (hit.spec.action == KeyAction.BACKSPACE) {
                    listener?.onAction(KeyAction.BACKSPACE)
                    handler.postDelayed(backspaceRepeatRunnable, 380L)
                } else if (hit.spec.action == KeyAction.CHARACTER) {
                    if (settings.keyPopup) showPreview(hit)
                    if (hit.spec.subKeys.isNotEmpty()) {
                        handler.postDelayed(longPressRunnable, settings.longPressDelayMs.toLong())
                    }
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                var needsRedraw = false
                for (i in 0 until event.pointerCount) {
                    val pid = event.getPointerId(i)
                    val state = activePointers[pid] ?: continue
                    val x = event.getX(i)
                    val y = event.getY(i)
                    val current = state.key

                    // Spacebar horizontal swipe: live thumb-tracking glide + smooth language switch / cursor step
                    if (current.spec.action == KeyAction.SPACE) {
                        val dx = x - state.downX
                        if (settings.spaceSwipeMode == SpaceSwipeMode.MOVE_CURSOR) {
                            val slopPx = 22f * density
                            if (state.swiped || abs(dx) >= slopPx) {
                                val stepPx = 18f * density
                                val delta = x - state.lastX
                                spaceSwipeOffsetX = (dx * 0.35f).coerceIn(-36f * density, 36f * density)
                                needsRedraw = true
                                if (abs(delta) >= stepPx) {
                                    state.swiped = true
                                    listener?.onCursorStep(if (delta > 0) 1 else -1)
                                    listener?.onKeyFeedback(true)
                                    state.lastX = x
                                }
                            }
                        } else if (!state.swiped) {
                            if (abs(dx) >= 14f * density) {
                                spaceSwipeOffsetX = dx.coerceIn(-62f * density, 62f * density)
                                needsRedraw = true
                            }
                            if (abs(dx) >= 48f * density) {
                                state.swiped = true
                                val dir = if (dx > 0) 1 else -1
                                listener?.onKeyFeedback(true)
                                listener?.onSpaceSwipe(dir)
                                animateSpaceLabelGlide(fromOffset = -dir * 42f * density)
                                animateKeyCrossFade()
                            }
                        }
                        continue
                    }

                    // Backspace swipe left to delete whole word
                    if (current.spec.action == KeyAction.BACKSPACE) {
                        if (!state.swiped && (state.downX - x) >= 46f * density) {
                            state.swiped = true
                            handler.removeCallbacks(backspaceRepeatRunnable)
                            listener?.onBackspaceSwipeWord()
                        }
                        continue
                    }

                    // Glide / Swipe typing (English letters) or core-only key hover
                    if (!state.longPressed && pid == primaryPointerId) {
                        val dragDist = kotlin.math.hypot((x - state.downX).toDouble(), (y - state.downY).toDouble()).toFloat()
                        val hovered = findKeyInCoreAt(x, y)
                        if (hovered != null && hovered != current && hovered.spec.action == KeyAction.CHARACTER) {
                            cancelPendingRunnables()
                            state.key = hovered
                            val ch = hovered.spec.output.firstOrNull()
                            if (settings.glideTyping && activePointers.size == 1 &&
                                ch != null && ch in 'a'..'z' || (ch != null && ch in 'A'..'Z')
                            ) {
                                if (state.glideLetters.isEmpty() || state.glideLetters.last().lowercaseChar() != ch.lowercaseChar()) {
                                    state.glideLetters.append(ch)
                                }
                                if (state.glideLetters.length >= 2 && dragDist >= 40f * density) {
                                    state.isGliding = true
                                    dismissPreview()
                                }
                            }
                            if (!state.isGliding) {
                                if (settings.keyPopup) showPreview(hovered)
                                if (hovered.spec.subKeys.isNotEmpty()) {
                                    handler.postDelayed(longPressRunnable, settings.longPressDelayMs.toLong())
                                }
                            }
                            needsRedraw = true
                        }
                        if (state.isGliding) {
                            glideTrail.add(x to y)
                            if (glideTrail.size > 44) glideTrail.removeAt(0)
                            needsRedraw = true
                        }
                    }
                }
                if (needsRedraw) invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val releasedState = activePointers.remove(pointerId)
                if (pointerId == primaryPointerId) {
                    cancelPendingRunnables()
                    dismissPreview()
                    primaryPointerId = activePointers.keys.lastOrNull() ?: -1
                }
                if (releasedState != null && !releasedState.longPressed) {
                    if (releasedState.isGliding && releasedState.glideLetters.length >= 2) {
                        listener?.onGlideWord(releasedState.glideLetters.toString())
                    } else {
                        when (releasedState.key.spec.action) {
                            KeyAction.CHARACTER -> listener?.onKeyOutput(releasedState.key.spec.output)
                            KeyAction.BACKSPACE -> Unit // already fired on down/repeat
                            KeyAction.SPACE -> {
                                if (!releasedState.swiped) {
                                    listener?.onAction(KeyAction.SPACE)
                                }
                                if (spaceSwipeOffsetX != 0f) {
                                    animateSpaceLabelGlide(fromOffset = spaceSwipeOffsetX)
                                }
                            }
                            else -> listener?.onAction(releasedState.key.spec.action)
                        }
                    }
                }
                if (activePointers.isEmpty()) glideTrail.clear()
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                glideTrail.clear()
                cancelPendingRunnables()
                dismissPreview()
                dismissSubKeys()
                activePointers.clear()
                primaryPointerId = -1
                if (spaceSwipeOffsetX != 0f) animateSpaceLabelGlide(spaceSwipeOffsetX)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun animateSpaceLabelGlide(fromOffset: Float) {
        spaceGlideAnimator?.cancel()
        spaceGlideAnimator = ValueAnimator.ofFloat(fromOffset, 0f).apply {
            duration = 200L
            interpolator = DecelerateInterpolator(2f)
            addUpdateListener {
                spaceSwipeOffsetX = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun animateKeyCrossFade() {
        keyFadeAnimator?.cancel()
        keyFadeAnimator = ValueAnimator.ofFloat(0.32f, 1f).apply {
            duration = 160L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                keyFadeAlpha = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun findKeyInCoreAt(x: Float, y: Float): MeasuredKey? {
        for (mk in measuredKeys) {
            val r = mk.rect
            val mx = r.width() * 0.18f
            val my = r.height() * 0.18f
            if (x >= r.left + mx && x <= r.right - mx && y >= r.top + my && y <= r.bottom - my) {
                return mk
            }
        }
        return null
    }

    private fun drawPure3dFloatingKey(
        canvas: Canvas,
        r: RectF,
        corner: Float,
        baseColor: Int,
        isPressed: Boolean,
        pressDy: Float
    ) {
        val top = r.top + pressDy
        val bottom = r.bottom - (2.4f * density) + pressDy

        // 1. Floating ambient drop shadow beneath the floating 3D keycap
        if (!isPressed) {
            shadowPaint.color = if (palette.isDark) 0x55000000 else 0x240F172A
            canvas.drawRoundRect(
                r.left + 1.5f * density,
                bottom + 1.5f * density,
                r.right - 1.5f * density,
                r.bottom + 3.2f * density,
                corner,
                corner,
                shadowPaint
            )
            // Subtle colored underglow for dark pure-3D themes
            if (palette.isDark) {
                shadowPaint.color = (palette.dividerColor and 0x00FFFFFF) or 0x28000000
                canvas.drawRoundRect(
                    r.left + 2f * density,
                    bottom,
                    r.right - 2f * density,
                    r.bottom + 2.2f * density,
                    corner,
                    corner,
                    shadowPaint
                )
            }
        }

        // 2. Physical 3D extruded side/bottom wall
        val extrudeColor = shadeColor(baseColor, if (palette.isDark) 0.55f else 0.78f)
        extrudePaint.color = extrudeColor
        canvas.drawRoundRect(
            r.left,
            top + 2.5f * density,
            r.right,
            r.bottom + (if (isPressed) 0.6f * density else 1.2f * density),
            corner,
            corner,
            extrudePaint
        )

        // 3. Convex 3D vertical gradient top face
        val topTint = shadeColor(baseColor, if (palette.isDark) 1.32f else 1.04f)
        val bottomTint = shadeColor(baseColor, if (palette.isDark) 0.85f else 0.93f)
        keyPaint.shader = LinearGradient(
            r.left, top, r.left, bottom,
            intArrayOf(topTint, baseColor, bottomTint),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(r.left, top, r.right, bottom, corner, corner, keyPaint)
        keyPaint.shader = null

        // 4. Curved top glossy glass reflection (top 44% of face)
        val glossInsetX = 2.5f * density
        val glossTop = top + 1.4f * density
        val glossBottom = top + (bottom - top) * 0.46f
        glossPaint.shader = LinearGradient(
            r.left, glossTop, r.left, glossBottom,
            intArrayOf(
                if (palette.isDark) 0x5AFFFFFF else 0xCCFFFFFF.toInt(),
                0x08FFFFFF
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(
            r.left + glossInsetX,
            glossTop,
            r.right - glossInsetX,
            glossBottom,
            corner * 0.85f,
            corner * 0.85f,
            glossPaint
        )
        glossPaint.shader = null

        // 5. Crisp specular 3D rim border
        rimPaint.color = if (palette.isDark) {
            (palette.dividerColor and 0x00FFFFFF) or 0x77000000
        } else {
            0xCCFFFFFF.toInt()
        }
        canvas.drawRoundRect(r.left, top, r.right, bottom, corner, corner, rimPaint)
    }

    // ===================== Split keyboard (v1.2.0) =====================

    /** "on" = always, "auto" = landscape phones & tablets/foldables, "off" = never. */
    private fun isSplitActive(viewW: Int): Boolean {
        val cfg = resources.configuration
        val widthDp = viewW / density
        return when (settings.splitMode) {
            "on" -> widthDp >= 320f
            "auto" -> widthDp >= 600f &&
                (cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE || cfg.smallestScreenWidthDp >= 600)
            else -> false
        }
    }

    /**
     * Puts the left half of a row under the left thumb and the right half under the right thumb,
     * with an empty gap in the middle. A space bar that crosses the middle is cut in two halves.
     */
    private fun layoutSplitRow(
        row: List<KeySpec>,
        top: Float,
        bottom: Float,
        hPad: Float,
        usableW: Float,
        keyGapX: Float,
        out: MutableList<MeasuredKey>
    ) {
        val total = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
        val half = total / 2f
        val left = ArrayList<Pair<KeySpec, Float>>()
        val right = ArrayList<Pair<KeySpec, Float>>()
        var acc = 0f
        for (spec in row) {
            val start = acc
            val end = acc + spec.weight
            acc = end
            when {
                end <= half + 0.001f -> left.add(spec to spec.weight)
                start >= half - 0.001f -> right.add(spec to spec.weight)
                spec.action == KeyAction.SPACE -> {
                    left.add(spec to (half - start))
                    right.add(spec to (end - half))
                }
                (half - start) >= (end - half) -> left.add(spec to spec.weight)
                else -> right.add(spec to spec.weight)
            }
        }
        val gap = usableW * 0.22f
        val sideW = (usableW - gap) / 2f
        // Both halves use the same key size; it is sized so the fuller half always fits
        val leftW = left.sumOf { it.second.toDouble() }.toFloat()
        val rightW = right.sumOf { it.second.toDouble() }.toFloat()
        val maxCount = maxOf(left.size, right.size).coerceAtLeast(1)
        val unit = (sideW - keyGapX * (maxCount - 1)) / maxOf(leftW, rightW, half * 0.5f, 1f)
        fun place(items: List<Pair<KeySpec, Float>>, startX: Float, alignRight: Boolean) {
            if (items.isEmpty()) return
            val widths = items.map { it.second * unit }
            val used = widths.sum() + keyGapX * (items.size - 1)
            val x0 = if (alignRight) startX + sideW - used else startX
            var x = x0.coerceAtLeast(startX)
            items.forEachIndexed { i, (spec, _) ->
                out.add(MeasuredKey(spec, RectF(x, top, x + widths[i], bottom)))
                x += widths[i] + keyGapX
            }
        }
        place(left, hPad, alignRight = true)
        place(right, hPad + sideW + gap, alignRight = false)
    }

    // ===================== Key press effects (v1.2.0) =====================
    private class FxParticle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val born: Long, val life: Long, val color: Int, val size: Float, val kind: Int
    )

    private val fxParticles = ArrayList<FxParticle>(64)
    private val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fxTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val fxRandom = java.util.Random()

    private fun spawnKeyEffect(r: RectF) {
        val effect = settings.keyEffect
        if (effect == "none" || effect.isBlank()) return
        val now = android.os.SystemClock.uptimeMillis()
        val cx = r.centerX()
        val cy = r.centerY()
        if (fxParticles.size > 90) fxParticles.subList(0, 30).clear()
        when (effect) {
            "ripple" -> fxParticles.add(FxParticle(cx, cy, 0f, 0f, now, 380L, palette.actionKeyBg, r.height() * 0.9f, 0))
            "sparks" -> repeat(9) {
                val a = fxRandom.nextFloat() * 6.283f
                val sp = (90f + fxRandom.nextFloat() * 160f) * density
                val col = if (it % 2 == 0) 0xFFFFE066.toInt() else palette.actionKeyBg
                fxParticles.add(FxParticle(cx, cy, kotlin.math.cos(a) * sp, kotlin.math.sin(a) * sp, now, 420L, col, 2.4f * density, 1))
            }
            "fire" -> repeat(7) {
                val vx = (fxRandom.nextFloat() - 0.5f) * 70f * density
                val vy = -(110f + fxRandom.nextFloat() * 120f) * density
                val col = when (it % 3) { 0 -> 0xFFFF5A1F.toInt(); 1 -> 0xFFFFB020.toInt(); else -> 0xFFFFE680.toInt() }
                fxParticles.add(FxParticle(cx + (fxRandom.nextFloat() - 0.5f) * r.width() * 0.5f, cy, vx, vy, now, 520L, col, (4f + fxRandom.nextFloat() * 3f) * density, 2))
            }
            "hearts", "stars" -> repeat(3) {
                val vx = (fxRandom.nextFloat() - 0.5f) * 90f * density
                val vy = -(80f + fxRandom.nextFloat() * 90f) * density
                fxParticles.add(FxParticle(cx, cy - r.height() * 0.2f, vx, vy, now, 650L, 0, (13f + fxRandom.nextFloat() * 5f) * density, if (effect == "hearts") 3 else 4))
            }
        }
        postInvalidateOnAnimation()
    }

    private fun drawKeyEffects(canvas: Canvas) {
        if (fxParticles.isEmpty()) return
        val now = android.os.SystemClock.uptimeMillis()
        val iter = fxParticles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            val age = now - p.born
            if (age >= p.life) {
                iter.remove()
                continue
            }
            val t = age / p.life.toFloat()
            val sec = age / 1000f
            val alpha = ((1f - t) * 255).toInt().coerceIn(0, 255)
            when (p.kind) {
                0 -> { // ripple ring
                    fxPaint.style = Paint.Style.STROKE
                    fxPaint.strokeWidth = (3f * (1f - t) + 0.8f) * density
                    fxPaint.color = (p.color and 0x00FFFFFF) or (alpha shl 24)
                    canvas.drawCircle(p.x, p.y, p.size * (0.25f + t), fxPaint)
                    fxPaint.style = Paint.Style.FILL
                }
                1, 2 -> { // sparks / fire embers
                    val drag = if (p.kind == 2) 0.6f else 1f
                    val x = p.x + p.vx * sec * drag
                    val y = p.y + p.vy * sec + (if (p.kind == 1) 260f * density * sec * sec else 0f)
                    fxPaint.style = Paint.Style.FILL
                    fxPaint.color = (p.color and 0x00FFFFFF) or (alpha shl 24)
                    canvas.drawCircle(x, y, p.size * (if (p.kind == 2) (1f - t * 0.6f) else 1f), fxPaint)
                }
                else -> { // floating hearts / stars
                    val x = p.x + p.vx * sec
                    val y = p.y + p.vy * sec
                    fxTextPaint.textSize = p.size
                    fxTextPaint.alpha = alpha
                    canvas.drawText(if (p.kind == 3) "💖" else "⭐", x, y, fxTextPaint)
                }
            }
        }
        if (fxParticles.isNotEmpty()) postInvalidateOnAnimation()
    }

    // ===================== Neon Glow themes (v1.2.0) =====================
    private var neonColorNow = 0
    private val neonFrameRect = RectF()
    private val neonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val neonHsv = FloatArray(3)

    private fun currentNeonColor(): Int {
        val base = palette.neonGlow ?: return 0
        if (!palette.neonRainbow) return base
        // RGB theme: hue slowly travels around the colour wheel
        val t = (android.os.SystemClock.uptimeMillis() % 6000L) / 6000f
        neonHsv[0] = t * 360f
        neonHsv[1] = 0.85f
        neonHsv[2] = 1f
        return Color.HSVToColor(neonHsv)
    }

    private fun drawNeonOutline(canvas: Canvas, r: RectF, corner: Float, color: Int) {
        val rgb = color and 0x00FFFFFF
        neonPaint.color = rgb or 0x22000000
        neonPaint.strokeWidth = 6f * density
        canvas.drawRoundRect(r, corner, corner, neonPaint)
        neonPaint.color = rgb or 0x55000000
        neonPaint.strokeWidth = 3.2f * density
        canvas.drawRoundRect(r, corner, corner, neonPaint)
        neonPaint.color = rgb or 0xEE000000.toInt()
        neonPaint.strokeWidth = 1.3f * density
        canvas.drawRoundRect(r, corner, corner, neonPaint)
    }

    private fun shadeColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    private fun drawAnimated3dBackground(canvas: Canvas, style: String) {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val c1X = w * (0.25f + 0.25f * cos(animPhase))
        val c1Y = h * (0.35f + 0.25f * sin(animPhase))
        val c2X = w * (0.75f + 0.22f * sin(animPhase * 1.2f))
        val c2Y = h * (0.65f + 0.22f * cos(animPhase * 1.2f))

        when (style) {
            "spider" -> {
                drawSpiderWebBackground(canvas, w, h)
                return
            }
            "matrix" -> {
                drawMatrixBackground(canvas, w, h)
                return
            }
            "sakura" -> {
                drawSakuraBackground(canvas, w, h)
                return
            }
            "lightning" -> {
                drawLightningBackground(canvas, w, h)
                return
            }
            "stars" -> {
                drawStarfield(canvas, w, h)
                return
            }
            "synthwave" -> {
                drawSynthwave(canvas, w, h)
                return
            }
            "borealis" -> {
                drawBorealis(canvas, w, h)
                return
            }
            "bubbles" -> {
                drawFloatingParticles(canvas, w, h, kind = 0)
                return
            }
            "snow" -> {
                drawFloatingParticles(canvas, w, h, kind = 1)
                return
            }
            "hearts" -> {
                drawFloatingParticles(canvas, w, h, kind = 2)
                return
            }
            "fireflies" -> {
                drawFloatingParticles(canvas, w, h, kind = 3)
                return
            }
        }

        val (orb1, orb2) = when (style) {
            "aurora" -> 0x6606B6D4 to 0x669333EA
            "crystal" -> 0x6606B6D4 to 0x663B82F6
            "gold" -> 0x66F59E0B to 0x55D97706
            "ruby" -> 0x66EC4899 to 0x66E11D48
            "pearl" -> 0x55FFFFFF to 0x4460A5FA
            "cyber" -> 0x66D946EF to 0x666366F1
            "sunset" -> 0x66F59E0B to 0x66EC4899
            "emerald" -> 0x6610B981 to 0x6606B6D4
            // Premium "orb" themes: glow colors come from the theme itself
            else -> ((palette.actionKeyBg and 0x00FFFFFF) or 0x66000000) to
                ((palette.dividerColor and 0x00FFFFFF) or 0x55000000)
        }

        animBgPaint.shader = RadialGradient(c1X, c1Y, w * 0.55f, intArrayOf(orb1, 0x00000000), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, animBgPaint)

        animBgPaint.shader = RadialGradient(c2X, c2Y, w * 0.52f, intArrayOf(orb2, 0x00000000), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, animBgPaint)
        animBgPaint.shader = null
    }

    private fun triggerSpiderTapEffects(cx: Float, cy: Float) {
        val now = android.os.SystemClock.uptimeMillis()
        nextWaveHue = (nextWaveHue + 52f) % 360f
        rgbWaves.add(RgbWave(cx, cy, now, nextWaveHue))
        if (rgbWaves.size > 6) rgbWaves.removeAt(0)

        // Startle the nearest 1-2 spiders so they drop down on their silk thread and climb back up!
        val w = width.toFloat().coerceAtLeast(1f)
        val sorted = hangingSpiders.sortedBy { abs(it.xFrac * w - cx) }
        sorted.take(2).forEachIndexed { idx, sp ->
            val dist = abs(sp.xFrac * w - cx)
            if (idx == 0 || dist < w * 0.24f) {
                if (now - sp.dropStartMs > 650L) {
                    sp.dropStartMs = now
                }
            }
        }
    }

    private fun drawSpiderWebBackground(canvas: Canvas, w: Float, h: Float) {
        // 1. Spider-Verse midnight crimson & electric cyan glowing aura
        val r1X = w * (0.28f + 0.18f * cos(animPhase))
        val r1Y = h * (0.25f + 0.14f * sin(animPhase * 1.1f))
        animBgPaint.shader = RadialGradient(
            r1X, r1Y, w * 0.62f,
            intArrayOf(0x66E11D48, 0x220EA5E9, 0x00000000),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, animBgPaint)

        val r2X = w * (0.74f + 0.16f * sin(animPhase * 0.9f))
        val r2Y = h * (0.72f + 0.14f * cos(animPhase * 1.2f))
        animBgPaint.shader = RadialGradient(
            r2X, r2Y, w * 0.56f,
            intArrayOf(0x552563EB, 0x229333EA, 0x00000000),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, animBgPaint)
        animBgPaint.shader = null

        // 2. Full-keyboard 3D glowing Spider Web (radial spokes + concentric silk rings)
        val webCx = w * 0.5f + sin(animPhase * 0.5f) * 6f * density
        val webCy = h * 0.38f
        val maxR = kotlin.math.hypot(w.toDouble(), h.toDouble()).toFloat() * 0.65f
        val spokes = 14

        // Spokes
        webPaint.strokeWidth = 1.1f * density
        webPaint.color = 0x55F43F5E
        for (i in 0 until spokes) {
            val angle = (i * (2.0 * Math.PI / spokes)).toFloat()
            val ex = webCx + cos(angle) * maxR
            val ey = webCy + sin(angle) * maxR
            canvas.drawLine(webCx, webCy, ex, ey, webPaint)
        }

        // Concentric silk rings with subtle RGB/crimson-cyan shimmer
        val rings = 6
        for (ring in 1..rings) {
            val rad = maxR * (ring.toFloat() / rings)
            val shimmer = (0.5f + 0.5f * sin(animPhase * 2f - ring * 0.7f))
            webPaint.strokeWidth = (0.9f + shimmer * 0.5f) * density
            webPaint.color = if (ring % 2 == 0) {
                Color.argb((70 + (shimmer * 45).toInt()), 56, 189, 248) // Electric Cyan
            } else {
                Color.argb((75 + (shimmer * 50).toInt()), 251, 113, 133) // Neon Crimson
            }
            for (i in 0 until spokes) {
                val a1 = (i * (2.0 * Math.PI / spokes)).toFloat()
                val a2 = (((i + 1) % spokes) * (2.0 * Math.PI / spokes)).toFloat()
                val x1 = webCx + cos(a1) * rad
                val y1 = webCy + sin(a1) * rad
                val x2 = webCx + cos(a2) * rad
                val y2 = webCy + sin(a2) * rad
                canvas.drawLine(x1, y1, x2, y2, webPaint)
            }
        }
    }

    private fun drawSpiderRgbWaves(canvas: Canvas) {
        if (rgbWaves.isEmpty()) return
        val now = android.os.SystemClock.uptimeMillis()
        val maxRadius = width.toFloat() * 0.68f
        val iter = rgbWaves.iterator()
        while (iter.hasNext()) {
            val wave = iter.next()
            val elapsed = now - wave.startMs
            if (elapsed > 780L) {
                iter.remove()
                continue
            }
            val t = (elapsed / 780f).coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t)
            val radius = (18f * density) + eased * maxRadius
            val alpha = ((1f - t) * 210).toInt().coerceIn(0, 210)
            val hue = (wave.hueSeed + t * 240f) % 360f
            val rgbColor = Color.HSVToColor(alpha, floatArrayOf(hue, 0.95f, 1f))
            val innerHue = (hue + 90f) % 360f
            val innerColor = Color.HSVToColor((alpha * 0.65f).toInt(), floatArrayOf(innerHue, 0.95f, 1f))

            rgbWavePaint.strokeWidth = (4.5f * (1f - t * 0.5f)) * density
            rgbWavePaint.color = rgbColor
            canvas.drawCircle(wave.cx, wave.cy, radius, rgbWavePaint)

            rgbWavePaint.strokeWidth = (2.2f * (1f - t * 0.4f)) * density
            rgbWavePaint.color = innerColor
            canvas.drawCircle(wave.cx, wave.cy, (radius * 0.72f).coerceAtLeast(8f * density), rgbWavePaint)
        }
    }

    private fun drawHangingSpiders(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val now = android.os.SystemClock.uptimeMillis()

        for (sp in hangingSpiders) {
            val anchorX = w * sp.xFrac
            val restY = h * sp.restLenFrac

            // Compute drop & climb-back-up animation (total 1350ms)
            val dropExtraY = if (sp.dropStartMs > 0L) {
                val dt = now - sp.dropStartMs
                val maxDrop = (h * 0.62f).coerceAtMost(h - restY - 18f * density)
                when {
                    dt < 0L || dt > 1350L -> 0f
                    dt <= 320L -> {
                        // Fast gravity drop with slight bounce
                        val p = dt / 320f
                        val bounce = p * p
                        maxDrop * bounce
                    }
                    dt <= 520L -> {
                        // Brief hang & recoil bounce at bottom
                        val p = (dt - 320f) / 200f
                        maxDrop * (1f - 0.08f * sin(p * Math.PI.toFloat()))
                    }
                    else -> {
                        // Smooth climb back up the silk thread
                        val p = (dt - 520f) / 830f
                        val smooth = 1f - (p * p * (3f - 2f * p))
                        maxDrop * smooth
                    }
                }
            } else {
                0f
            }

            val swingPx = sin(animPhase * sp.swingSpeed + sp.swingPhase) * (8f * density + dropExtraY * 0.08f)
            val sx = anchorX + swingPx
            val sy = (restY + dropExtraY).coerceIn(10f * density, h - 12f * density)

            // Silk thread from top edge to spider
            webPaint.strokeWidth = 1.1f * density
            webPaint.color = 0xAAFFFFFF.toInt()
            canvas.drawLine(anchorX, 0f, sx, sy, webPaint)

            // Cute stylized 3D Spider (8 legs + abdomen + head + glowing eyes)
            val bodyR = 4.6f * density
            val headR = 2.8f * density

            // 8 spider legs
            webPaint.strokeWidth = 1.15f * density
            webPaint.color = 0xDDF43F5E.toInt()
            val legWiggle = sin(animPhase * 4f + sp.swingPhase) * 1.4f * density
            for (side in listOf(-1f, 1f)) {
                for (legIdx in 0..3) {
                    val ly = sy - 3f * density + legIdx * 2.4f * density
                    val midX = sx + side * (bodyR + 3.2f * density)
                    val midY = ly - (1.8f * density) + if (legIdx % 2 == 0) legWiggle else -legWiggle
                    val tipX = sx + side * (bodyR + 5.8f * density)
                    val tipY = ly + (2.0f * density) + if (legIdx % 2 == 0) -legWiggle else legWiggle
                    canvas.drawLine(sx, ly, midX, midY, webPaint)
                    canvas.drawLine(midX, midY, tipX, tipY, webPaint)
                }
            }

            // Soft neon red aura behind spider
            spiderPaint.color = 0x55EF4444
            canvas.drawCircle(sx, sy, bodyR * 1.65f, spiderPaint)

            // Abdomen (glossy dark crimson)
            spiderPaint.color = 0xEE1E1B4B.toInt()
            canvas.drawCircle(sx, sy - 1.2f * density, bodyR, spiderPaint)
            spiderPaint.color = 0xEEEF4444.toInt()
            canvas.drawCircle(sx, sy - 1.4f * density, bodyR * 0.52f, spiderPaint)

            // Head
            spiderPaint.color = 0xFF0F172A.toInt()
            canvas.drawCircle(sx, sy + bodyR * 0.85f, headR, spiderPaint)

            // Glowing white-cyan Spider-Man eyes
            spiderPaint.color = 0xFF38BDF8.toInt()
            canvas.drawCircle(sx - 1.1f * density, sy + bodyR * 0.95f, 0.9f * density, spiderPaint)
            canvas.drawCircle(sx + 1.1f * density, sy + bodyR * 0.95f, 0.9f * density, spiderPaint)
        }
    }

    // ==================== PREMIUM ANIMATED BACKGROUNDS (v1.0.15) ====================
    private val gradientBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var gradientCacheKey: Int = 0
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val particlePath = android.graphics.Path()

    // Deterministic pseudo-random particle field (generated once, loops seamlessly with animPhase)
    private val particleCount = 46
    private val pX = FloatArray(particleCount)
    private val pY = FloatArray(particleCount)
    private val pSize = FloatArray(particleCount)
    private val pSpeed = IntArray(particleCount)
    private val pPhase = FloatArray(particleCount)

    init {
        var seed = 0x2F6E2B1
        fun rnd(): Float {
            seed = seed xor (seed shl 13)
            seed = seed xor (seed ushr 17)
            seed = seed xor (seed shl 5)
            return ((seed ushr 8) and 0xFFFF) / 65535f
        }
        for (i in 0 until particleCount) {
            pX[i] = rnd()
            pY[i] = rnd()
            pSize[i] = 0.35f + rnd() * 0.65f
            pSpeed[i] = 1 + (rnd() * 2.4f).toInt()
            pPhase[i] = rnd() * 6.2831f
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun drawSoftOrb(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        animBgPaint.shader = RadialGradient(cx, cy, r.coerceAtLeast(1f), intArrayOf(color, 0x00000000), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, animBgPaint)
        animBgPaint.shader = null
    }

    /** Twinkling starfield + drifting nebula glow. */
    private fun drawStarfield(canvas: Canvas, w: Float, h: Float) {
        drawSoftOrb(canvas, w * (0.3f + 0.08f * cos(animPhase)), h * 0.35f, w * 0.55f, withAlpha(palette.actionKeyBg, 0x44))
        drawSoftOrb(canvas, w * (0.78f + 0.06f * sin(animPhase)), h * 0.75f, w * 0.48f, withAlpha(palette.dividerColor, 0x3A))
        for (i in 0 until particleCount) {
            val tw = 0.5f + 0.5f * sin(animPhase * pSpeed[i] + pPhase[i])
            val r = (0.6f + pSize[i] * 1.4f) * density * (0.7f + tw * 0.5f)
            particlePaint.color = Color.argb((70 + tw * 185).toInt(), 255, 255, 255)
            val x = pX[i] * w
            val y = pY[i] * h
            canvas.drawCircle(x, y, r, particlePaint)
            if (pSize[i] > 0.88f) {
                // little 4-point sparkle on the brightest stars
                particleStroke.strokeWidth = 0.8f * density
                particleStroke.color = Color.argb((tw * 150).toInt(), 255, 255, 255)
                val l = r * 3.2f
                canvas.drawLine(x - l, y, x + l, y, particleStroke)
                canvas.drawLine(x, y - l, x, y + l, particleStroke)
            }
        }
    }

    /** Retro neon sun + scrolling perspective grid. */
    private fun drawSynthwave(canvas: Canvas, w: Float, h: Float) {
        val horizon = h * 0.42f
        val sunR = h * 0.30f
        val sunCx = w * 0.5f
        animBgPaint.shader = LinearGradient(
            0f, horizon - sunR, 0f, horizon,
            intArrayOf(withAlpha(0xFFFDE047.toInt(), 0x99), withAlpha(palette.actionKeyBg, 0x99)),
            null, Shader.TileMode.CLAMP
        )
        canvas.save()
        canvas.clipRect(0f, 0f, w, horizon)
        canvas.drawCircle(sunCx, horizon, sunR, animBgPaint)
        canvas.restore()
        animBgPaint.shader = null
        // sun stripes
        particlePaint.color = palette.keyboardBg
        for (k in 0 until 4) {
            val y = horizon - sunR * (0.12f + k * 0.16f)
            canvas.drawRect(sunCx - sunR, y, sunCx + sunR, y + (1.2f + k * 0.9f) * density, particlePaint)
        }
        drawSoftOrb(canvas, sunCx, horizon, w * 0.6f, withAlpha(palette.actionKeyBg, 0x33))
        // grid
        particleStroke.strokeWidth = 1f * density
        particleStroke.color = withAlpha(palette.dividerColor, 0x88)
        canvas.drawLine(0f, horizon, w, horizon, particleStroke)
        val scroll = (animPhase / 6.2831f)
        for (k in 0 until 9) {
            val f = ((k + scroll) / 9f)
            val y = horizon + (h - horizon) * f * f
            particleStroke.color = withAlpha(palette.dividerColor, (40 + 120 * f).toInt())
            canvas.drawLine(0f, y, w, y, particleStroke)
        }
        particleStroke.color = withAlpha(palette.dividerColor, 0x66)
        for (k in -8..8) {
            val xb = sunCx + k * w * 0.16f
            canvas.drawLine(sunCx + k * w * 0.02f, horizon, xb, h, particleStroke)
        }
    }

    /** Flowing northern-lights ribbons. */
    private fun drawBorealis(canvas: Canvas, w: Float, h: Float) {
        val colors = intArrayOf(palette.actionKeyBg, palette.dividerColor, palette.hintText)
        for (band in 0 until 3) {
            particlePath.reset()
            val baseY = h * (0.22f + band * 0.2f)
            val amp = h * (0.08f + band * 0.025f)
            val steps = 24
            for (i in 0..steps) {
                val x = w * i / steps
                val y = baseY + sin(i * 0.45f + animPhase * (1 + band) + band * 1.7f) * amp
                if (i == 0) particlePath.moveTo(x, y) else particlePath.lineTo(x, y)
            }
            particleStroke.strokeWidth = (26f - band * 6f) * density
            particleStroke.shader = LinearGradient(
                0f, baseY - amp, 0f, baseY + amp,
                intArrayOf(withAlpha(colors[band], 0x00), withAlpha(colors[band], 0x55), withAlpha(colors[band], 0x00)),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawPath(particlePath, particleStroke)
            particleStroke.shader = null
        }
    }

    /** kind: 0 = bubbles (rise), 1 = snow (fall), 2 = hearts (rise), 3 = fireflies (drift + glow). */
    private fun drawFloatingParticles(canvas: Canvas, w: Float, h: Float, kind: Int) {
        drawSoftOrb(canvas, w * 0.25f, h * 0.3f, w * 0.5f, withAlpha(palette.actionKeyBg, 0x2E))
        drawSoftOrb(canvas, w * 0.8f, h * 0.8f, w * 0.45f, withAlpha(palette.dividerColor, 0x2A))
        val cycle = animPhase / 6.2831f
        val count = if (kind == 3) 22 else particleCount - 10
        for (i in 0 until count) {
            val travel = (pY[i] + cycle * pSpeed[i]) % 1f
            val sway = sin(animPhase * pSpeed[i] + pPhase[i]) * 10f * density
            val x = pX[i] * w + sway
            val r = (2f + pSize[i] * 5f) * density
            when (kind) {
                0 -> {
                    val y = h + r - travel * (h + 2 * r)
                    particleStroke.strokeWidth = 1.1f * density
                    particleStroke.color = withAlpha(Color.WHITE, 0x77)
                    canvas.drawCircle(x, y, r, particleStroke)
                    particlePaint.color = withAlpha(Color.WHITE, 0x99)
                    canvas.drawCircle(x - r * 0.35f, y - r * 0.35f, r * 0.22f, particlePaint)
                }
                1 -> {
                    val y = -r + travel * (h + 2 * r)
                    particlePaint.color = withAlpha(Color.WHITE, (120 + pSize[i] * 120).toInt())
                    canvas.drawCircle(x, y, r * 0.45f, particlePaint)
                }
                2 -> {
                    val y = h + r - travel * (h + 2 * r)
                    val a = (220 * (1f - travel)).toInt()
                    particlePaint.color = withAlpha(palette.actionKeyBg, a)
                    val s = r * 0.9f
                    particlePath.reset()
                    particlePath.moveTo(x, y + s)
                    particlePath.cubicTo(x - s * 2f, y - s * 0.4f, x - s * 0.6f, y - s * 1.6f, x, y - s * 0.5f)
                    particlePath.cubicTo(x + s * 0.6f, y - s * 1.6f, x + s * 2f, y - s * 0.4f, x, y + s)
                    canvas.drawPath(particlePath, particlePaint)
                }
                else -> {
                    val y = pY[i] * h + cos(animPhase * pSpeed[i] + pPhase[i]) * 12f * density
                    val glow = 0.5f + 0.5f * sin(animPhase * 2 * pSpeed[i] + pPhase[i])
                    drawSoftOrb(canvas, x, y, r * 2.6f, withAlpha(palette.actionKeyBg, (glow * 140).toInt()))
                    particlePaint.color = withAlpha(0xFFFEF9C3.toInt(), (80 + glow * 175).toInt())
                    canvas.drawCircle(x, y, r * 0.35f, particlePaint)
                }
            }
        }
    }

    private fun drawGlideTrail(canvas: Canvas) {
        val count = glideTrail.size
        if (count < 2) return
        val accent = palette.actionKeyBg
        for (i in 1 until count) {
            val frac = i.toFloat() / count
            val (x1, y1) = glideTrail[i - 1]
            val (x2, y2) = glideTrail[i]
            // Outer neon glow
            glideTrailPaint.strokeWidth = (10f * frac + 2f) * density
            glideTrailPaint.color = (accent and 0x00FFFFFF) or ((frac * 95).toInt() shl 24)
            canvas.drawLine(x1, y1, x2, y2, glideTrailPaint)
            // Crisp bright core
            glideTrailPaint.strokeWidth = (3.8f * frac + 1f) * density
            glideTrailPaint.color = Color.argb((frac * 235).toInt(), 255, 255, 255)
            canvas.drawLine(x1, y1, x2, y2, glideTrailPaint)
        }
    }

    private fun triggerLightningTap(cx: Float, cy: Float) {
        val now = android.os.SystemClock.uptimeMillis()
        lightningBolts.add(LightningBolt(cx, cy, now, (cx.toInt() * 31 + cy.toInt())))
        if (lightningBolts.size > 4) lightningBolts.removeAt(0)
    }

    private fun drawMatrixBackground(canvas: Canvas, w: Float, h: Float) {
        animBgPaint.shader = RadialGradient(
            w * 0.5f, h * 0.4f, w * 0.7f,
            intArrayOf(0x4410B981, 0x2206B6D4, 0x00000000),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, animBgPaint)
        animBgPaint.shader = null

        val cols = 16
        val colW = w / cols
        val chars = "01NOX∆Ωλ∑"
        matrixTextPaint.textSize = 11f * density
        val progress = animPhase / (2f * Math.PI.toFloat())
        for (c in 0 until cols) {
            val cx = colW * (c + 0.5f)
            val speed = 1f + (c % 4) * 0.35f
            val headY = ((progress * speed + c * 0.19f) % 1.35f) * h
            for (k in 0 until 6) {
                val y = headY - k * 16f * density
                if (y < -12f || y > h + 12f) continue
                val alpha = (180 - k * 28).coerceIn(25, 190)
                matrixTextPaint.color = if (k == 0) {
                    Color.argb(alpha, 167, 243, 208)
                } else {
                    Color.argb(alpha, 16, 185, 129)
                }
                val ch = chars[(c * 7 + k + (animPhase * 2f).toInt()) % chars.length]
                canvas.drawText(ch.toString(), cx, y, matrixTextPaint)
            }
        }
    }

    private fun drawSakuraBackground(canvas: Canvas, w: Float, h: Float) {
        val r1X = w * (0.3f + 0.2f * cos(animPhase))
        val r1Y = h * (0.3f + 0.15f * sin(animPhase))
        animBgPaint.shader = RadialGradient(
            r1X, r1Y, w * 0.65f,
            intArrayOf(0x55EC4899, 0x22F472B6, 0x00000000),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, animBgPaint)
        animBgPaint.shader = null
    }

    private fun drawSakuraPetals(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val progress = animPhase / (2f * Math.PI.toFloat())
        for (i in 0 until 12) {
            val speed = 0.65f + (i % 3) * 0.25f
            val px = ((i * 0.09f + progress * speed * 0.7f) % 1.1f) * w
            val py = ((i * 0.17f + progress * speed) % 1.15f) * h
            val r = (3.4f + (i % 3) * 1.1f) * density
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate((animPhase * 55f + i * 33f) % 360f)
            spiderPaint.color = if (i % 2 == 0) 0xBBF9A8D4.toInt() else 0xCCF472B6.toInt()
            canvas.drawOval(-r, -r * 0.55f, r, r * 0.55f, spiderPaint)
            canvas.restore()
        }
    }

    private fun drawLightningBackground(canvas: Canvas, w: Float, h: Float) {
        val pulse = 0.5f + 0.5f * sin(animPhase * 2f)
        animBgPaint.shader = RadialGradient(
            w * 0.5f, h * 0.2f, w * 0.72f,
            intArrayOf(Color.argb((60 + (pulse * 45).toInt()), 56, 189, 248), 0x226366F1, 0x00000000),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, animBgPaint)
        animBgPaint.shader = null
    }

    private fun drawLightningBolts(canvas: Canvas) {
        if (lightningBolts.isEmpty()) return
        val now = android.os.SystemClock.uptimeMillis()
        val iter = lightningBolts.iterator()
        while (iter.hasNext()) {
            val bolt = iter.next()
            val dt = now - bolt.startMs
            if (dt > 420L) {
                iter.remove()
                continue
            }
            val alpha = ((1f - dt / 420f) * 240).toInt().coerceIn(0, 240)
            // Draw 3 jagged electric branches radiating from tap point
            for (b in 0 until 3) {
                val baseAngle = ((bolt.seed + b * 120) % 360) * (Math.PI / 180.0)
                var curX = bolt.cx
                var curY = bolt.cy
                for (seg in 1..4) {
                    val step = (20f + seg * 8f) * density
                    val jitter = sin((bolt.seed + seg * 17 + b * 29).toDouble()) * 0.55
                    val nx = curX + (cos(baseAngle + jitter) * step).toFloat()
                    val ny = curY + (sin(baseAngle + jitter) * step).toFloat()
                    // Electric cyan outer glow
                    rgbWavePaint.strokeWidth = 4.2f * density
                    rgbWavePaint.color = Color.argb((alpha * 0.5f).toInt(), 56, 189, 248)
                    canvas.drawLine(curX, curY, nx, ny, rgbWavePaint)
                    // Bright white-blue core
                    rgbWavePaint.strokeWidth = 1.6f * density
                    rgbWavePaint.color = Color.argb(alpha, 240, 249, 255)
                    canvas.drawLine(curX, curY, nx, ny, rgbWavePaint)
                    curX = nx
                    curY = ny
                }
            }
        }
    }

    private fun findKeyAt(x: Float, y: Float): MeasuredKey? {
        for (mk in measuredKeys) {
            if (mk.rect.contains(x, y)) return mk
        }
        // Nearest-edge (not center!) fallback so wide keys like Spacebar and narrow keys like '.' NEVER miss in padding gaps
        var best: MeasuredKey? = null
        var bestDist = Float.MAX_VALUE
        for (mk in measuredKeys) {
            val r = mk.rect
            val cx = x.coerceIn(r.left, r.right)
            val cy = y.coerceIn(r.top, r.bottom)
            val dx = x - cx
            val dy = y - cy
            val d = dx * dx + dy * dy
            if (d < bestDist) {
                bestDist = d
                best = mk
            }
        }
        return best
    }

    private fun showPreview(mk: MeasuredKey) {
        if (!isAttachedToWindow || windowToken == null) return
        val tv = previewTextView ?: TextView(context).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }.also { previewTextView = it }

        tv.text = mk.spec.label
        tv.setTextColor(palette.popupText)
        tv.background = GradientDrawable().apply {
            setColor(palette.popupBg)
            cornerRadius = 10f * density
            setStroke((1f * density).toInt(), palette.dividerColor)
        }

        val popW = (mk.rect.width() * 1.35f).toInt().coerceAtLeast((48 * density).toInt())
        val popH = (58 * density).toInt()

        val popup = previewPopup ?: PopupWindow(tv, popW, popH, false).apply {
            isTouchable = false
            elevation = 8f * density
        }.also { previewPopup = it }

        val loc = IntArray(2)
        getLocationInWindow(loc)
        val px = (loc[0] + mk.rect.centerX() - popW / 2f).toInt().coerceAtLeast(4)
        val py = (loc[1] + mk.rect.top - popH - 6 * density).toInt().coerceAtLeast(4)

        if (popup.isShowing) {
            popup.update(px, py, popW, popH)
        } else {
            runCatching { popup.showAtLocation(this, Gravity.NO_GRAVITY, px, py) }
        }
    }

    private fun showSubKeysPopup(mk: MeasuredKey, subs: List<String>) {
        if (!isAttachedToWindow || windowToken == null) return
        dismissSubKeys()

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding((6 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
            background = GradientDrawable().apply {
                setColor(palette.popupBg)
                cornerRadius = 10f * density
                setStroke((1f * density).toInt(), palette.dividerColor)
            }
        }

        val itemSize = (40 * density).toInt()
        for (ch in subs) {
            val btn = TextView(context).apply {
                text = ch
                gravity = Gravity.CENTER
                setTextColor(palette.popupText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                layoutParams = LinearLayout.LayoutParams(itemSize, itemSize)
                setOnClickListener {
                    listener?.onKeyOutput(ch)
                    listener?.onKeyFeedback(false)
                    dismissSubKeys()
                }
            }
            row.addView(btn)
        }

        val popup = PopupWindow(
            row,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            false
        ).apply {
            isOutsideTouchable = true
            elevation = 10f * density
        }
        subKeysPopup = popup

        val loc = IntArray(2)
        getLocationInWindow(loc)
        val estW = subs.size * itemSize + (12 * density).toInt()
        val px = (loc[0] + mk.rect.centerX() - estW / 2f).toInt()
            .coerceIn(8, (width - estW - 8).coerceAtLeast(8))
        val py = (loc[1] + mk.rect.top - itemSize - 14 * density).toInt().coerceAtLeast(4)
        runCatching { popup.showAtLocation(this, Gravity.NO_GRAVITY, px, py) }
    }

    private fun cancelPendingRunnables() {
        handler.removeCallbacks(backspaceRepeatRunnable)
        handler.removeCallbacks(longPressRunnable)
    }

    fun dismissPopups() {
        cancelPendingRunnables()
        dismissPreview()
        dismissSubKeys()
    }

    private fun dismissPreview() {
        runCatching { previewPopup?.dismiss() }
    }

    private fun dismissSubKeys() {
        runCatching { subKeysPopup?.dismiss() }
        subKeysPopup = null
    }
}
