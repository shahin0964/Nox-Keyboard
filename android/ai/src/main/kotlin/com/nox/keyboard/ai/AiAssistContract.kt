package com.nox.keyboard.ai

/**
 * Architectural contract for future opt-in on-device or REST-backed AI assistance.
 * Strictly respects privacy boundaries; never invoked in sensitive/incognito fields.
 */
enum class AiAssistMode {
    GRAMMAR_FIX,
    REWRITE_CONCISE,
    TRANSLATE,
}

data class AiAssistRequest(
    val sourceText: String,
    val mode: AiAssistMode,
    val targetLocaleTag: String? = null,
)

sealed interface AiAssistResult {
    data class Success(val text: String) : AiAssistResult
    data class Unavailable(val reason: String) : AiAssistResult
}

interface AiAssistProvider {
    suspend fun assist(request: AiAssistRequest): AiAssistResult
}
