package com.nox.keyboard.voice

enum class VoiceProcessingMode(val disclosureText: String) {
    ON_DEVICE_OFFLINE("Processed locally on-device (offline)"),
    EXTERNAL_SPEECH_SERVICE("Processed by device speech service (may use network)"),
    UNAVAILABLE("No compatible Android speech service available"),
}

enum class VoiceErrorKind(val userMessage: String) {
    PERMISSION_DENIED("Microphone permission is required for voice typing."),
    SERVICE_UNAVAILABLE("Android speech recognition service is unavailable on this device."),
    NETWORK_ERROR("Network error during speech recognition. Check connection or offline language pack."),
    NO_SPEECH_MATCH("Could not recognize speech. Tap Start to try again."),
    AUDIO_INTERRUPTED("Microphone was interrupted by another audio source."),
    RECOGNIZER_BUSY("Speech recognizer is busy. Please wait and retry."),
    LANGUAGE_UNSUPPORTED("Selected language is not supported by the installed speech service."),
    UNKNOWN("Voice recognition failed. Please try again."),
}

data class VoiceUiState(
    val sessionState: VoiceSessionState = VoiceSessionState.IDLE,
    val localeTag: String = "en-US",
    val processingMode: VoiceProcessingMode = VoiceProcessingMode.UNAVAILABLE,
    val offlineAvailable: Boolean = false,
    val preferOffline: Boolean = true,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val error: VoiceErrorKind? = null,
    val rmsLevel: Float = 0f,
    val hasMicPermission: Boolean = false,
)

/**
 * Callback interface for real-time voice recognition events delivered to the IME.
 */
interface VoiceRecognitionCallbacks {
    fun onPartialTranscript(text: String)
    fun onFinalTranscript(text: String)
    fun onStateChanged(state: VoiceUiState)
    fun onMicPermissionRequired()
}
