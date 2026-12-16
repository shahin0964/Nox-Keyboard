package com.nox.keyboard.engine

enum class SuggestionSource {
    SHORTCUT,
    PERSONAL_DICTIONARY,
    PHRASE,
    BIGRAM_NEXT_WORD,
    PREFIX_MATCH,
    SPELL_CORRECTION,
}

/**
 * Ranked prediction candidate with normalized confidence score in [0.0, 1.0].
 */
data class ScoredSuggestion(
    val text: String,
    val confidence: Double,
    val source: SuggestionSource,
    val isAutoCorrectCandidate: Boolean = false,
) {
    init {
        require(confidence in 0.0..1.0) { "Confidence must be in [0.0, 1.0]" }
    }
}

data class SmartTypingConfig(
    val suggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = true,
    val autoCapitalizationEnabled: Boolean = true,
    val autoPunctuationEnabled: Boolean = true,
    val personalizationEnabled: Boolean = true,
    val maxSuggestions: Int = 5,
    val autocorrectMinConfidence: Double = 0.72,
)

data class TypingContext(
    val localeTag: String,
    val currentWord: String,
    val previousWords: List<String> = emptyList(),
    val isSensitiveField: Boolean = false,
    val allowPrediction: Boolean = true,
)

data class AutocorrectRecord(
    val originalWord: String,
    val correctedWord: String,
    val trailingSeparator: String,
)

data class BoundaryResult(
    val replacementText: String?,
    val autocorrectRecord: AutocorrectRecord?,
    val insertedAutoPunctuation: Boolean = false,
)
