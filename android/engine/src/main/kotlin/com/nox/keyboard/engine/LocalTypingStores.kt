package com.nox.keyboard.engine

/**
 * Local-only personal dictionary, text shortcuts, phrase suggestions,
 * and memory-bounded word/bigram frequency tracking partitioned by locale.
 *
 * Strictly offline and never stores data from sensitive fields.
 */
class LocalTypingStores(
    private val maxTrackedWordsPerLocale: Int = 2000,
    private val maxBigramsPerLocale: Int = 3000,
    private val maxPhrasesPerLocale: Int = 500,
) {
    private val personalWords = HashMap<String, LinkedHashSet<String>>()
    private val shortcuts = HashMap<String, LinkedHashMap<String, String>>()
    private val wordFrequencies = HashMap<String, HashMap<String, Int>>()
    private val bigramFrequencies = HashMap<String, HashMap<String, HashMap<String, Int>>>()
    private val phraseFrequencies = HashMap<String, HashMap<String, Int>>()

    // --- Personal Dictionary ---

    fun addPersonalWord(localeTag: String, word: String): Boolean {
        val clean = word.trim()
        if (clean.isEmpty()) return false
        return personalWords.getOrPut(localeTag) { LinkedHashSet() }.add(clean)
    }

    fun removePersonalWord(localeTag: String, word: String): Boolean {
        return personalWords[localeTag]?.remove(word.trim()) ?: false
    }

    fun getPersonalWords(localeTag: String): List<String> =
        personalWords[localeTag]?.toList().orEmpty()

    fun containsPersonalWord(localeTag: String, word: String): Boolean =
        personalWords[localeTag]?.any { it.equals(word, ignoreCase = true) } == true

    // --- Text Shortcuts & Expansion ---

    fun putShortcut(localeTag: String, trigger: String, expansion: String): Boolean {
        val cleanTrigger = trigger.trim().lowercase()
        val cleanExpansion = expansion.trim()
        if (cleanTrigger.isEmpty() || cleanExpansion.isEmpty()) return false
        shortcuts.getOrPut(localeTag) { LinkedHashMap() }[cleanTrigger] = cleanExpansion
        return true
    }

    fun removeShortcut(localeTag: String, trigger: String): Boolean {
        return shortcuts[localeTag]?.remove(trigger.trim().lowercase()) != null
    }

    fun resolveShortcut(localeTag: String, trigger: String): String? {
        val key = trigger.trim().lowercase()
        return shortcuts[localeTag]?.get(key) ?: shortcuts[GLOBAL_LOCALE]?.get(key)
    }

    // --- Learned Frequencies, Bigrams & Phrases ---

    fun recordWordUsage(localeTag: String, word: String, previousWord: String? = null) {
        val clean = word.trim()
        if (clean.length < 2) return

        val freqMap = wordFrequencies.getOrPut(localeTag) { HashMap() }
        if (freqMap.size >= maxTrackedWordsPerLocale && !freqMap.containsKey(clean)) {
            evictLowestFrequency(freqMap)
        }
        freqMap[clean] = (freqMap[clean] ?: 0) + 1

        val prev = previousWord?.trim()?.lowercase()
        if (!prev.isNullOrEmpty()) {
            val localeBigrams = bigramFrequencies.getOrPut(localeTag) { HashMap() }
            if (localeBigrams.size >= maxBigramsPerLocale && !localeBigrams.containsKey(prev)) {
                localeBigrams.keys.firstOrNull()?.let { localeBigrams.remove(it) }
            }
            val nextMap = localeBigrams.getOrPut(prev) { HashMap() }
            nextMap[clean] = (nextMap[clean] ?: 0) + 1
        }
    }

    fun recordPhraseUsage(localeTag: String, phrase: String) {
        val clean = phrase.trim()
        if (!clean.contains(' ')) return
        val map = phraseFrequencies.getOrPut(localeTag) { HashMap() }
        if (map.size >= maxPhrasesPerLocale && !map.containsKey(clean)) {
            evictLowestFrequency(map)
        }
        map[clean] = (map[clean] ?: 0) + 1
    }

    fun wordFrequency(localeTag: String, word: String): Int =
        wordFrequencies[localeTag]?.get(word) ?: 0

    fun learnedWords(localeTag: String): Map<String, Int> =
        wordFrequencies[localeTag]?.toMap().orEmpty()

    fun nextWordCandidates(localeTag: String, previousWord: String, limit: Int = 5): List<Pair<String, Int>> {
        val prev = previousWord.trim().lowercase()
        val nextMap = bigramFrequencies[localeTag]?.get(prev) ?: return emptyList()
        return nextMap.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key to it.value }
    }

    fun phraseCandidates(localeTag: String, prefix: String, limit: Int = 3): List<Pair<String, Int>> {
        val normalized = prefix.trim().lowercase()
        if (normalized.isEmpty()) return emptyList()
        val map = phraseFrequencies[localeTag] ?: return emptyList()
        return map.entries
            .filter { it.key.lowercase().startsWith(normalized) }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key to it.value }
    }

    /**
     * Clears all learned user typing data (word frequencies, bigrams, phrases).
     * Preserves explicit user-configured personal dictionary & shortcuts unless [includePersonalEntries] is true.
     */
    fun clearLearnedData(includePersonalEntries: Boolean = false) {
        wordFrequencies.clear()
        bigramFrequencies.clear()
        phraseFrequencies.clear()
        if (includePersonalEntries) {
            personalWords.clear()
            shortcuts.clear()
        }
    }

    private fun evictLowestFrequency(map: HashMap<String, Int>) {
        val minKey = map.entries.minByOrNull { it.value }?.key
        if (minKey != null) {
            map.remove(minKey)
        }
    }

    companion object {
        const val GLOBAL_LOCALE = "*"
    }
}
