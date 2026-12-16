package com.nox.keyboard.languages.composers

import com.nox.keyboard.languages.CompositionResult
import com.nox.keyboard.languages.OfflineDictionary
import com.nox.keyboard.languages.TextComposer

/**
 * Real Korean Hangul Jamo automata using the official Unicode Hangul Syllable formula:
 * syllable = 0xAC00 + (choseongIndex * 21 + jungseongIndex) * 28 + jongseongIndex.
 *
 * Supports compound vowels (ㅘ, ㅝ, ㅢ, ...), compound jongseong (ㄳ, ㄺ, ...),
 * batchim splitting (e.g., ㅎ+ㅏ+ㄴ+ㄱ+ㅡ+ㄹ -> 한글, ㄱ+ㅏ+ㄴ+ㅏ -> 가나),
 * and Jamo-level backspace.
 */
class HangulComposer : TextComposer {
    private val committed = StringBuilder()
    private var lIndex: Int = -1
    private var vIndex: Int = -1
    private var tIndex: Int = 0

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text.length != 1) {
            val out = flush().committedText + text
            return CompositionResult(committedText = out)
        }
        val ch = text[0]
        val cho = CHOSEONG.indexOf(ch)
        val jung = JUNGSEONG.indexOf(ch)

        when {
            cho >= 0 -> handleConsonant(cho, ch)
            jung >= 0 -> handleVowel(jung)
            else -> {
                val out = flush().committedText + ch
                return CompositionResult(committedText = out)
            }
        }

        val composed = buildFullText()
        val candidates = if (composed.isNotEmpty()) {
            (listOf(composed) + dictionary.suggestPrefix(composed)).distinct().take(5)
        } else {
            emptyList()
        }
        return CompositionResult(
            composingText = composed,
            candidates = candidates,
            rawBuffer = composed,
        )
    }

    override fun onBackspace(dictionary: OfflineDictionary): CompositionResult {
        when {
            tIndex > 0 -> {
                val split = COMPOUND_JONG_SPLIT[tIndex]
                tIndex = split?.first ?: 0
            }
            vIndex >= 0 -> {
                val split = COMPOUND_JUNG_SPLIT[vIndex]
                vIndex = split?.first ?: -1
            }
            lIndex >= 0 -> {
                lIndex = -1
            }
            committed.isNotEmpty() -> {
                committed.deleteCharAt(committed.lastIndex)
            }
        }
        val composed = buildFullText()
        return CompositionResult(
            composingText = composed,
            candidates = if (composed.isNotEmpty()) dictionary.suggestPrefix(composed) else emptyList(),
            rawBuffer = composed,
        )
    }

    override fun onSelectCandidate(candidate: String): CompositionResult {
        reset()
        return CompositionResult(committedText = candidate)
    }

    override fun flush(): CompositionResult {
        val result = buildFullText()
        reset()
        return CompositionResult(committedText = result)
    }

    override fun reset() {
        committed.clear()
        lIndex = -1
        vIndex = -1
        tIndex = 0
    }

    override fun currentState(): CompositionResult {
        val text = buildFullText()
        return CompositionResult(composingText = text, rawBuffer = text)
    }

    private fun handleConsonant(choIdx: Int, ch: Char) {
        if (lIndex < 0) {
            lIndex = choIdx
            return
        }
        if (vIndex < 0) {
            commitCurrentSyllable()
            lIndex = choIdx
            return
        }
        val jongIdx = JONGSEONG.indexOf(ch)
        if (tIndex == 0 && jongIdx > 0) {
            tIndex = jongIdx
            return
        }
        val combinedJong = COMPOUND_JONG[tIndex to jongIdx]
        if (combinedJong != null) {
            tIndex = combinedJong
            return
        }
        commitCurrentSyllable()
        lIndex = choIdx
    }

    private fun handleVowel(jungIdx: Int) {
        if (lIndex < 0) {
            committed.append(JUNGSEONG[jungIdx])
            return
        }
        if (vIndex < 0) {
            vIndex = jungIdx
            return
        }
        if (tIndex == 0) {
            val combinedJung = COMPOUND_JUNG[vIndex to jungIdx]
            if (combinedJung != null) {
                vIndex = combinedJung
                return
            }
            commitCurrentSyllable()
            committed.append(JUNGSEONG[jungIdx])
            return
        }

        // Batchim splitting: move trailing consonant to become the next syllable's initial consonant
        val split = COMPOUND_JONG_SPLIT[tIndex]
        val nextChoChar = if (split != null) {
            tIndex = split.first
            JONGSEONG[split.second]
        } else {
            val moved = JONGSEONG[tIndex]
            tIndex = 0
            moved
        }
        commitCurrentSyllable()
        lIndex = CHOSEONG.indexOf(nextChoChar)
        vIndex = jungIdx
        tIndex = 0
    }

    private fun commitCurrentSyllable() {
        val syllable = currentSyllableString()
        if (syllable.isNotEmpty()) {
            committed.append(syllable)
        }
        lIndex = -1
        vIndex = -1
        tIndex = 0
    }

    private fun currentSyllableString(): String {
        if (lIndex >= 0 && vIndex >= 0) {
            val code = 0xAC00 + (lIndex * 21 + vIndex) * 28 + tIndex
            return code.toChar().toString()
        }
        if (lIndex >= 0) return CHOSEONG[lIndex].toString()
        return ""
    }

    private fun buildFullText(): String = committed.toString() + currentSyllableString()

    companion object {
        private val CHOSEONG = charArrayOf(
            'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ',
            'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ',
        )
        private val JUNGSEONG = charArrayOf(
            'ㅏ', 'ㅐ', 'ㅑ', 'ㅒ', 'ㅓ', 'ㅔ', 'ㅕ', 'ㅖ', 'ㅗ', 'ㅘ',
            'ㅙ', 'ㅚ', 'ㅛ', 'ㅜ', 'ㅝ', 'ㅞ', 'ㅟ', 'ㅠ', 'ㅡ', 'ㅢ', 'ㅣ',
        )
        private val JONGSEONG = charArrayOf(
            '\u0000', 'ㄱ', 'ㄲ', 'ㄳ', 'ㄴ', 'ㄵ', 'ㄶ', 'ㄷ', 'ㄹ', 'ㄺ',
            'ㄻ', 'ㄼ', 'ㄽ', 'ㄾ', 'ㄿ', 'ㅀ', 'ㅁ', 'ㅂ', 'ㅄ', 'ㅅ',
            'ㅆ', 'ㅇ', 'ㅈ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ',
        )

        private val COMPOUND_JUNG = mapOf(
            (8 to 0) to 9,   // ㅗ + ㅏ -> ㅘ
            (8 to 1) to 10,  // ㅗ + ㅐ -> ㅙ
            (8 to 20) to 11, // ㅗ + ㅣ -> ㅚ
            (13 to 4) to 14, // ㅜ + ㅓ -> ㅝ
            (13 to 5) to 15, // ㅜ + ㅔ -> ㅞ
            (13 to 20) to 16,// ㅜ + ㅣ -> ㅟ
            (18 to 20) to 19,// ㅡ + ㅣ -> ㅢ
        )
        private val COMPOUND_JUNG_SPLIT = COMPOUND_JUNG.entries.associate { (k, v) -> v to k }

        private val COMPOUND_JONG = mapOf(
            (1 to 19) to 3,  // ㄱ + ㅅ -> ㄳ
            (4 to 22) to 5,  // ㄴ + ㅈ -> ㄵ
            (4 to 27) to 6,  // ㄴ + ㅎ -> ㄶ
            (8 to 1) to 9,   // ㄹ + ㄱ -> ㄺ
            (8 to 16) to 10, // ㄹ + ㅁ -> ㄻ
            (8 to 17) to 11, // ㄹ + ㅂ -> ㄼ
            (8 to 19) to 12, // ㄹ + ㅅ -> ㄽ
            (8 to 25) to 13, // ㄹ + ㅌ -> ㄾ
            (8 to 26) to 14, // ㄹ + ㅍ -> ㄿ
            (8 to 27) to 15, // ㄹ + ㅎ -> ㅀ
            (17 to 19) to 18,// ㅂ + ㅅ -> ㅄ
        )
        private val COMPOUND_JONG_SPLIT = COMPOUND_JONG.entries.associate { (k, v) -> v to k }
    }
}
