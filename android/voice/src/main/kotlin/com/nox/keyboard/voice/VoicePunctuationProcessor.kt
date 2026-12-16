package com.nox.keyboard.voice

/**
 * Applies spoken punctuation replacements where supported across languages.
 */
object VoicePunctuationProcessor {

    private val englishRules: List<Pair<Regex, String>> = listOf(
        Regex("\\b(full stop|period)\\b", RegexOption.IGNORE_CASE) to ".",
        Regex("\\bcomma\\b", RegexOption.IGNORE_CASE) to ",",
        Regex("\\bquestion mark\\b", RegexOption.IGNORE_CASE) to "?",
        Regex("\\bexclamation (mark|point)\\b", RegexOption.IGNORE_CASE) to "!",
        Regex("\\bnew line\\b", RegexOption.IGNORE_CASE) to "\n",
    )

    private val bengaliRules: List<Pair<Regex, String>> = listOf(
        Regex("দাঁড়ি|দাড়ি") to "।",
        Regex("কমা") to ",",
        Regex("প্রশ্নবোধক") to "?",
    )

    fun applySpokenPunctuation(text: String, localeTag: String): String {
        if (text.isBlank()) return text
        var result = text.trim()

        val rules = when {
            localeTag.startsWith("bn", ignoreCase = true) -> bengaliRules
            localeTag.startsWith("en", ignoreCase = true) -> englishRules
            else -> emptyList()
        }

        for ((pattern, replacement) in rules) {
            result = pattern.replace(result, replacement)
        }

        // Clean up extra space before punctuation marks
        result = result.replace(Regex("\\s+([.,?!।])"), "$1")
        return result.trim()
    }
}
