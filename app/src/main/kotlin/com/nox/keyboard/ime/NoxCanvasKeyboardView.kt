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

    // Touch state (supports multi-touch rollover)
    private val activePointers = HashMap<Int, MeasuredKey>()
    private var primaryPointerId: Int = -1
    private var downX: Float = 0f
    private var downY: Float = 0f
    private var lastCursorX: Float = 0f
    private var spaceSwiped: Boolean = false
    private var spaceSwipeOffsetX: Float = 0f
    private var keyFadeAlpha: Float = 1f
    private var spaceGlideAnimator: ValueAnimator? = null
    private var keyFadeAnimator: ValueAnimator? = null
    private var backspaceSwiped: Boolean = false
    private var longPressTriggered: Boolean = false

    private val handler = Handler(Looper.getMainLooper())
    private var previewPopup: PopupWindow? = null
    private var previewTextView: TextView? = null
    private var subKeysPopup: PopupWindow? = null

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            val active = activePointers[primaryPointerId]
            if (active?.spec?.action == KeyAction.BACKSPACE) {
                listener?.onAction(KeyAction.BACKSPACE)
                listener?.onKeyFeedback(true)
                handler.postDelayed(this, 55L)
            }
        }
    }

    private val longPressRunnable = Runnable {
        val active = activePointers[primaryPointerId] ?: return@Runnable
        if (spaceSwiped || backspaceSwiped) return@Runnable
        if (active.spec.output == "," && active.spec.hint == "😀") {
            longPressTriggered = true
            dismissPreview()
            listener?.onKeyFeedback(true)
            listener?.onLongPressEmojiKey()
            return@Runnable
        }
        val subs = active.spec.subKeys
        if (subs.isNotEmpty()) {
            longPressTriggered = true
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
        val rowCountChanged = rows.size != newRows.size || settings.heightScalePercent != newSettings.heightScalePercent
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
        val scaledRowDp = baseRowDp * (settings.heightScalePercent / 100f)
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
        rows.forEachIndexed { rowIdx, row ->
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            // Symmetrical inset for 9-key home rows (Ridmik / Gboard look)
            val isNineLetterRow = row.size == 9 && row.all { it.action == KeyAction.CHARACTER }
            val sideInset = if (isNineLetterRow) (usableW / 10f) * 0.5f else 0f
            val rowUsableW = usableW - sideInset * 2f
            val totalGaps = keyGapX * (row.size - 1)
            val unitW = (rowUsableW - totalGaps) / totalWeight

            var curX = hPad + sideInset
            val top = vPad + rowIdx * (rowH + keyGapY)
            val bottom = top + rowH

            for (spec in row) {
                val kw = unitW * spec.weight
                out.add(MeasuredKey(spec, RectF(curX, top, curX + kw, bottom)))
                curX += kw + keyGapX
            }
        }
        measuredKeys = out
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 1. Background color, live 3D animated wave, or custom photo
        canvas.drawColor(palette.keyboardBg)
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

        val pressedKeys = activePointers.values.toSet()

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

            // Corner hint label (top-right)
            if (settings.showHintLabels && spec.hint.isNotEmpty()) {
                hintPaint.color = palette.hintText
                hintPaint.textSize = 10.5f * density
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
                spacePaint.textSize = 14f * density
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
                labelPaint.textSize = when {
                    spec.label.length >= 3 -> 14.5f * density
                    spec.isFunctional -> 19.5f * density
                    else -> 22.5f * density
                }
                val baseY = r.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2f + pressDy
                canvas.drawText(spec.label, r.centerX(), baseY, labelPaint)
                labelPaint.alpha = 255
            }
        }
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

                // Multi-touch rollover: commit previous finger's character OR space key immediately so fast typing NEVER drops Space!
                if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN && primaryPointerId != -1) {
                    val prevKey = activePointers.remove(primaryPointerId)
                    if (prevKey != null && !longPressTriggered) {
                        when (prevKey.spec.action) {
                            KeyAction.CHARACTER -> listener?.onKeyOutput(prevKey.spec.output)
                            KeyAction.SPACE -> if (!spaceSwiped) listener?.onAction(KeyAction.SPACE)
                            else -> Unit
                        }
                    }
                    cancelPendingRunnables()
                    dismissPreview()
                }

                primaryPointerId = pointerId
                activePointers[pointerId] = hit
                downX = x
                downY = y
                lastCursorX = x
                spaceSwiped = false
                backspaceSwiped = false
                longPressTriggered = false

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
                if (pointerId != primaryPointerId && event.findPointerIndex(primaryPointerId) < 0) return true
                val idx = event.findPointerIndex(primaryPointerId)
                if (idx < 0) return true
                val x = event.getX(idx)
                val y = event.getY(idx)
                val current = activePointers[primaryPointerId] ?: return true

                // Spacebar horizontal swipe: live thumb-tracking glide + smooth language switch / cursor step
                if (current.spec.action == KeyAction.SPACE) {
                    val dx = x - downX
                    if (settings.spaceSwipeMode == SpaceSwipeMode.MOVE_CURSOR) {
                        val slopPx = 22f * density
                        if (spaceSwiped || abs(dx) >= slopPx) {
                            val stepPx = 18f * density
                            val delta = x - lastCursorX
                            spaceSwipeOffsetX = (dx * 0.35f).coerceIn(-36f * density, 36f * density)
                            invalidate()
                            if (abs(delta) >= stepPx) {
                                spaceSwiped = true
                                listener?.onCursorStep(if (delta > 0) 1 else -1)
                                listener?.onKeyFeedback(true)
                                lastCursorX = x
                            }
                        }
                    } else {
                        if (!spaceSwiped) {
                            if (abs(dx) >= 14f * density) {
                                spaceSwipeOffsetX = dx.coerceIn(-62f * density, 62f * density)
                                invalidate()
                            }
                            if (abs(dx) >= 48f * density) {
                                spaceSwiped = true
                                val dir = if (dx > 0) 1 else -1
                                listener?.onKeyFeedback(true)
                                listener?.onSpaceSwipe(dir)
                                animateSpaceLabelGlide(fromOffset = -dir * 42f * density)
                                animateKeyCrossFade()
                            }
                        }
                    }
                    return true
                }

                // Backspace swipe left to delete whole word
                if (current.spec.action == KeyAction.BACKSPACE) {
                    if (!backspaceSwiped && (downX - x) >= 46f * density) {
                        backspaceSwiped = true
                        handler.removeCallbacks(backspaceRepeatRunnable)
                        listener?.onBackspaceSwipeWord()
                    }
                    return true
                }

                // Only switch hovered key if finger clearly enters inner core of a different key (prevents typing mismatch!)
                if (!longPressTriggered) {
                    val hovered = findKeyInCoreAt(x, y)
                    if (hovered != null && hovered != current && hovered.spec.action == KeyAction.CHARACTER) {
                        cancelPendingRunnables()
                        activePointers[primaryPointerId] = hovered
                        if (settings.keyPopup) showPreview(hovered)
                        if (hovered.spec.subKeys.isNotEmpty()) {
                            handler.postDelayed(longPressRunnable, settings.longPressDelayMs.toLong())
                        }
                        invalidate()
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                cancelPendingRunnables()
                dismissPreview()
                val released = activePointers.remove(pointerId)
                if (pointerId == primaryPointerId) {
                    primaryPointerId = -1
                }
                if (released != null && !longPressTriggered) {
                    when (released.spec.action) {
                        KeyAction.CHARACTER -> listener?.onKeyOutput(released.spec.output)
                        KeyAction.BACKSPACE -> Unit // already fired on down/repeat
                        KeyAction.SPACE -> {
                            if (!spaceSwiped) {
                                listener?.onAction(KeyAction.SPACE)
                            }
                            if (spaceSwipeOffsetX != 0f) {
                                animateSpaceLabelGlide(fromOffset = spaceSwipeOffsetX)
                            }
                        }
                        else -> listener?.onAction(released.spec.action)
                    }
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                cancelPendingRunnables()
                dismissPreview()
                dismissSubKeys()
                activePointers.clear()
                primaryPointerId = -1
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

        val (orb1, orb2) = when (style) {
            "crystal" -> 0x6606B6D4 to 0x663B82F6
            "gold" -> 0x66F59E0B to 0x55D97706
            "ruby" -> 0x66EC4899 to 0x66E11D48
            "pearl" -> 0x55FFFFFF to 0x4460A5FA
            "cyber" -> 0x66D946EF to 0x666366F1
            "sunset" -> 0x66F59E0B to 0x66EC4899
            "emerald" -> 0x6610B981 to 0x6606B6D4
            else -> 0x6606B6D4 to 0x669333EA
        }

        animBgPaint.shader = RadialGradient(c1X, c1Y, w * 0.55f, intArrayOf(orb1, 0x00000000), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, animBgPaint)

        animBgPaint.shader = RadialGradient(c2X, c2Y, w * 0.52f, intArrayOf(orb2, 0x00000000), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, animBgPaint)
        animBgPaint.shader = null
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
