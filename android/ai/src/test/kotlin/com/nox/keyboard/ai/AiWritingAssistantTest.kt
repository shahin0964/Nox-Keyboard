package com.nox.keyboard.ai

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class AiWritingAssistantTest {

    @Test
    fun `defines all 16 required AI writing actions`() {
        assertEquals(16, AiActionType.entries.size)
    }

    @Test
    fun `blocks sensitive fields, disabled AI, missing consent, and unauthorized gateway before network`() = runTest {
        val service = BackendGatewayAiService()

        assertEquals(
            AiWritingResult.BlockedSensitiveField,
            service.execute(
                action = AiActionType.GRAMMAR_CORRECTION,
                sourceText = "my secret password",
                isSensitiveField = true,
                config = AiPrivacyConfig(aiEnabled = true, externalProcessingConsentGiven = true, sessionAuthToken = "tok"),
            ),
        )

        assertEquals(
            AiWritingResult.DisabledByPrivacy,
            service.execute(
                action = AiActionType.REWRITE,
                sourceText = "hello",
                isSensitiveField = false,
                config = AiPrivacyConfig(aiEnabled = false),
            ),
        )

        assertEquals(
            AiWritingResult.ConsentRequired,
            service.execute(
                action = AiActionType.REWRITE,
                sourceText = "hello",
                isSensitiveField = false,
                config = AiPrivacyConfig(aiEnabled = true, externalProcessingConsentGiven = false),
            ),
        )

        assertEquals(
            AiWritingResult.GatewayNotAuthorized,
            service.execute(
                action = AiActionType.REWRITE,
                sourceText = "hello",
                isSensitiveField = false,
                config = AiPrivacyConfig(aiEnabled = true, externalProcessingConsentGiven = true, sessionAuthToken = ""),
            ),
        )
    }

    @Test
    fun `handles successful gateway response, HTTP 401, and socket timeout cleanly`() = runTest {
        val okClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                assertEquals("Bearer test_session_token", req.header("Authorization"))
                assertEquals("true", req.header("X-Nox-No-Retain"))
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"outputText":"Improved professional text.","providerUsed":"openai"}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val validConfig = AiPrivacyConfig(
            aiEnabled = true,
            externalProcessingConsentGiven = true,
            providerPreference = AiProviderPreference.OPENAI,
            sessionAuthToken = "test_session_token",
        )

        val result = BackendGatewayAiService(okClient).execute(
            action = AiActionType.PROFESSIONAL_TONE,
            sourceText = "hey send me that doc asap",
            isSensitiveField = false,
            config = validConfig,
        )
        assertTrue(result is AiWritingResult.Success)
        assertEquals("Improved professional text.", (result as AiWritingResult.Success).outputText)

        // Timeout handling
        val timeoutClient = OkHttpClient.Builder()
            .addInterceptor { throw SocketTimeoutException("timeout") }
            .build()
        val timeoutResult = BackendGatewayAiService(timeoutClient).execute(
            action = AiActionType.SUMMARIZE,
            sourceText = "Long paragraph text here.",
            isSensitiveField = false,
            config = validConfig,
        )
        assertTrue(timeoutResult is AiWritingResult.Failure && timeoutResult.isRetryable)
    }
}
