package com.nox.keyboard.data

import android.content.Context

data class TypingStats(
    val totalWords: Long,
    val totalChars: Long,
    val todayWords: Long,
    val weekWords: Long,
    val avgWpm: Int,
    val bestWpm: Int,
    val streakDays: Int,
    val bestStreak: Int,
    val emojisSent: Long,
    val activeMinutes: Long
)

/**
 * Counts typing locally (numbers only — never the text itself).
 * Nothing is counted in Incognito mode or in password fields.
 */
object TypingStatsStore {

    private const val PREFS = "nox_typing_stats"
    private const val K_WORDS = "words"
    private const val K_CHARS = "chars"
    private const val K_EMOJI = "emoji"
    private const val K_ACTIVE_MS = "active_ms"
    private const val K_BEST_WPM = "best_wpm"
    private const val K_DAY = "day"            // epoch day of the last typing
    private const val K_DAY_WORDS = "day_words"
    private const val K_STREAK = "streak"
    private const val K_BEST_STREAK = "best_streak"
    private const val K_WEEK_PREFIX = "wk_"   // wk_<epochDay> = words that day (7 kept)

    // In-memory session (flushed in batches so typing stays fast)
    private var pendingWords = 0
    private var pendingChars = 0
    private var pendingEmoji = 0
    private var pendingActiveMs = 0L
    private var lastKeyAt = 0L
    private var burstWords = 0
    private var burstMs = 0L

    private fun epochDay(now: Long = System.currentTimeMillis()): Long {
        val tz = java.util.TimeZone.getDefault()
        return (now + tz.getOffset(now)) / 86_400_000L
    }

    fun onChar(context: Context) {
        val now = System.currentTimeMillis()
        val gap = now - lastKeyAt
        if (lastKeyAt != 0L && gap in 1..4000) {
            pendingActiveMs += gap
            burstMs += gap
        } else {
            // New typing burst → check the speed of the one that just ended
            closeBurst(context)
        }
        lastKeyAt = now
        pendingChars++
        if (pendingChars >= 40) flush(context)
    }

    fun onWord(context: Context) {
        pendingWords++
        burstWords++
        if (pendingWords >= 8) flush(context)
    }

    fun onEmoji(context: Context) {
        pendingEmoji++
        if (pendingEmoji >= 5) flush(context)
    }

    private fun closeBurst(context: Context) {
        if (burstWords >= 10 && burstMs >= 8_000L) {
            val wpm = (burstWords * 60_000L / burstMs).toInt().coerceIn(0, 250)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (wpm > prefs.getInt(K_BEST_WPM, 0)) prefs.edit().putInt(K_BEST_WPM, wpm).apply()
        }
        burstWords = 0
        burstMs = 0L
    }

    fun flush(context: Context) {
        if (pendingWords == 0 && pendingChars == 0 && pendingEmoji == 0 && pendingActiveMs == 0L) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = epochDay()
        val lastDay = prefs.getLong(K_DAY, -1L)
        val e = prefs.edit()
        var streak = prefs.getInt(K_STREAK, 0)
        var dayWords = prefs.getLong(K_DAY_WORDS, 0L)
        if (lastDay != today) {
            streak = if (lastDay == today - 1) streak + 1 else 1
            dayWords = 0L
            e.putLong(K_DAY, today)
            e.putInt(K_STREAK, streak)
            if (streak > prefs.getInt(K_BEST_STREAK, 0)) e.putInt(K_BEST_STREAK, streak)
            // Drop week entries older than 7 days
            prefs.all.keys.filter { it.startsWith(K_WEEK_PREFIX) }.forEach { k ->
                val d = k.removePrefix(K_WEEK_PREFIX).toLongOrNull() ?: return@forEach
                if (d <= today - 7) e.remove(k)
            }
        }
        dayWords += pendingWords
        e.putLong(K_DAY_WORDS, dayWords)
        e.putLong(K_WEEK_PREFIX + today, dayWords)
        e.putLong(K_WORDS, prefs.getLong(K_WORDS, 0L) + pendingWords)
        e.putLong(K_CHARS, prefs.getLong(K_CHARS, 0L) + pendingChars)
        e.putLong(K_EMOJI, prefs.getLong(K_EMOJI, 0L) + pendingEmoji)
        e.putLong(K_ACTIVE_MS, prefs.getLong(K_ACTIVE_MS, 0L) + pendingActiveMs)
        e.apply()
        pendingWords = 0
        pendingChars = 0
        pendingEmoji = 0
        pendingActiveMs = 0L
    }

    fun read(context: Context): TypingStats {
        flush(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = epochDay()
        val lastDay = prefs.getLong(K_DAY, -1L)
        val words = prefs.getLong(K_WORDS, 0L)
        val activeMs = prefs.getLong(K_ACTIVE_MS, 0L)
        val week = (0..6).sumOf { prefs.getLong(K_WEEK_PREFIX + (today - it), 0L) }
        val streakAlive = lastDay == today || lastDay == today - 1
        return TypingStats(
            totalWords = words,
            totalChars = prefs.getLong(K_CHARS, 0L),
            todayWords = if (lastDay == today) prefs.getLong(K_DAY_WORDS, 0L) else 0L,
            weekWords = week,
            avgWpm = if (activeMs >= 30_000L) (words * 60_000L / activeMs).toInt().coerceIn(0, 250) else 0,
            bestWpm = prefs.getInt(K_BEST_WPM, 0),
            streakDays = if (streakAlive) prefs.getInt(K_STREAK, 0) else 0,
            bestStreak = prefs.getInt(K_BEST_STREAK, 0),
            emojisSent = prefs.getLong(K_EMOJI, 0L),
            activeMinutes = activeMs / 60_000L
        )
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        pendingWords = 0; pendingChars = 0; pendingEmoji = 0; pendingActiveMs = 0L
        burstWords = 0; burstMs = 0L; lastKeyAt = 0L
    }
}
