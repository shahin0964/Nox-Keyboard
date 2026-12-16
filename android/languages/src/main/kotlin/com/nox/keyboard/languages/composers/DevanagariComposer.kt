package com.nox.keyboard.languages.composers

import com.nox.keyboard.languages.CompositionResult
import com.nox.keyboard.languages.OfflineDictionary
import com.nox.keyboard.languages.TextComposer
import com.nox.keyboard.languages.UnicodeNormalizer

/**
 * Real Hindi Devanagari composer.
 * Automatically transforms standalone vowels typed after Devanagari consonants into
 * dependent matras (ा ि ी ु ू ृ े ै ो ौ) and supports halant (्) conjunct composition.
 */
class DevanagariComposer : TextComposer {
    private var buffer: String = ""

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text.isEmpty()) return currentState()
        if (text.length == 1 && (text[0].isWhitespace() || text == "।" || text == "," || text == "?")) {
            val committed = UnicodeNormalizer.normalizeNfc(buffer + text)
            buffer = ""
            return CompositionResult(committedText = committed)
        }

        val lastChar = buffer.lastOrNull()
        val mapped = if (lastChar != null && isDevanagariConsonant(lastChar)) {
            vowelToMatra[text] ?: text
        } else {
            text
        }

        buffer = UnicodeNormalizer.normalizeNfc(buffer + mapped)
        val candidates = (listOf(buffer) + dictionary.suggestPrefix(buffer)).distinct().take(5)
        return CompositionResult(
            composingText = buffer,
            candidates = candidates,
            rawBuffer = buffer,
        )
    }

    override fun onBackspace(dictionary: OfflineDictionary): CompositionResult {
        if (buffer.isEmpty()) return CompositionResult()
        buffer = buffer.dropLast(1)
        val candidates = if (buffer.isNotEmpty()) dictionary.suggestPrefix(buffer) else emptyList()
        return CompositionResult(
            composingText = buffer,
            candidates = candidates,
            rawBuffer = buffer,
        )
    }

    override fun onSelectCandidate(candidate: String): CompositionResult {
        buffer = ""
        return CompositionResult(committedText = UnicodeNormalizer.normalizeNfc(candidate))
    }

    override fun flush(): CompositionResult {
        val committed = UnicodeNormalizer.normalizeNfc(buffer)
        buffer = ""
        return CompositionResult(committedText = committed)
    }

    override fun reset() {
        buffer = ""
    }

    override fun currentState(): CompositionResult =
        CompositionResult(composingText = buffer, rawBuffer = buffer)

    companion object {
        private val vowelToMatra = mapOf(
            "आ" to "\u093E",
            "इ" to "\u093F",
            "ई" to "\u0940",
            "उ" to "\u0941",
            "ऊ" to "\u0942",
            "ऋ" to "\u0943",
            "ए" to "\u0947",
            "ऐ" to "\u0948",
            "ओ" to "\u094B",
            "औ" to "\u094C",
        )

        private fun isDevanagariConsonant(ch: Char): Boolean = ch in '\u0915'..'\u0939'
    }
}
