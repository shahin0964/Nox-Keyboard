package com.nox.keyboard.languages.composers

import com.nox.keyboard.languages.CompositionResult
import com.nox.keyboard.languages.OfflineDictionary
import com.nox.keyboard.languages.TextComposer
import com.nox.keyboard.languages.UnicodeNormalizer

/**
 * Real Bengali Phonetic (Avro-style) transliteration composer.
 * Supports standalone vowels, dependent vowel signs (kar), consonants,
 * hasanta (্) conjuncts (e.g., kt -> ক্ত, nd -> ন্দ, kr -> ক্র), and Bengali punctuation.
 */
class BengaliPhoneticComposer : TextComposer {
    private var rawBuffer: String = ""

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text == ".") {
            val committed = transliterate(rawBuffer) + "।"
            rawBuffer = ""
            return CompositionResult(committedText = committed)
        }
        if (text.length == 1 && !text[0].isLetterOrDigit()) {
            val committed = transliterate(rawBuffer) + text
            rawBuffer = ""
            return CompositionResult(committedText = committed)
        }
        rawBuffer += text
        val composed = transliterate(rawBuffer)
        val candidates = buildList {
            if (composed.isNotEmpty()) add(composed)
            addAll(dictionary.suggestPrefix(composed))
            addAll(dictionary.lookupCandidates(rawBuffer))
        }.distinct().take(6)

        return CompositionResult(
            composingText = composed,
            candidates = candidates,
            rawBuffer = rawBuffer,
        )
    }

    override fun onBackspace(dictionary: OfflineDictionary): CompositionResult {
        if (rawBuffer.isEmpty()) return CompositionResult()
        rawBuffer = rawBuffer.dropLast(1)
        val composed = transliterate(rawBuffer)
        val candidates = if (composed.isNotEmpty()) {
            (listOf(composed) + dictionary.suggestPrefix(composed)).distinct().take(6)
        } else {
            emptyList()
        }
        return CompositionResult(
            composingText = composed,
            candidates = candidates,
            rawBuffer = rawBuffer,
        )
    }

    override fun onSelectCandidate(candidate: String): CompositionResult {
        rawBuffer = ""
        return CompositionResult(committedText = UnicodeNormalizer.normalizeNfc(candidate))
    }

    override fun flush(): CompositionResult {
        val committed = transliterate(rawBuffer)
        rawBuffer = ""
        return CompositionResult(committedText = committed)
    }

    override fun reset() {
        rawBuffer = ""
    }

    override fun currentState(): CompositionResult {
        val composed = transliterate(rawBuffer)
        return CompositionResult(composingText = composed, rawBuffer = rawBuffer)
    }

    companion object {
        private const val HASANTA = "\u09CD"

        private val vowels: Map<String, Pair<String, String>> = linkedMapOf(
            // key -> (standalone vowel, dependent kar)
            "ou" to ("ঔ" to "\u09CC"),
            "oi" to ("ঐ" to "\u09C8"),
            "ee" to ("ঈ" to "\u09C0"),
            "oo" to ("ঊ" to "\u09C2"),
            "rri" to ("ঋ" to "\u09C3"),
            "aa" to ("আ" to "\u09BE"),
            "a" to ("আ" to "\u09BE"),
            "i" to ("ই" to "\u09BF"),
            "I" to ("ঈ" to "\u09C0"),
            "u" to ("উ" to "\u09C1"),
            "U" to ("ঊ" to "\u09C2"),
            "e" to ("এ" to "\u09C7"),
            "o" to ("অ" to ""),
            "O" to ("ও" to "\u09CB"),
        )

        private val consonants: Map<String, String> = linkedMapOf(
            "chh" to "ছ",
            "ksh" to "ক্ষ",
            "ng" to "ং",
            "kh" to "খ",
            "gh" to "ঘ",
            "ch" to "চ",
            "jh" to "ঝ",
            "Th" to "ঠ",
            "Dh" to "ঢ",
            "th" to "থ",
            "dh" to "ধ",
            "ph" to "ফ",
            "bh" to "ভ",
            "sh" to "শ",
            "Sh" to "ষ",
            "Rh" to "ঢ়",
            "k" to "ক",
            "g" to "গ",
            "c" to "চ",
            "j" to "জ",
            "T" to "ট",
            "D" to "ড",
            "N" to "ণ",
            "t" to "ত",
            "d" to "দ",
            "n" to "ন",
            "p" to "প",
            "f" to "ফ",
            "b" to "ব",
            "v" to "ভ",
            "m" to "ম",
            "z" to "য",
            "y" to "য",
            "r" to "র",
            "l" to "ল",
            "s" to "স",
            "S" to "ষ",
            "h" to "হ",
            "R" to "ড়",
        )

        private val digits: Map<Char, Char> = mapOf(
            '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
            '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯',
        )

        fun transliterate(input: String): String {
            if (input.isEmpty()) return ""
            val out = StringBuilder()
            var i = 0
            var prevWasConsonant = false

            while (i < input.length) {
                val ch = input[i]
                if (digits.containsKey(ch)) {
                    out.append(digits.getValue(ch))
                    prevWasConsonant = false
                    i++
                    continue
                }

                // Match longest consonant token first
                val consonantMatch = matchLongest(input, i, consonants.keys)
                if (consonantMatch != null) {
                    val mapped = consonants.getValue(consonantMatch)
                    // Insert hasanta (্) to form conjunct between consecutive consonants (except anusvara ং)
                    if (prevWasConsonant && mapped != "ং") {
                        out.append(HASANTA)
                    }
                    out.append(mapped)
                    prevWasConsonant = mapped != "ং"
                    i += consonantMatch.length
                    continue
                }

                // Match longest vowel token
                val vowelMatch = matchLongest(input, i, vowels.keys)
                if (vowelMatch != null) {
                    val (standalone, kar) = vowels.getValue(vowelMatch)
                    if (prevWasConsonant) {
                        out.append(kar)
                    } else {
                        out.append(standalone)
                    }
                    prevWasConsonant = false
                    i += vowelMatch.length
                    continue
                }

                out.append(ch)
                prevWasConsonant = false
                i++
            }
            return UnicodeNormalizer.normalizeNfc(out.toString())
        }

        private fun matchLongest(text: String, index: Int, keys: Set<String>): String? {
            var best: String? = null
            for (k in keys) {
                if (text.startsWith(k, startIndex = index)) {
                    if (best == null || k.length > best.length) {
                        best = k
                    }
                }
            }
            return best
        }
    }
}

/**
 * Real Bengali Native Script composer.
 * Automatically converts standalone vowels typed after a consonant into dependent vowel signs (kar)
 * and supports explicit hasanta (্) conjunct composition.
 */
class BengaliNativeComposer : TextComposer {
    private var buffer: String = ""

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text.isEmpty()) return currentState()
        if (text.length == 1 && (text[0].isWhitespace() || text == "।" || text == "," || text == "?")) {
            val committed = UnicodeNormalizer.normalizeNfc(buffer + text)
            buffer = ""
            return CompositionResult(committedText = committed)
        }

        val lastChar = buffer.lastOrNull()
        val mapped = if (lastChar != null && isBengaliConsonant(lastChar)) {
            vowelToKar[text] ?: text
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
        private val vowelToKar = mapOf(
            "আ" to "\u09BE",
            "ই" to "\u09BF",
            "ঈ" to "\u09C0",
            "উ" to "\u09C1",
            "ঊ" to "\u09C2",
            "ঋ" to "\u09C3",
            "এ" to "\u09C7",
            "ঐ" to "\u09C8",
            "ও" to "\u09CB",
            "ঔ" to "\u09CC",
        )

        private fun isBengaliConsonant(ch: Char): Boolean = ch in '\u0995'..'\u09B9' || ch in '\u09DC'..'\u09DF'
    }
}
