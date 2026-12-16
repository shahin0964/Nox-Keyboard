package com.nox.keyboard.languages

import java.text.Normalizer

/**
 * Unicode NFC normalization and combining-character boundary helpers.
 */
object UnicodeNormalizer {

    fun normalizeNfc(text: String): String {
        if (text.isEmpty()) return text
        return Normalizer.normalize(text, Normalizer.Form.NFC)
    }

    /**
     * Deletes the last grapheme/combining sequence or UTF-16 surrogate pair cleanly.
     */
    fun dropLastGrapheme(text: String): String {
        if (text.isEmpty()) return text
        var end = text.length
        while (end > 0) {
            val ch = text[end - 1]
            val type = Character.getType(ch)
            end--
            if (end > 0 && Character.isLowSurrogate(ch) && Character.isHighSurrogate(text[end - 1])) {
                end--
            }
            val isCombining = type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            if (!isCombining) {
                break
            }
        }
        return text.substring(0, end)
    }
}
