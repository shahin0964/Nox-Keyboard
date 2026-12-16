package com.nox.keyboard.engine.swipe

data class SwipePoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long = 0L,
)

data class KeyCenter(
    val keyChar: String,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
)

data class SwipeConfig(
    val enabled: Boolean = true,
    /**
     * Higher sensitivity lowers the minimum drag threshold and widens key proximity tolerance.
     * Clamped to [0.5f, 2.0f].
     */
    val sensitivity: Float = 1.0f,
    val showTrail: Boolean = true,
) {
    val safeSensitivity: Float get() = sensitivity.coerceIn(0.5f, 2.0f)
}

data class SwipeCandidate(
    val word: String,
    val score: Double,
)

/**
 * Explicit registry of language packs with implemented and verified geometric swipe support.
 * Languages using phonetic transliteration, Pinyin, Romaji, or Hangul Jamo automata are
 * excluded until dedicated swipe models are implemented and tested.
 */
object SwipeLanguageSupport {
    val supportedPackIds: Set<String> = setOf(
        "en_US",
        "es_ES",
        "fr_FR",
        "de_DE",
        "pt_BR",
        "ru_RU",
        "tr_TR",
        "id_ID",
        "it_IT",
        "nl_NL",
    )

    fun isSupported(packId: String): Boolean = supportedPackIds.contains(packId)
}
