package com.nox.keyboard.ai

import kotlinx.serialization.Serializable

/**
 * All 16 Patch 12 AI writing assistant actions.
 */
@Serializable
enum class AiActionType(val label: String) {
    GRAMMAR_CORRECTION("Fix Grammar"),
    SPELLING_CORRECTION("Fix Spelling"),
    REWRITE("Rewrite"),
    PARAPHRASE("Paraphrase"),
    FORMAL("Formal"),
    INFORMAL("Informal"),
    PROFESSIONAL_TONE("Professional"),
    FRIENDLY_TONE("Friendly"),
    SHORTEN("Shorten"),
    EXPAND("Expand"),
    SUMMARIZE("Summarize"),
    TRANSLATE("Translate"),
    SMART_REPLY("Smart Reply"),
    CONTEXTUAL_SUGGESTIONS("Suggestions"),
    AI_CONVERSATION("AI Chat"),
    CUSTOM_INSTRUCTION("Custom"),
}

@Serializable
enum class AiProviderPreference(val id: String) {
    AUTO("auto"),
    OPENAI("openai"),
    ANTHROPIC("anthropic"),
    GEMINI("gemini"),
}

data class AiPrivacyConfig(
    /**
     * AI assistant is strictly opt-in and requires explicit external processing consent.
     */
    val aiEnabled: Boolean = false,
    val externalProcessingConsentGiven: Boolean = false,
    val providerPreference: AiProviderPreference = AiProviderPreference.AUTO,
    val gatewayBaseUrl: String = "https://api.noxstudios.io/v1/",
    /**
     * Short-lived user session bearer token for the Nox backend gateway.
     * LLM provider API keys NEVER live on the client device.
     */
    val sessionAuthToken: String = "",
    val maxSubmittedChars: Int = 4000,
) {
    val safeMaxChars: Int get() = maxSubmittedChars.coerceIn(200, 8000)
}

@Serializable
data class AiGatewayRequestPayload(
    val action: AiActionType,
    val text: String,
    val provider: String,
    val sourceLocale: String = "en-US",
    val targetLocale: String? = null,
    val customInstruction: String? = null,
)

@Serializable
data class AiGatewayResponsePayload(
    val outputText: String,
    val providerUsed: String = "gateway",
    val suggestions: List<String> = emptyList(),
)

sealed interface AiWritingResult {
    data class Success(
        val outputText: String,
        val providerUsed: String,
        val suggestions: List<String> = emptyList(),
    ) : AiWritingResult

    data object BlockedSensitiveField : AiWritingResult
    data object DisabledByPrivacy : AiWritingResult
    data object ConsentRequired : AiWritingResult
    data object GatewayNotAuthorized : AiWritingResult
    data object EmptyInput : AiWritingResult
    data object Cancelled : AiWritingResult
    data class Failure(val message: String, val isRetryable: Boolean = true) : AiWritingResult
}

/**
 * Provider-independent AI writing service interface.
 */
interface AiWritingService {
    suspend fun execute(
        action: AiActionType,
        sourceText: String,
        isSensitiveField: Boolean,
        config: AiPrivacyConfig,
        sourceLocale: String = "en-US",
        targetLocale: String? = null,
        customInstruction: String? = null,
    ): AiWritingResult
}
