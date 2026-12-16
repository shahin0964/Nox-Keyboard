package com.nox.keyboard.core.analytics

import kotlin.math.roundToInt

data class DailyTypingStats(
    val dayKey: String,
    val wordsTyped: Int = 0,
    val keystrokes: Int = 0,
    val correctionsOrBackspaces: Int = 0,
    val activeTypingMs: Long = 0L,
    val wordsByLocale: Map<String, Int> = emptyMap(),
) {
    /**
     * Estimated Words Per Minute computed strictly from active typing bursts.
     */
    val estimatedWpm: Int
        get() {
            if (wordsTyped <= 0 || activeTypingMs < 1_000L) return 0
            val minutes = activeTypingMs / 60_000.0
            return (wordsTyped / minutes).roundToInt().coerceIn(1, 250)
        }

    /**
     * Estimated accuracy in [0.0, 1.0] based on keystrokes vs backspace/autocorrect counts.
     */
    val estimatedAccuracy: Double
        get() {
            if (keystrokes <= 0) return 1.0
            val errorRatio = correctionsOrBackspaces.toDouble() / keystrokes.toDouble()
            return (1.0 - errorRatio).coerceIn(0.0, 1.0)
        }
}

data class WeeklyTypingSummary(
    val totalWords: Int,
    val averageWpm: Int,
    val averageAccuracy: Double,
    val wordsByLocale: Map<String, Int>,
    val wpmTrendDelta: Int,
    val daysIncluded: Int,
)

/**
 * Local-first aggregate typing statistics calculator (Patch 15).
 *
 * Privacy guarantees:
 * - Never stores raw keystrokes, characters, or typed messages.
 * - Strictly excludes sensitive fields (password, PIN, incognito).
 * - Can be disabled or reset completely by the user at any time.
 */
class LocalTypingAnalytics(
    var analyticsEnabled: Boolean = true,
) {
    private val dailyBuckets = LinkedHashMap<String, DailyTypingStats>()
    private var lastEventEpochMs: Long = 0L

    fun recordKeystroke(
        dayKey: String,
        nowEpochMs: Long,
        isSensitiveField: Boolean,
        isBackspaceOrCorrection: Boolean = false,
    ) {
        if (!analyticsEnabled || isSensitiveField) return
        val deltaMs = computeActiveDeltaMs(nowEpochMs)
        val current = dailyBuckets[dayKey] ?: DailyTypingStats(dayKey = dayKey)
        dailyBuckets[dayKey] = current.copy(
            keystrokes = current.keystrokes + 1,
            correctionsOrBackspaces = current.correctionsOrBackspaces + if (isBackspaceOrCorrection) 1 else 0,
            activeTypingMs = current.activeTypingMs + deltaMs,
        )
    }

    fun recordWordCommitted(
        dayKey: String,
        localeTag: String,
        nowEpochMs: Long,
        isSensitiveField: Boolean,
    ) {
        if (!analyticsEnabled || isSensitiveField) return
        val deltaMs = computeActiveDeltaMs(nowEpochMs)
        val current = dailyBuckets[dayKey] ?: DailyTypingStats(dayKey = dayKey)
        val updatedLocales = current.wordsByLocale.toMutableMap()
        updatedLocales[localeTag] = (updatedLocales[localeTag] ?: 0) + 1

        dailyBuckets[dayKey] = current.copy(
            wordsTyped = current.wordsTyped + 1,
            activeTypingMs = current.activeTypingMs + deltaMs,
            wordsByLocale = updatedLocales,
        )
    }

    fun dailySummary(dayKey: String): DailyTypingStats =
        dailyBuckets[dayKey] ?: DailyTypingStats(dayKey = dayKey)

    fun weeklySummary(orderedDayKeys: List<String>): WeeklyTypingSummary {
        val buckets = orderedDayKeys.mapNotNull { dailyBuckets[it] }
        if (buckets.isEmpty()) {
            return WeeklyTypingSummary(
                totalWords = 0,
                averageWpm = 0,
                averageAccuracy = 1.0,
                wordsByLocale = emptyMap(),
                wpmTrendDelta = 0,
                daysIncluded = 0,
            )
        }

        val totalWords = buckets.sumOf { it.wordsTyped }
        val wpmBuckets = buckets.filter { it.estimatedWpm > 0 }
        val avgWpm = if (wpmBuckets.isEmpty()) 0 else wpmBuckets.map { it.estimatedWpm }.average().roundToInt()
        val avgAccuracy = buckets.map { it.estimatedAccuracy }.average()

        val mergedLocales = LinkedHashMap<String, Int>()
        buckets.forEach { b ->
            b.wordsByLocale.forEach { (loc, count) ->
                mergedLocales[loc] = (mergedLocales[loc] ?: 0) + count
            }
        }

        val mid = buckets.size / 2
        val earlierWpm = buckets.take(mid).filter { it.estimatedWpm > 0 }.map { it.estimatedWpm }
        val recentWpm = buckets.drop(mid).filter { it.estimatedWpm > 0 }.map { it.estimatedWpm }
        val trendDelta = if (earlierWpm.isNotEmpty() && recentWpm.isNotEmpty()) {
            (recentWpm.average() - earlierWpm.average()).roundToInt()
        } else {
            0
        }

        return WeeklyTypingSummary(
            totalWords = totalWords,
            averageWpm = avgWpm,
            averageAccuracy = avgAccuracy,
            wordsByLocale = mergedLocales,
            wpmTrendDelta = trendDelta,
            daysIncluded = buckets.size,
        )
    }

    fun resetAll() {
        dailyBuckets.clear()
        lastEventEpochMs = 0L
    }

    private fun computeActiveDeltaMs(nowEpochMs: Long): Long {
        val prev = lastEventEpochMs
        lastEventEpochMs = nowEpochMs
        if (prev <= 0L) return 0L
        val diff = nowEpochMs - prev
        return if (diff in 1..MAX_ACTIVE_GAP_MS) diff else 0L
    }

    companion object {
        // Pauses longer than 10 seconds are excluded from active WPM calculation
        private const val MAX_ACTIVE_GAP_MS = 10_000L

        const val CALCULATION_DISCLOSURE: String =
            "All typing statistics are computed locally on-device from aggregate counts. " +
                "Raw keystrokes, messages, passwords, and PINs are never recorded or uploaded."
    }
}
