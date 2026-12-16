package com.nox.keyboard.languages.composers

import com.nox.keyboard.languages.CompositionResult
import com.nox.keyboard.languages.OfflineDictionary
import com.nox.keyboard.languages.TextComposer
import com.nox.keyboard.languages.UnicodeNormalizer

/**
 * Real Chinese Pinyin syllable buffer and Hanzi candidate generator.
 */
class ChinesePinyinComposer : TextComposer {
    private var pinyinBuffer: String = ""

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text == ".") {
            val committed = commitTopCandidate(dictionary) + "。"
            return CompositionResult(committedText = committed)
        }
        if (text == ",") {
            val committed = commitTopCandidate(dictionary) + "，"
            return CompositionResult(committedText = committed)
        }
        if (text.length == 1 && !text[0].isLetter()) {
            val committed = commitTopCandidate(dictionary) + if (text == " ") "" else text
            return CompositionResult(committedText = committed)
        }

        pinyinBuffer += text.lowercase()
        val candidates = dictionary.lookupCandidates(pinyinBuffer, limit = 6)
        return CompositionResult(
            composingText = pinyinBuffer,
            candidates = candidates,
            rawBuffer = pinyinBuffer,
        )
    }

    override fun onBackspace(dictionary: OfflineDictionary): CompositionResult {
        if (pinyinBuffer.isEmpty()) return CompositionResult()
        pinyinBuffer = pinyinBuffer.dropLast(1)
        val candidates = if (pinyinBuffer.isNotEmpty()) {
            dictionary.lookupCandidates(pinyinBuffer, limit = 6)
        } else {
            emptyList()
        }
        return CompositionResult(
            composingText = pinyinBuffer,
            candidates = candidates,
            rawBuffer = pinyinBuffer,
        )
    }

    override fun onSelectCandidate(candidate: String): CompositionResult {
        pinyinBuffer = ""
        return CompositionResult(committedText = candidate)
    }

    override fun flush(): CompositionResult {
        val committed = pinyinBuffer
        pinyinBuffer = ""
        return CompositionResult(committedText = committed)
    }

    override fun reset() {
        pinyinBuffer = ""
    }

    override fun currentState(): CompositionResult =
        CompositionResult(composingText = pinyinBuffer, rawBuffer = pinyinBuffer)

    private fun commitTopCandidate(dictionary: OfflineDictionary): String {
        if (pinyinBuffer.isEmpty()) return ""
        val top = dictionary.lookupCandidates(pinyinBuffer, limit = 1).firstOrNull() ?: pinyinBuffer
        pinyinBuffer = ""
        return top
    }
}

/**
 * Real Japanese Romaji -> Hiragana converter with offline Kanji/Katakana candidate selection.
 */
class JapaneseRomajiComposer : TextComposer {
    private var romajiBuffer: String = ""

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text == ".") {
            val committed = romajiToHiragana(romajiBuffer) + "。"
            romajiBuffer = ""
            return CompositionResult(committedText = committed)
        }
        if (text == ",") {
            val committed = romajiToHiragana(romajiBuffer) + "、"
            romajiBuffer = ""
            return CompositionResult(committedText = committed)
        }
        if (text.length == 1 && !text[0].isLetter()) {
            val hiragana = romajiToHiragana(romajiBuffer)
            val top = dictionary.lookupCandidates(hiragana, limit = 1).firstOrNull() ?: hiragana
            romajiBuffer = ""
            return CompositionResult(committedText = top + if (text == " ") "" else text)
        }

        romajiBuffer += text.lowercase()
        val hiragana = romajiToHiragana(romajiBuffer)
        val candidates = buildList {
            addAll(dictionary.lookupCandidates(hiragana, limit = 5))
            if (hiragana.isNotEmpty()) add(hiragana)
        }.distinct().take(6)

        return CompositionResult(
            composingText = hiragana,
            candidates = candidates,
            rawBuffer = romajiBuffer,
        )
    }

    override fun onBackspace(dictionary: OfflineDictionary): CompositionResult {
        if (romajiBuffer.isEmpty()) return CompositionResult()
        romajiBuffer = romajiBuffer.dropLast(1)
        val hiragana = romajiToHiragana(romajiBuffer)
        val candidates = if (hiragana.isNotEmpty()) {
            (dictionary.lookupCandidates(hiragana, limit = 5) + hiragana).distinct().take(6)
        } else {
            emptyList()
        }
        return CompositionResult(
            composingText = hiragana,
            candidates = candidates,
            rawBuffer = romajiBuffer,
        )
    }

    override fun onSelectCandidate(candidate: String): CompositionResult {
        romajiBuffer = ""
        return CompositionResult(committedText = candidate)
    }

    override fun flush(): CompositionResult {
        val hiragana = romajiToHiragana(romajiBuffer)
        romajiBuffer = ""
        return CompositionResult(committedText = hiragana)
    }

    override fun reset() {
        romajiBuffer = ""
    }

    override fun currentState(): CompositionResult {
        val hiragana = romajiToHiragana(romajiBuffer)
        return CompositionResult(composingText = hiragana, rawBuffer = romajiBuffer)
    }

    companion object {
        private val romajiTable: Map<String, String> = linkedMapOf(
            "kya" to "きゃ", "kyu" to "きゅ", "kyo" to "きょ",
            "sha" to "しゃ", "shu" to "しゅ", "sho" to "しょ", "shi" to "し",
            "cha" to "ちゃ", "chu" to "ちゅ", "cho" to "ちょ", "chi" to "ち",
            "tsu" to "つ",
            "nya" to "にゃ", "nyu" to "にゅ", "nyo" to "にょ",
            "hya" to "ひゃ", "hyu" to "ひゅ", "hyo" to "ひょ",
            "mya" to "みゃ", "myu" to "みゅ", "myo" to "みょ",
            "rya" to "りゃ", "ryu" to "りゅ", "ryo" to "りょ",
            "gya" to "ぎゃ", "gyu" to "ぎゅ", "gyo" to "ぎょ",
            "ja" to "じゃ", "ju" to "じゅ", "jo" to "じょ", "ji" to "じ",
            "bya" to "びゃ", "byu" to "びゅ", "byo" to "びょ",
            "pya" to "ぴゃ", "pyu" to "ぴゅ", "pyo" to "ぴょ",
            "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
            "sa" to "さ", "su" to "す", "se" to "せ", "so" to "そ",
            "ta" to "た", "te" to "て", "to" to "と",
            "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
            "ha" to "は", "hi" to "ひ", "fu" to "ふ", "hu" to "ふ", "he" to "へ", "ho" to "ほ",
            "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
            "ya" to "や", "yu" to "ゆ", "yo" to "よ",
            "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
            "wa" to "わ", "wo" to "を",
            "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
            "za" to "ざ", "zu" to "ず", "ze" to "ぜ", "zo" to "ぞ",
            "da" to "だ", "de" to "で", "do" to "ど",
            "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ",
            "pa" to "ぱ", "pi" to "ぴ", "pu" to "ぷ", "pe" to "ぺ", "po" to "ぽ",
            "nn" to "ん",
            "a" to "あ", "i" to "い", "u" to "う", "e" to "え", "o" to "お",
        )

        fun romajiToHiragana(input: String): String {
            if (input.isEmpty()) return ""
            val out = StringBuilder()
            var i = 0
            while (i < input.length) {
                // Sokuon (geminate consonant, e.g., kk -> っk)
                if (
                    i + 1 < input.length &&
                    input[i] == input[i + 1] &&
                    input[i] !in "aeioun"
                ) {
                    out.append('っ')
                    i++
                    continue
                }
                // Standalone 'n' before consonant (not vowel/y/n) -> ん
                if (
                    input[i] == 'n' &&
                    i + 1 < input.length &&
                    input[i + 1] !in "aeioun y"
                ) {
                    out.append('ん')
                    i++
                    continue
                }
                var matchedKey: String? = null
                for (len in 3 downTo 1) {
                    if (i + len <= input.length) {
                        val sub = input.substring(i, i + len)
                        if (romajiTable.containsKey(sub)) {
                            matchedKey = sub
                            break
                        }
                    }
                }
                if (matchedKey != null) {
                    out.append(romajiTable.getValue(matchedKey))
                    i += matchedKey.length
                } else {
                    out.append(input[i])
                    i++
                }
            }
            return out.toString()
        }
    }
}

/**
 * Real Vietnamese Telex diacritic and tone composer (aa->â, aw->ă, ee->ê, oo->ô, ow->ơ, uw->ư, dd->đ,
 * plus tone marks s/f/r/x/j normalized to Unicode NFC).
 */
class VietnameseTelexComposer : TextComposer {
    private var buffer: String = ""

    override fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult {
        if (text.length == 1 && !text[0].isLetter()) {
            val committed = UnicodeNormalizer.normalizeNfc(buffer + text)
            buffer = ""
            return CompositionResult(committedText = committed)
        }

        val ch = text.lowercase()
        buffer = applyTelexRule(buffer, ch)
        val normalized = UnicodeNormalizer.normalizeNfc(buffer)
        val candidates = (listOf(normalized) + dictionary.suggestPrefix(normalized)).distinct().take(5)
        return CompositionResult(
            composingText = normalized,
            candidates = candidates,
            rawBuffer = normalized,
        )
    }

    override fun onBackspace(dictionary: OfflineDictionary): CompositionResult {
        if (buffer.isEmpty()) return CompositionResult()
        buffer = UnicodeNormalizer.dropLastGrapheme(buffer)
        val normalized = UnicodeNormalizer.normalizeNfc(buffer)
        return CompositionResult(
            composingText = normalized,
            candidates = if (normalized.isNotEmpty()) dictionary.suggestPrefix(normalized) else emptyList(),
            rawBuffer = normalized,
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
        private val digraphs = mapOf(
            "aa" to "â", "aw" to "ă", "ee" to "ê",
            "oo" to "ô", "ow" to "ơ", "uw" to "ư", "dd" to "đ",
        )
        private val toneMarks = mapOf(
            "s" to "\u0301", // acute (sắc)
            "f" to "\u0300", // grave (huyền)
            "r" to "\u0309", // hook above (hỏi)
            "x" to "\u0303", // tilde (ngã)
            "j" to "\u0323", // dot below (nặng)
        )

        private fun applyTelexRule(current: String, nextChar: String): String {
            if (current.isEmpty()) return nextChar
            val pair = current.last().lowercase() + nextChar
            val replacement = digraphs[pair]
            if (replacement != null) {
                return current.dropLast(1) + replacement
            }
            val tone = toneMarks[nextChar]
            if (tone != null && current.last().lowercaseChar() in "aeiouyâăêôơư") {
                return UnicodeNormalizer.normalizeNfc(current + tone)
            }
            return current + nextChar
        }
    }
}
