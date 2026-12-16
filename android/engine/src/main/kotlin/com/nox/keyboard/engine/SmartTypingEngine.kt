package com.nox.keyboard.engine

import com.nox.keyboard.languages.OfflineDictionary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * Offline-first Smart Typing Engine (Patch 05).
 *
 * Provides next-word prediction, context-aware suggestions, Damerau-Levenshtein spell
 * correction, autocorrection with undo, double-space auto-punctuation, personal dictionary,
 * shortcuts, phrase suggestions, and user-controlled learning.
 *
 * Privacy invariants:
 * - Never learns from sensitive (password/PIN/incognito) fields.
 * - Never logs typed user content.
 */
class SmartTypingEngine(
    val stores: LocalTypingStores = LocalTypingStores(),
    var config: SmartTypingConfig = SmartTypingConfig(),
) {
    var lastAutocorrect: AutocorrectRecord? = null
        private set

    private val defaultNextWordsByLocale: Map<String, Map<String, List<String>>> = mapOf(
        "en-US" to mapOf(
            "good" to listOf("morning", "evening", "night", "work"),
            "thank" to listOf("you"),
            "see" to listOf("you"),
            "how" to listOf("are", "is", "about"),
            "on" to listOf("my", "the", "time"),
            "i" to listOf("am", "will", "have", "think"),
        ),
        "bn-BD" to mapOf(
            "কেমন" to listOf("আছেন", "আছো"),
            "ভালো" to listOf("আছি", "লাগছে"),
            "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন"),
            "আমি" to listOf("ভালো", "যাচ্ছি", "করছি"),
        ),
        "hi-IN" to mapOf(
            "आप" to listOf("कैसे", "अच्छे"),
            "शुभ" to listOf("प्रभात", "रात्रि"),
        ),
        "es-ES" to mapOf(
            "buenos" to listOf("días"),
            "por" to listOf("favor"),
        ),
    )

    fun suggest(
        context: TypingContext,
        dictionary: OfflineDictionary,
    ): List<ScoredSuggestion> {
        if (context.isSensitiveField || !context.allowPrediction || !config.suggestionsEnabled) {
            return emptyList()
        }

        val locale = context.localeTag
        val word = context.currentWord.trim()
        val prevWord = context.previousWords.lastOrNull()
        val results = LinkedHashMap<String, ScoredSuggestion>()

        fun putBest(candidate: ScoredSuggestion) {
            val existing = results[candidate.text]
            if (existing == null || candidate.confidence > existing.confidence) {
                results[candidate.text] = candidate
            }
        }

        // 1. Next-word prediction when current word is empty
        if (word.isEmpty()) {
            if (!prevWord.isNullOrBlank()) {
                stores.nextWordCandidates(locale, prevWord, config.maxSuggestions).forEach { (next, freq) ->
                    val score = (0.70 + min(freq * 0.04, 0.22)).coerceIn(0.0, 1.0)
                    putBest(ScoredSuggestion(next, score, SuggestionSource.BIGRAM_NEXT_WORD))
                }
                defaultNextWordsByLocale[locale]?.get(prevWord.lowercase()).orEmpty().forEachIndexed { idx, next ->
                    val score = (0.72 - idx * 0.05).coerceIn(0.4, 0.9)
                    putBest(ScoredSuggestion(next, score, SuggestionSource.BIGRAM_NEXT_WORD))
                }
            }
            return results.values
                .sortedByDescending { it.confidence }
                .take(config.maxSuggestions)
        }

        // 2. Text shortcut expansion
        val shortcutExpansion = stores.resolveShortcut(locale, word)
        if (shortcutExpansion != null) {
            putBest(
                ScoredSuggestion(
                    text = shortcutExpansion,
                    confidence = 0.98,
                    source = SuggestionSource.SHORTCUT,
                    isAutoCorrectCandidate = true,
                ),
            )
        }

        // 3. Frequently used phrase suggestions
        val phrasePrefix = if (!prevWord.isNullOrBlank()) "$prevWord $word" else word
        stores.phraseCandidates(locale, phrasePrefix, limit = 2).forEach { (phrase, freq) ->
            val score = (0.78 + min(freq * 0.03, 0.14)).coerceIn(0.0, 1.0)
            putBest(ScoredSuggestion(phrase, score, SuggestionSource.PHRASE))
        }

        // 4. Personal dictionary prefix suggestions
        stores.getPersonalWords(locale)
            .filter { it.startsWith(word, ignoreCase = true) }
            .forEach { personal ->
                val exactBoost = if (personal.equals(word, ignoreCase = true)) 0.10 else 0.0
                val score = (0.82 + exactBoost).coerceIn(0.0, 1.0)
                putBest(ScoredSuggestion(personal, score, SuggestionSource.PERSONAL_DICTIONARY))
            }

        // 5. Language-aware dictionary prefix suggestions + frequency/context boost
        val dictPrefix = dictionary.suggestPrefix(word, limit = config.maxSuggestions * 2)
        val bigramBoostSet = prevWord?.let {
            stores.nextWordCandidates(locale, it, 10).map { p -> p.first.lowercase() }.toSet()
        }.orEmpty()

        dictPrefix.forEachIndexed { idx, candidate ->
            val freqBoost = min(stores.wordFrequency(locale, candidate) * 0.02, 0.12)
            val contextBoost = if (bigramBoostSet.contains(candidate.lowercase())) 0.10 else 0.0
            val base = (0.76 - idx * 0.03).coerceAtLeast(0.45)
            val score = (base + freqBoost + contextBoost).coerceIn(0.0, 0.96)
            putBest(ScoredSuggestion(candidate, score, SuggestionSource.PREFIX_MATCH))
        }

        // 6. Damerau-Levenshtein spelling correction (only when word is not already known)
        val isKnownExact = dictionary.containsWord(word) || stores.containsPersonalWord(locale, word)
        if (!isKnownExact && word.length >= 2) {
            val pool = buildSpellCandidatePool(locale, word, dictionary)
            pool.forEach { candidate ->
                val maxDist = if (word.length <= 4) 1 else 2
                val dist = DamerauLevenshtein.distance(word, candidate, maxDistance = maxDist)
                if (dist in 1..maxDist) {
                    val lengthRatio = 1.0 - (dist.toDouble() / maxOf(word.length, candidate.length))
                    val freqBoost = min(stores.wordFrequency(locale, candidate) * 0.02, 0.10)
                    val score = (0.50 + lengthRatio * 0.42 + freqBoost).coerceIn(0.0, 0.95)
                    putBest(
                        ScoredSuggestion(
                            text = candidate,
                            confidence = score,
                            source = SuggestionSource.SPELL_CORRECTION,
                            isAutoCorrectCandidate = score >= config.autocorrectMinConfidence,
                        ),
                    )
                }
            }
        }

        return results.values
            .sortedByDescending { it.confidence }
            .take(config.maxSuggestions)
    }

    /**
     * Evaluates autocorrection, shortcut expansion, auto-punctuation, and privacy-safe learning
     * when the user commits a word boundary (e.g., Space).
     */
    fun onWordBoundary(
        context: TypingContext,
        separator: String,
        dictionary: OfflineDictionary,
        previousCharWasSpace: Boolean = false,
    ): BoundaryResult {
        clearUndoCorrection()

        if (context.isSensitiveField || !context.allowPrediction) {
            return BoundaryResult(replacementText = null, autocorrectRecord = null)
        }

        val word = context.currentWord.trim()

        // Double-space automatic punctuation (only when current word is empty and previous char was space)
        if (word.isEmpty() && separator == " " && previousCharWasSpace && config.autoPunctuationEnabled) {
            val punct = sentenceTerminatorForLocale(context.localeTag)
            return BoundaryResult(
                replacementText = "$punct ",
                autocorrectRecord = null,
                insertedAutoPunctuation = true,
            )
        }

        if (word.isEmpty()) {
            return BoundaryResult(replacementText = null, autocorrectRecord = null)
        }

        // Shortcut expansion on space
        val shortcut = if (separator == " ") stores.resolveShortcut(context.localeTag, word) else null
        if (shortcut != null) {
            val record = AutocorrectRecord(word, shortcut, separator)
            lastAutocorrect = record
            return BoundaryResult(replacementText = shortcut, autocorrectRecord = record)
        }

        // High-confidence autocorrection
        var finalWord = word
        var correctionRecord: AutocorrectRecord? = null
        if (config.autocorrectEnabled && separator == " ") {
            val suggestions = suggest(context, dictionary)
            val bestCorrection = suggestions.firstOrNull {
                it.source == SuggestionSource.SPELL_CORRECTION &&
                    it.isAutoCorrectCandidate &&
                    it.confidence >= config.autocorrectMinConfidence &&
                    !it.text.equals(word, ignoreCase = true)
            }
            if (bestCorrection != null) {
                finalWord = preserveCapitalization(word, bestCorrection.text)
                correctionRecord = AutocorrectRecord(word, finalWord, separator)
                lastAutocorrect = correctionRecord
            }
        }

        // User-controlled learning (strictly disabled in sensitive fields or when personalization is off)
        if (config.personalizationEnabled && !context.isSensitiveField) {
            val prev = context.previousWords.lastOrNull()
            stores.recordWordUsage(context.localeTag, finalWord, prev)
            if (!prev.isNullOrBlank()) {
                stores.recordPhraseUsage(context.localeTag, "$prev $finalWord")
            }
        }

        return BoundaryResult(
            replacementText = correctionRecord?.correctedWord,
            autocorrectRecord = correctionRecord,
        )
    }

    fun consumeUndoCorrection(): AutocorrectRecord? {
        val current = lastAutocorrect
        lastAutocorrect = null
        return current
    }

    fun clearUndoCorrection() {
        lastAutocorrect = null
    }

    fun clearAllLearnedData(includePersonalEntries: Boolean = false) {
        stores.clearLearnedData(includePersonalEntries)
        clearUndoCorrection()
    }

    private fun buildSpellCandidatePool(
        locale: String,
        word: String,
        dictionary: OfflineDictionary,
    ): Set<String> {
        val firstChar = word.firstOrNull()?.lowercase().orEmpty()
        val pool = LinkedHashSet<String>()
        pool.addAll(dictionary.suggestPrefix(firstChar, limit = 60))
        // Also check transposition of first two characters (e.g., "ehllo" -> starts with "h")
        if (word.length >= 2) {
            pool.addAll(dictionary.suggestPrefix(word[1].lowercase(), limit = 40))
        }
        pool.addAll(stores.getPersonalWords(locale))
        pool.addAll(stores.learnedWords(locale).keys)
        return pool
    }

    private fun preserveCapitalization(original: String, corrected: String): String {
        if (original.isEmpty() || corrected.isEmpty()) return corrected
        return when {
            original.all { !it.isLetter() || it.isUpperCase() } -> corrected.uppercase()
            original[0].isUpperCase() -> corrected.replaceFirstChar { it.uppercase() }
            else -> corrected
        }
    }

    private fun sentenceTerminatorForLocale(localeTag: String): String = when {
        localeTag.startsWith("bn", ignoreCase = true) ||
            localeTag.startsWith("hi", ignoreCase = true) -> "।"
        localeTag.startsWith("zh", ignoreCase = true) ||
            localeTag.startsWith("ja", ignoreCase = true) -> "。"
        localeTag.startsWith("ur", ignoreCase = true) -> "۔"
        else -> "."
    }
}

/**
 * Non-blocking asynchronous wrapper for [SmartTypingEngine].
 * Cancels superseded prediction requests so typing input is never blocked.
 */
class AsyncSmartTypingEngine(
    val engine: SmartTypingEngine = SmartTypingEngine(),
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) {
    private val scope = CoroutineScope(SupervisorJob() + computeDispatcher)
    private var activeJob: Job? = null

    fun requestSuggestions(
        context: TypingContext,
        dictionary: OfflineDictionary,
        onResult: (List<ScoredSuggestion>) -> Unit,
    ) {
        activeJob?.cancel()
        if (context.isSensitiveField || !context.allowPrediction || !engine.config.suggestionsEnabled) {
            onResult(emptyList())
            return
        }
        activeJob = scope.launch {
            val suggestions = engine.suggest(context, dictionary)
            withContext(mainDispatcher) {
                onResult(suggestions)
            }
        }
    }

    fun cancelPending() {
        activeJob?.cancel()
        activeJob = null
    }

    fun close() {
        scope.cancel()
    }
}
