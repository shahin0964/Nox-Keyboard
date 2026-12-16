package com.nox.keyboard.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Production backend-gateway AI writing client (Patch 12).
 *
 * Security & privacy invariants:
 * - Never embeds third-party LLM API keys on the device (credentials stay server-side).
 * - Strictly enforces HTTPS/MODERN_TLS.
 * - Blocks sensitive fields (password/PIN/incognito) before any network call.
 * - Minimizes submitted text to [AiPrivacyConfig.safeMaxChars].
 * - Never fabricates fake AI responses on failure or missing authorization.
 */
class BackendGatewayAiService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
) : AiWritingService {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    override suspend fun execute(
        action: AiActionType,
        sourceText: String,
        isSensitiveField: Boolean,
        config: AiPrivacyConfig,
        sourceLocale: String,
        targetLocale: String?,
        customInstruction: String?,
    ): AiWritingResult {
        if (isSensitiveField) return AiWritingResult.BlockedSensitiveField
        if (!config.aiEnabled) return AiWritingResult.DisabledByPrivacy
        if (!config.externalProcessingConsentGiven) return AiWritingResult.ConsentRequired
        if (config.sessionAuthToken.isBlank()) return AiWritingResult.GatewayNotAuthorized
        if (!config.gatewayBaseUrl.startsWith("https://")) {
            return AiWritingResult.Failure("AI gateway URL must use HTTPS.", isRetryable = false)
        }

        val minimizedText = sourceText.trim().take(config.safeMaxChars)
        if (minimizedText.isEmpty()) return AiWritingResult.EmptyInput

        val payload = AiGatewayRequestPayload(
            action = action,
            text = minimizedText,
            provider = config.providerPreference.id,
            sourceLocale = sourceLocale,
            targetLocale = targetLocale,
            customInstruction = customInstruction?.trim()?.take(300),
        )

        val endpoint = config.gatewayBaseUrl.trimEnd('/') + "/ai/assist"
        val body = json.encodeToString(payload).toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json")
            .header("Authorization", "Bearer ${config.sessionAuthToken}")
            .header("X-Nox-No-Retain", "true")
            .post(body)
            .build()

        return withContext(Dispatchers.IO) {
            val call = httpClient.newCall(request)
            try {
                call.execute().use { response ->
                    when {
                        response.code == 401 || response.code == 403 ->
                            AiWritingResult.GatewayNotAuthorized
                        response.code == 429 ->
                            AiWritingResult.Failure("AI rate limit reached. Please try again shortly.", isRetryable = true)
                        !response.isSuccessful ->
                            AiWritingResult.Failure("AI gateway returned HTTP ${response.code}.", isRetryable = response.code >= 500)
                        else -> {
                            val raw = response.body?.string().orEmpty()
                            if (raw.isBlank()) {
                                AiWritingResult.Failure("Empty response from AI gateway.", isRetryable = true)
                            } else {
                                val parsed = json.decodeFromString<AiGatewayResponsePayload>(raw)
                                AiWritingResult.Success(
                                    outputText = parsed.outputText,
                                    providerUsed = parsed.providerUsed,
                                    suggestions = parsed.suggestions,
                                )
                            }
                        }
                    }
                }
            } catch (ce: CancellationException) {
                call.cancel()
                throw ce
            } catch (_: SocketTimeoutException) {
                AiWritingResult.Failure("AI request timed out. Tap Retry to try again.", isRetryable = true)
            } catch (_: IOException) {
                AiWritingResult.Failure("Network unavailable. Local offline typing remains active.", isRetryable = true)
            } catch (_: Exception) {
                AiWritingResult.Failure("Invalid response from AI gateway.", isRetryable = false)
            }
        }
    }
}
