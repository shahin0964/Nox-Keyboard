package com.nox.keyboard.engine

import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.data.UserDictionaryStore

class SuggestionEngine(private val userStore: UserDictionaryStore?) {

    @Volatile
    private var contactNames: List<String> = emptyList()

    /** v1.2.0 switches (Pro tools screen). */
    @Volatile
    var emojiSuggestionsEnabled: Boolean = true

    @Volatile
    var shortcutsEnabled: Boolean = true

    fun setContactNames(names: List<String>) {
        contactNames = names
    }

    private fun searchContacts(prefix: String, limit: Int = 2): List<String> {
        if (prefix.length < 2 || contactNames.isEmpty()) return emptyList()
        val lower = prefix.lowercase()
        val matches = mutableListOf<String>()
        for (name in contactNames) {
            if (name.lowercase().startsWith(lower)) {
                matches.add(name)
                if (matches.size >= limit) break
            }
        }
        return matches
    }

    fun getSuggestions(
        composingRaw: String,
        previousWord: String,
        layoutId: KeyboardLayoutId,
        allowNextWord: Boolean,
        textBeforeCursor: String = ""
    ): List<String> {
        val results = LinkedHashSet<String>()

        // 0. Quick Math Calculator (e.g., "250+350=" or "12*5=" -> "600" / "60")
        val mathAnswer = evaluateQuickMath(textBeforeCursor) ?: evaluateQuickMath(composingRaw)
        if (mathAnswer != null) {
            results.add(mathAnswer)
        }

        if (composingRaw.isEmpty()) {
            if (allowNextWord && previousWord.isNotBlank()) {
                OfflineDictionary.predictNextWord(previousWord, layoutId.isBengali).take(4).forEach { results.add(it) }
                findEmojiForWord(previousWord)?.let { results.add(it) }
            }
            return results.take(4)
        }

        // 1. User-defined text shortcut expansion
        if (shortcutsEnabled) userStore?.findShortcutExpansion(composingRaw)?.let { results.add(it) }

        // 2. Layout-specific candidates
        when (layoutId) {
            KeyboardLayoutId.BN_AVRO -> {
                val phonetic = AvroPhoneticEngine.getCandidates(composingRaw, 5)
                phonetic.forEach { cand ->
                    results.add(cand)
                    if (cand != composingRaw) {
                        OfflineDictionary.searchBengali(cand, 2).forEach { results.add(it) }
                    }
                }
                userStore?.searchPrefix(composingRaw, 2)?.forEach { results.add(it) }
                searchContacts(composingRaw, 2).forEach { results.add(it) }
                phonetic.firstOrNull()?.let { primary ->
                    userStore?.searchPrefix(primary, 2)?.forEach { results.add(it) }
                    searchContacts(primary, 1).forEach { results.add(it) }
                }
            }
            KeyboardLayoutId.BN_PROBHAT, KeyboardLayoutId.BN_JATIYO -> {
                results.add(composingRaw)
                userStore?.searchPrefix(composingRaw, 3)?.forEach { results.add(it) }
                searchContacts(composingRaw, 2).forEach { results.add(it) }
                OfflineDictionary.searchBengali(composingRaw, 4).forEach { results.add(it) }
            }
            KeyboardLayoutId.ENGLISH -> {
                val isCapitalized = composingRaw.firstOrNull()?.isUpperCase() == true
                val isAllCaps = composingRaw.length > 1 && composingRaw.all { it.isUpperCase() }
                userStore?.searchPrefix(composingRaw, 2)?.forEach { results.add(it) }
                searchContacts(composingRaw, 2).forEach { results.add(it) }
                OfflineDictionary.searchEnglish(composingRaw, 4).forEach { w ->
                    val formatted = when {
                        isAllCaps -> w.uppercase()
                        isCapitalized -> w.replaceFirstChar { it.uppercase() }
                        else -> w
                    }
                    results.add(formatted)
                }
                if (results.isEmpty()) results.add(composingRaw)
            }
        }

        // 2b. Bangla spelling fix: put the correct spelling first (one tap fixes a common mistake)
        if (layoutId.isBengali && results.isNotEmpty()) {
            val fixed = results.take(3).firstNotNullOfOrNull { BanglaSpellFixer.fix(it) }
            if (fixed != null) {
                val reordered = LinkedHashSet<String>()
                reordered.add(fixed)
                reordered.addAll(results)
                results.clear()
                results.addAll(reordered)
            }
        }

        // 3. Auto-Emoji suggestion matching current word (English or Bengali)
        val primaryCand = results.firstOrNull() ?: composingRaw
        val emojiHint = findEmojiForWord(composingRaw) ?: findEmojiForWord(primaryCand)
        if (emojiHint != null) {
            if (results.size >= 4) {
                val trimmed = results.take(3).toMutableList()
                trimmed.add(emojiHint)
                return trimmed
            }
            results.add(emojiHint)
        }

        return results.take(4)
    }

    private fun findEmojiForWord(word: String): String? {
        if (!emojiSuggestionsEnabled) return null
        val key = word.trim().lowercase()
        if (key.length < 2) return null
        EMOJI_TRIGGERS[key]?.let { return it }
        // Wider search (English, Banglish & Bangla keywords): only an exact keyword match counts
        if (key.length < 3) return null
        return runCatching { EmojiSearchEngine.exactMatch(key) }.getOrNull()
    }

    private fun evaluateQuickMath(rawText: String): String? {
        val s = rawText.trimEnd()
        if (!s.endsWith("=")) return null
        val expr = s.dropLast(1).takeLast(32).trim()
        val match = MATH_REGEX.find(expr) ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDoubleOrNull() ?: return null
        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*", "×", "x", "X" -> a * b
            "/", "÷" -> if (b == 0.0) return null else a / b
            else -> return null
        }
        if (res.isNaN() || res.isInfinite()) return null
        return if (res == res.toLong().toDouble()) {
            res.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", res).trimEnd('0').trimEnd('.')
        }
    }

    companion object {
        private val MATH_REGEX = Regex("(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/×÷xX])\\s*(-?\\d+(?:\\.\\d+)?)$")

        private val EMOJI_TRIGGERS: Map<String, String> = mapOf(
            "love" to "❤️", "valobasha" to "❤️", "ভালোবাসা" to "❤️", "ভালোবাসি" to "❤️",
            "heart" to "💖", "miss" to "🥺", "kiss" to "😘",
            "happy" to "😊", "haha" to "😂", "lol" to "🤣", "laugh" to "😂", "হাসি" to "😂",
            "sad" to "😢", "cry" to "😭", "কষ্ট" to "😢", "sorry" to "😔", "দুঃখিত" to "😔",
            "angry" to "😡", "রাগ" to "😡", "wow" to "🤩", "cool" to "😎", "fire" to "🔥", "আগুন" to "🔥",
            "ok" to "👌", "okay" to "👌", "yes" to "👍", "good" to "👍", "ভালো" to "👍", "nice" to "👌",
            "thanks" to "🙏", "thank" to "🙏", "ধন্যবাদ" to "🙏", "please" to "🙏",
            "birthday" to "🎂", "জন্মদিন" to "🎂", "party" to "🎉", "congrats" to "🎊",
            "eid" to "🌙", "ঈদ" to "🌙", "ramadan" to "🌙", "রমজান" to "🌙",
            "bangladesh" to "🇧🇩", "বাংলাদেশ" to "🇧🇩", "bd" to "🇧🇩",
            "rain" to "🌧️", "বৃষ্টি" to "🌧️", "sun" to "☀️", "moon" to "🌙", "চাঁদ" to "🌙",
            "star" to "⭐", "তারা" to "⭐", "flower" to "🌸", "ফুল" to "🌸", "rose" to "🌹", "গোলাপ" to "🌹",
            "coffee" to "☕", "tea" to "🍵", "চা" to "☕", "food" to "🍔", "pizza" to "🍕", "cake" to "🍰",
            "money" to "💰", "টাকা" to "💰", "phone" to "📱", "ফোন" to "📱", "call" to "📞",
            "music" to "🎵", "গান" to "🎵", "sleep" to "😴", "ঘুম" to "😴", "night" to "🌙", "রাত" to "🌙",
            "morning" to "🌅", "সকাল" to "🌅", "cricket" to "🏏", "ক্রিকেট" to "🏏",
            "football" to "⚽", "ফুটবল" to "⚽", "king" to "👑", "রাজা" to "👑",
            "cat" to "🐱", "বিড়াল" to "🐱", "dog" to "🐶", "car" to "🚗", "গাড়ি" to "🚗",
            "home" to "🏠", "বাড়ি" to "🏠", "time" to "⏰", "সময়" to "⏰", "win" to "🏆"
        )
    }
}
