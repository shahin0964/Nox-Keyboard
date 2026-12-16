package com.nox.keyboard.languages

enum class ScriptDirection {
    LTR,
    RTL,
}

enum class InputMethodKind {
    DIRECT,
    PHONETIC,
    INDIC_COMPOSITION,
    RTL_DIRECT,
    PINYIN_IME,
    ROMAJI_IME,
    HANGUL_AUTOMATA,
    TELEX_DIACRITIC,
}

data class LanguageVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<LanguageVersion> {
    override fun compareTo(other: LanguageVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"
}

data class LicenseInfo(
    val spdxId: String,
    val attribution: String,
    val sourceNote: String,
)

data class PredictionConfig(
    val enabled: Boolean = true,
    val maxCandidates: Int = 5,
    val respectsSensitiveFields: Boolean = true,
)

data class LanguageMetadata(
    val id: String,
    val localeTag: String,
    val displayName: String,
    val nativeName: String,
    val script: String,
    val direction: ScriptDirection = ScriptDirection.LTR,
    val version: LanguageVersion = LanguageVersion(1, 0, 0),
    val isBuiltIn: Boolean = true,
)

data class LanguageKeyboardLayout(
    val row1: List<String>,
    val row2: List<String>,
    val row3: List<String>,
    val leftPunctuation: String = ",",
    val rightPunctuation: String = ".",
    val extraPunctuation: List<String> = emptyList(),
)

data class CompositionResult(
    val composingText: String = "",
    val committedText: String = "",
    val candidates: List<String> = emptyList(),
    val rawBuffer: String = "",
)

/**
 * Real text composition engine interface for a language pack.
 */
interface TextComposer {
    fun onInput(text: String, dictionary: OfflineDictionary): CompositionResult
    fun onBackspace(dictionary: OfflineDictionary): CompositionResult
    fun onSelectCandidate(candidate: String): CompositionResult
    fun flush(): CompositionResult
    fun reset()
    fun currentState(): CompositionResult
}

/**
 * Complete self-contained offline language pack following Patch 04 architecture.
 */
data class LanguagePack(
    val metadata: LanguageMetadata,
    val layout: LanguageKeyboardLayout,
    val inputMethod: InputMethodKind,
    val composerFactory: () -> TextComposer,
    val dictionary: OfflineDictionary,
    val predictionConfig: PredictionConfig,
    val license: LicenseInfo,
)
