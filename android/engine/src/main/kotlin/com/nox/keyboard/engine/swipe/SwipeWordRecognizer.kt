package com.nox.keyboard.engine.swipe

import com.nox.keyboard.engine.LocalTypingStores
import com.nox.keyboard.languages.OfflineDictionary
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min

/**
 * Offline geometric swipe word recognizer (SHARK2-inspired trajectory matching).
 *
 * Compares the arc-length resampled user gesture path against ideal key-center trajectories
 * of dictionary & personal-dictionary words, then ranks candidates using geometric similarity,
 * start/end key proximity, word frequency, and bigram context.
 */
class SwipeWordRecognizer(
    private val stores: LocalTypingStores = LocalTypingStores(),
) {

    fun recognize(
        rawPoints: List<SwipePoint>,
        keyCenters: List<KeyCenter>,
        dictionary: OfflineDictionary,
        packId: String,
        localeTag: String,
        previousWord: String? = null,
        config: SwipeConfig = SwipeConfig(),
        maxCandidates: Int = 5,
    ): List<SwipeCandidate> {
        if (!config.enabled || !SwipeLanguageSupport.isSupported(packId)) {
            return emptyList()
        }
        if (rawPoints.size < 3 || keyCenters.isEmpty()) {
            return emptyList()
        }

        val avgKeyWidth = keyCenters.map { it.width }.average().toFloat().coerceAtLeast(1f)
        if (!GesturePathProcessor.isValidSwipe(rawPoints, avgKeyWidth, config)) {
            return emptyList()
        }

        val keyMap = keyCenters.associateBy { it.keyChar.lowercase() }
        val startPoint = rawPoints.first()
        val endPoint = rawPoints.last()

        val startKey = GesturePathProcessor.findNearestKey(startPoint.x, startPoint.y, keyCenters)
            ?: return emptyList()
        val endKey = GesturePathProcessor.findNearestKey(endPoint.x, endPoint.y, keyCenters)
            ?: return emptyList()

        val userResampled = GesturePathProcessor.resample(rawPoints, GesturePathProcessor.DEFAULT_SAMPLE_COUNT)
        val endpointTolerancePx = avgKeyWidth * (1.75f * config.safeSensitivity).coerceIn(1.2f, 2.6f)

        // Build candidate pool from keys near startPoint (including immediate neighbors)
        val nearbyStartChars = keyCenters
            .filter { hypot(it.centerX - startPoint.x, it.centerY - startPoint.y) <= endpointTolerancePx }
            .map { it.keyChar.lowercase() }
            .ifEmpty { listOf(startKey.keyChar.lowercase()) }

        val candidateWords = LinkedHashSet<String>()
        nearbyStartChars.forEach { startChar ->
            candidateWords.addAll(dictionary.suggestPrefix(startChar, limit = 80))
        }
        candidateWords.addAll(stores.getPersonalWords(localeTag))
        candidateWords.addAll(stores.learnedWords(localeTag).keys)

        val bigramNextSet = previousWord?.let {
            stores.nextWordCandidates(localeTag, it, limit = 10).map { p -> p.first.lowercase() }.toSet()
        }.orEmpty()

        val scored = ArrayList<SwipeCandidate>()

        for (word in candidateWords) {
            val clean = word.lowercase().filter { keyMap.containsKey(it.toString()) }
            if (clean.length < 2) continue

            val firstCenter = keyMap[clean.first().toString()] ?: continue
            val lastCenter = keyMap[clean.last().toString()] ?: continue

            val startDist = hypot(startPoint.x - firstCenter.centerX, startPoint.y - firstCenter.centerY)
            val endDist = hypot(endPoint.x - lastCenter.centerX, endPoint.y - lastCenter.centerY)
            if (startDist > endpointTolerancePx || endDist > endpointTolerancePx) continue

            val templateRaw = buildIdealPath(clean, keyMap)
            if (templateRaw.size < 2) continue
            val templateResampled = GesturePathProcessor.resample(
                templateRaw,
                GesturePathProcessor.DEFAULT_SAMPLE_COUNT,
            )

            // Normalized mean point-to-point Euclidean distance in key-width units
            var sumNormDist = 0.0
            for (i in userResampled.indices) {
                val dx = userResampled[i].x - templateResampled[i].x
                val dy = userResampled[i].y - templateResampled[i].y
                sumNormDist += hypot(dx.toDouble(), dy.toDouble()) / avgKeyWidth
            }
            val meanNormDist = sumNormDist / userResampled.size
            val endpointNormPenalty = ((startDist + endDist) / (2.0 * avgKeyWidth)) * 0.35

            val geometricScore = exp(-(meanNormDist + endpointNormPenalty) * 0.65)
            if (geometricScore < 0.18) continue

            val freqBoost = min(stores.wordFrequency(localeTag, word) * 0.02, 0.10)
            val personalBoost = if (stores.containsPersonalWord(localeTag, word)) 0.08 else 0.0
            val contextBoost = if (bigramNextSet.contains(word.lowercase())) 0.10 else 0.0
            val exactEndBonus = if (
                clean.first().toString() == startKey.keyChar.lowercase() &&
                clean.last().toString() == endKey.keyChar.lowercase()
            ) 0.06 else 0.0

            val finalScore = (geometricScore + freqBoost + personalBoost + contextBoost + exactEndBonus)
                .coerceIn(0.0, 1.0)
            scored.add(SwipeCandidate(word = word, score = finalScore))
        }

        return scored
            .sortedByDescending { it.score }
            .take(maxCandidates)
    }

    private fun buildIdealPath(
        word: String,
        keyMap: Map<String, KeyCenter>,
    ): List<SwipePoint> {
        val points = ArrayList<SwipePoint>(word.length)
        var prevChar: Char? = null
        for (ch in word) {
            if (ch == prevChar) continue
            val center = keyMap[ch.toString()] ?: continue
            points.add(SwipePoint(center.centerX, center.centerY))
            prevChar = ch
        }
        return points
    }
}
