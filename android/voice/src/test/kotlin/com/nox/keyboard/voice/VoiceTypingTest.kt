package com.nox.keyboard.voice

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTypingTest {

    @Test
    fun `applies spoken punctuation rules for english and bengali`() {
        assertEquals(
            "Hello world, how are you?",
            VoicePunctuationProcessor.applySpokenPunctuation(
                "Hello world comma how are you question mark",
                "en-US",
            ),
        )
        assertEquals(
            "Done.",
            VoicePunctuationProcessor.applySpokenPunctuation("Done period", "en-US"),
        )
        assertEquals(
            "আমি ভালো আছি।",
            VoicePunctuationProcessor.applySpokenPunctuation("আমি ভালো আছি দাঁড়ি", "bn-BD"),
        )
    }

    @Test
    fun `maps Android SpeechRecognizer error codes accurately`() {
        assertEquals(
            VoiceErrorKind.PERMISSION_DENIED,
            AndroidSpeechVoiceController.mapRecognizerError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS),
        )
        assertEquals(
            VoiceErrorKind.NETWORK_ERROR,
            AndroidSpeechVoiceController.mapRecognizerError(SpeechRecognizer.ERROR_NETWORK),
        )
        assertEquals(
            VoiceErrorKind.NETWORK_ERROR,
            AndroidSpeechVoiceController.mapRecognizerError(SpeechRecognizer.ERROR_NETWORK_TIMEOUT),
        )
        assertEquals(
            VoiceErrorKind.NO_SPEECH_MATCH,
            AndroidSpeechVoiceController.mapRecognizerError(SpeechRecognizer.ERROR_NO_MATCH),
        )
        assertEquals(
            VoiceErrorKind.AUDIO_INTERRUPTED,
            AndroidSpeechVoiceController.mapRecognizerError(SpeechRecognizer.ERROR_AUDIO),
        )
        assertEquals(
            VoiceErrorKind.RECOGNIZER_BUSY,
            AndroidSpeechVoiceController.mapRecognizerError(SpeechRecognizer.ERROR_RECOGNIZER_BUSY),
        )
        assertEquals(
            VoiceErrorKind.LANGUAGE_UNSUPPORTED,
            AndroidSpeechVoiceController.mapRecognizerError(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED),
        )
    }

    @Test
    fun `processing mode provides clear local vs external disclosure text`() {
        assertTrue(VoiceProcessingMode.ON_DEVICE_OFFLINE.disclosureText.contains("offline", ignoreCase = true))
        assertTrue(VoiceProcessingMode.EXTERNAL_SPEECH_SERVICE.disclosureText.contains("network", ignoreCase = true))
        assertTrue(VoiceProcessingMode.UNAVAILABLE.disclosureText.contains("unavailable", ignoreCase = true))
    }
}
