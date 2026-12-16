package com.nox.keyboard.engine

import kotlin.math.abs

/**
 * Lightweight offline Glide / Swipe typing decoder for English QWERTY.
 * Matches a sequence of visited key characters (e.g., "hgfrtyuiklo" -> "hello")
 * using start/end anchors + ordered subsequence matching against the local dictionary.
 */
object GlideTypingEngine {

    fun matchCandidates(
        visitedLetters: String,
        extraUserWords: List<String> = emptyList(),
        limit: Int = 3
    ): List<String> {
        val raw = visitedLetters.lowercase().filter { it in 'a'..'z' }
        if (raw.length < 2) return emptyList()

        // Deduplicate consecutive identical letters (e.g. "hheeellooo" -> "helo")
        val path = buildString {
            for (c in raw) {
                if (isEmpty() || last() != c) append(c)
            }
        }
        if (path.length < 2) return emptyList()

        val startChar = path.first()
        val endChar = path.last()
        val pool = LinkedHashSet<String>(OfflineDictionary.allEnglishWords())
        extraUserWords.forEach { w ->
            val clean = w.trim().lowercase()
            if (clean.length in 2..18 && clean.all { it in 'a'..'z' }) pool.add(clean)
        }

        val scored = mutableListOf<Pair<String, Int>>()
        for (word in pool) {
            if (word.length < 2) continue
            if (word.first() != startChar || word.last() != endChar) continue

            // Deduplicate consecutive double letters in word (e.g. "hello" -> "helo")
            val dedupWord = buildString {
                for (c in word) {
                    if (isEmpty() || last() != c) append(c)
                }
            }

            if (isSubsequence(dedupWord, path)) {
                val lenPenalty = abs(path.length - dedupWord.length) * 4
                val exactBonus = if (dedupWord == path) 40 else 0
                val score = 100 + exactBonus + dedupWord.length * 8 - lenPenalty
                scored.add(word to score)
            }
        }

        return scored
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(limit)
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var ni = 0
        var hi = 0
        while (ni < needle.length && hi < haystack.length) {
            if (needle[ni] == haystack[hi]) ni++
            hi++
        }
        return ni == needle.length
    }
}
