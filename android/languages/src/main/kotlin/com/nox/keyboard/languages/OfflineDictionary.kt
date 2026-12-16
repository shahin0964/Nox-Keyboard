package com.nox.keyboard.languages

/**
 * Offline language-specific dictionary supporting prefix lookup and exact key->candidate mappings.
 */
class OfflineDictionary(
    val localeTag: String,
    private val words: List<String>,
    private val lookupMap: Map<String, List<String>> = emptyMap(),
) {
    val size: Int get() = words.size + lookupMap.size

    fun suggestPrefix(prefix: String, limit: Int = 5): List<String> {
        if (prefix.isBlank() || limit <= 0) return emptyList()
        val normalized = prefix.lowercase()
        val exactMapped = lookupMap[normalized].orEmpty()
        val prefixMatches = words.filter { word ->
            word.lowercase().startsWith(normalized) && !exactMapped.contains(word)
        }
        return (exactMapped + prefixMatches).distinct().take(limit)
    }

    fun lookupCandidates(key: String, limit: Int = 6): List<String> {
        if (key.isBlank() || limit <= 0) return emptyList()
        val normalized = key.lowercase()
        val exact = lookupMap[normalized].orEmpty()
        if (exact.size >= limit) return exact.take(limit)
        val prefixKeys = lookupMap.entries
            .filter { it.key.startsWith(normalized) && it.key != normalized }
            .flatMap { it.value }
        return (exact + prefixKeys).distinct().take(limit)
    }

    fun containsWord(word: String): Boolean {
        return words.any { it.equals(word, ignoreCase = true) }
    }
}
