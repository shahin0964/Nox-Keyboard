package com.nox.keyboard.engine.swipe

import kotlin.math.hypot

/**
 * Processes raw touch coordinate streams into normalized, arc-length resampled gesture paths
 * and deduplicated key-crossing sequences.
 */
object GesturePathProcessor {

    const val DEFAULT_SAMPLE_COUNT: Int = 24

    fun totalPathLength(points: List<SwipePoint>): Float {
        if (points.size < 2) return 0f
        var length = 0f
        for (i in 1 until points.size) {
            length += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }
        return length
    }

    /**
     * Distinguishes an intentional continuous swipe from a normal key tap.
     * Prevents accidental text insertion during fast tap typing.
     */
    fun isValidSwipe(
        points: List<SwipePoint>,
        averageKeyWidthPx: Float,
        config: SwipeConfig,
    ): Boolean {
        if (!config.enabled || points.size < 3 || averageKeyWidthPx <= 0f) return false
        val minDistancePx = (averageKeyWidthPx * 1.15f) / config.safeSensitivity
        return totalPathLength(points) >= minDistancePx
    }

    /**
     * Extracts the deduplicated sequence of keys crossed along the gesture path.
     */
    fun extractKeySequence(
        points: List<SwipePoint>,
        keyCenters: List<KeyCenter>,
    ): List<String> {
        if (points.isEmpty() || keyCenters.isEmpty()) return emptyList()
        val sequence = ArrayList<String>()
        for (pt in points) {
            val nearest = findNearestKey(pt.x, pt.y, keyCenters) ?: continue
            val normalized = nearest.keyChar.lowercase()
            if (sequence.lastOrNull() != normalized) {
                sequence.add(normalized)
            }
        }
        return sequence
    }

    /**
     * Resamples an arbitrary polyline into exactly [sampleCount] evenly spaced points
     * along its arc length (screen-size and speed invariant).
     */
    fun resample(
        points: List<SwipePoint>,
        sampleCount: Int = DEFAULT_SAMPLE_COUNT,
    ): List<SwipePoint> {
        if (points.isEmpty() || sampleCount <= 0) return emptyList()
        if (points.size == 1 || sampleCount == 1) {
            return List(sampleCount) { points.first() }
        }

        val totalLen = totalPathLength(points)
        if (totalLen <= 0.001f) {
            return List(sampleCount) { points.first() }
        }

        val interval = totalLen / (sampleCount - 1)
        val result = ArrayList<SwipePoint>(sampleCount)
        result.add(points.first())

        var accumulated = 0f
        var prev = points.first()
        var i = 1
        while (i < points.size && result.size < sampleCount) {
            val curr = points[i]
            val segLen = hypot(curr.x - prev.x, curr.y - prev.y)
            if (segLen <= 0.0001f) {
                i++
                continue
            }
            if (accumulated + segLen >= interval) {
                val ratio = (interval - accumulated) / segLen
                val nx = prev.x + ratio * (curr.x - prev.x)
                val ny = prev.y + ratio * (curr.y - prev.y)
                val interpolated = SwipePoint(nx, ny, curr.timestampMs)
                result.add(interpolated)
                prev = interpolated
                accumulated = 0f
            } else {
                accumulated += segLen
                prev = curr
                i++
            }
        }

        while (result.size < sampleCount) {
            result.add(points.last())
        }
        return result
    }

    fun findNearestKey(x: Float, y: Float, keyCenters: List<KeyCenter>): KeyCenter? {
        var best: KeyCenter? = null
        var bestDist = Float.MAX_VALUE
        for (key in keyCenters) {
            val d = hypot(x - key.centerX, y - key.centerY)
            if (d < bestDist) {
                bestDist = d
                best = key
            }
        }
        return best
    }
}
