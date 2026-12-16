package com.nox.keyboard.languages.composers

import com.nox.keyboard.languages.CompositionResult
import com.nox.keyboard.languages.OfflineDictionary
import com.nox.keyboard.languages.TextComposer
import com.nox.keyboard.languages.UnicodeNormalizer

/**
 * Direct & RTL script composer with Unicode NFC normalization,
 * combining diacritic preservation, and offline dictionary prefix suggestions.
 */
class DirectTextComposer : TextComposer {
    private var buffer: String = ""

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text.isEmpty()) return currentState()
        val isBoundary = text.length == 1 && !text[0].isLetterOrDigit() &&
            Character.getType(text[0]) != Character.NON_SPACING_MARK.toInt() &&
            Character.getType(text[0]) != Character.COMBINING_SPACING_MARK.toInt()

        if (isBoundary) {
            val committed = UnicodeNormalizer.normalizeNfc(buffer + text)
            buffer = ""
            return CompositionResult(committedText = committed)
        }

        buffer = UnicodeNormalizer.normalizeNfc(buffer + text)
        val candidates = dictionary.suggestPrefix(buffer)
        return CompositionResult(
            composingText = buffer,
            candidates = candidates,
            rawBuffer = buffer,
        )
    }

    override fun onBackspace(dictionary: OfflineDictionary): CompositionResult {
        if (buffer.isEmpty()) return CompositionResult()
        buffer = UnicodeNormalizer.dropLastGrapheme(buffer)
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
}
