package com.nox.keyboard.ime

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.sin

/**
 * Animated 3D glowing Voice Microphone orb with pulsing neon wave rings
 * and live sound-wave equalizer bars.
 */
class AnimatedVoiceMicView(context: Context) : View(context) {

    private var isListening: Boolean = false
    private var phase: Float = 0f

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeCap = Paint.Cap.ROUND
    }

    private val animator = ValueAnimator.ofFloat(0f, (Math.PI * 2.0).toFloat()).apply {
        duration = 1600L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setListening(listening: Boolean) {
        isListening = listening
        if (!animator.isStarted) animator.start()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animator.isStarted) animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val minDim = minOf(width, height).toFloat()
        val orbR = minDim * 0.27f

        // 1. Pulsing 3D neon outer rings
        val ringCount = if (isListening) 3 else 2
        for (i in 0 until ringCount) {
            val offset = (phase / (Math.PI * 2.0).toFloat() + i / ringCount.toFloat()) % 1f
            val r = orbR + offset * (minDim * 0.21f)
            val alpha = ((1f - offset) * (if (isListening) 180 else 95)).toInt().coerceIn(0, 255)
            ringPaint.color = if (i % 2 == 0) Color.argb(alpha, 56, 189, 248) else Color.argb(alpha, 217, 70, 239)
            ringPaint.strokeWidth = (3.5f - offset * 2f) * resources.displayMetrics.density
            canvas.drawCircle(cx, cy, r, ringPaint)
        }

        // 2. Soft ambient glow behind orb
        orbPaint.shader = RadialGradient(
            cx, cy, orbR * 1.45f,
            intArrayOf(0x886366F1.toInt(), 0x33D946EF, 0x00000000),
            floatArrayOf(0.3f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, orbR * 1.45f, orbPaint)

        // 3. 3D gradient sphere orb
        val pulseScale = if (isListening) 1f + 0.05f * sin(phase * 2f) else 1f
        val curR = orbR * pulseScale
        orbPaint.shader = LinearGradient(
            cx - curR, cy - curR, cx + curR, cy + curR,
            intArrayOf(0xFF22D3EE.toInt(), 0xFF6366F1.toInt(), 0xFFD946EF.toInt()),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, curR, orbPaint)

        // 4. 3D specular gloss highlight (top-left)
        highlightPaint.shader = RadialGradient(
            cx - curR * 0.32f, cy - curR * 0.32f, curR * 0.7f,
            intArrayOf(0xAAFFFFFF.toInt(), 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx - curR * 0.12f, cy - curR * 0.12f, curR * 0.8f, highlightPaint)

        // 5. Animated sound equalizer bars inside orb (or crisp mic bars when idle)
        val density = resources.displayMetrics.density
        barPaint.strokeWidth = 4f * density
        val barOffsets = floatArrayOf(-14f, -7f, 0f, 7f, 14f)
        val baseHeights = floatArrayOf(8f, 15f, 22f, 15f, 8f)
        barOffsets.forEachIndexed { idx, dxDp ->
            val animFactor = if (isListening) {
                0.55f + 0.55f * kotlin.math.abs(sin(phase * 2f + idx * 0.85f))
            } else {
                0.75f + 0.12f * sin(phase + idx * 0.6f)
            }
            val halfH = (baseHeights[idx] * animFactor * density) / 2f
            val x = cx + dxDp * density
            canvas.drawLine(x, cy - halfH, x, cy + halfH, barPaint)
        }
    }
}
