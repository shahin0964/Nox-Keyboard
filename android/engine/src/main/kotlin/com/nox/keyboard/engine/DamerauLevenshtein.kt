package com.nox.keyboard.engine

import kotlin.math.abs
import kotlin.math.min

/**
 * Fast bounded Optimal String Alignment (Damerau-Levenshtein) distance for offline spell correction.
 * Handles insertions, deletions, substitutions, and adjacent transpositions (e.g. "teh" -> "the").
 */
object DamerauLevenshtein {

    fun distance(source: String, target: String, maxDistance: Int = 2): Int {
        val a = source.lowercase()
        val b = target.lowercase()
        val lenA = a.length
        val lenB = b.length

        if (a == b) return 0
        if (abs(lenA - lenB) > maxDistance) return maxDistance + 1
        if (lenA == 0) return lenB
        if (lenB == 0) return lenA

        val dp = Array(lenA + 1) { IntArray(lenB + 1) }
        for (i in 0..lenA) dp[i][0] = i
        for (j in 0..lenB) dp[0][j] = j

        for (i in 1..lenA) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..lenB) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost,
                )
                if (
                    i > 1 && j > 1 &&
                    a[i - 1] == b[j - 2] &&
                    a[i - 2] == b[j - 1]
                ) {
                    best = min(best, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = best
                if (best < rowMin) rowMin = best
            }
            if (rowMin > maxDistance) {
                return maxDistance + 1
            }
        }
        return dp[lenA][lenB]
    }
}
