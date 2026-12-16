package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.TypedValue
import android.view.View
import com.nox.keyboard.engine.swipe.SwipePoint

/**
 * Pure native Android overlay drawing a smooth, anti-aliased gesture trail during swipe typing.
 */
class SwipeTrailOverlayView(
    context: Context,
) : View(context) {

    private val trailPath = Path()
    private val trailPoints = ArrayList<SwipePoint>(64)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            5f,
            resources.displayMetrics,
        )
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setTrailColor(colorArgb: Int) {
        paint.color = colorArgb
        paint.alpha = 190
    }

    fun updatePoints(points: List<SwipePoint>) {
        trailPoints.clear()
        trailPoints.addAll(points)
        rebuildPath()
        invalidate()
    }

    fun clearTrail() {
        if (trailPoints.isEmpty()) return
        trailPoints.clear()
        trailPath.reset()
        invalidate()
    }

    private fun rebuildPath() {
        trailPath.reset()
        if (trailPoints.size < 2) return
        trailPath.moveTo(trailPoints[0].x, trailPoints[0].y)
        for (i in 1 until trailPoints.size) {
            val prev = trailPoints[i - 1]
            val curr = trailPoints[i]
            val midX = (prev.x + curr.x) * 0.5f
            val midY = (prev.y + curr.y) * 0.5f
            trailPath.quadTo(prev.x, prev.y, midX, midY)
        }
        val last = trailPoints.last()
        trailPath.lineTo(last.x, last.y)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!trailPath.isEmpty) {
            canvas.drawPath(trailPath, paint)
        }
    }
}
