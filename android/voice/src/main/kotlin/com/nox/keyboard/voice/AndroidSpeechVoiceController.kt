package com.nox.keyboard.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Production Android SpeechRecognizer controller for Nox Keyboard (Patch 07).
 *
 * - Never records audio unless explicitly started by the user.
 * - Prefers Android on-device offline recognition when available (API 31+).
 * - Clearly reports whether processing is local or via an external speech service.
 * - Handles audio focus interruptions and cleans up resources on pause/stop/cancel/release.
 */
class AndroidSpeechVoiceController(
    private val context: Context,
    private val callbacks: VoiceRecognitionCallbacks,
) : VoiceInputController {

    private val _sessionState = MutableStateFlow(VoiceSessionState.IDLE)
    override val state: StateFlow<VoiceSessionState> = _sessionState.asStateFlow()

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (
            focusChange == AudioManager.AUDIOFOCUS_LOSS ||
            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            handleAudioInterruption()
        }
    }

    fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    fun isOnDeviceOfflineAvailable(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    fun isExternalRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun resolveProcessingMode(preferOffline: Boolean = true): VoiceProcessingMode {
        val offline = isOnDeviceOfflineAvailable()
        val external = isExternalRecognitionAvailable()
        return when {
            preferOffline && offline -> VoiceProcessingMode.ON_DEVICE_OFFLINE
            external -> VoiceProcessingMode.EXTERNAL_SPEECH_SERVICE
            offline -> VoiceProcessingMode.ON_DEVICE_OFFLINE
            else -> VoiceProcessingMode.UNAVAILABLE
        }
    }

    fun setPreferOffline(preferOffline: Boolean) {
        val mode = resolveProcessingMode(preferOffline)
        updateUiState {
            it.copy(
                preferOffline = preferOffline,
                offlineAvailable = isOnDeviceOfflineAvailable(),
                processingMode = mode,
            )
        }
    }

    override fun startListening(localeTag: String) {
        val hasPerm = hasMicrophonePermission()
        if (!hasPerm) {
            updateUiState {
                it.copy(
                    sessionState = VoiceSessionState.IDLE,
                    localeTag = localeTag,
                    hasMicPermission = false,
                    error = VoiceErrorKind.PERMISSION_DENIED,
                )
            }
            callbacks.onMicPermissionRequired()
            return
        }

        val mode = resolveProcessingMode(_uiState.value.preferOffline)
        if (mode == VoiceProcessingMode.UNAVAILABLE) {
            updateUiState {
                it.copy(
                    sessionState = VoiceSessionState.UNAVAILABLE,
                    localeTag = localeTag,
                    hasMicPermission = true,
                    offlineAvailable = false,
                    processingMode = VoiceProcessingMode.UNAVAILABLE,
                    error = VoiceErrorKind.SERVICE_UNAVAILABLE,
                )
            }
            return
        }

        destroyRecognizer()
        requestAudioFocus()

        val recognizer = try {
            if (mode == VoiceProcessingMode.ON_DEVICE_OFFLINE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        } catch (_: Throwable) {
            null
        }

        if (recognizer == null) {
            abandonAudioFocus()
            updateUiState {
                it.copy(
                    sessionState = VoiceSessionState.UNAVAILABLE,
                    error = VoiceErrorKind.SERVICE_UNAVAILABLE,
                )
            }
            return
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(createRecognitionListener(localeTag))

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            if (mode == VoiceProcessingMode.ON_DEVICE_OFFLINE) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY)
            }
        }

        updateUiState {
            it.copy(
                sessionState = VoiceSessionState.LISTENING,
                localeTag = localeTag,
                hasMicPermission = true,
                offlineAvailable = isOnDeviceOfflineAvailable(),
                processingMode = mode,
                partialTranscript = "",
                error = null,
            )
        }

        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            destroyRecognizer()
            abandonAudioFocus()
            updateUiState {
                it.copy(
                    sessionState = VoiceSessionState.IDLE,
                    error = VoiceErrorKind.SERVICE_UNAVAILABLE,
                )
            }
        }
    }

    fun pauseListening() {
        speechRecognizer?.stopListening()
        abandonAudioFocus()
        updateUiState {
            it.copy(
                sessionState = VoiceSessionState.IDLE,
                rmsLevel = 0f,
            )
        }
    }

    override fun stopListening() {
        speechRecognizer?.stopListening()
        abandonAudioFocus()
        updateUiState {
            it.copy(
                sessionState = VoiceSessionState.PROCESSING,
                rmsLevel = 0f,
            )
        }
    }

    fun cancelListening() {
        destroyRecognizer()
        abandonAudioFocus()
        updateUiState {
            it.copy(
                sessionState = VoiceSessionState.IDLE,
                partialTranscript = "",
                rmsLevel = 0f,
                error = null,
            )
        }
    }

    fun release() {
        destroyRecognizer()
        abandonAudioFocus()
    }

    private fun handleAudioInterruption() {
        destroyRecognizer()
        abandonAudioFocus()
        updateUiState {
            it.copy(
                sessionState = VoiceSessionState.IDLE,
                rmsLevel = 0f,
                error = VoiceErrorKind.AUDIO_INTERRUPTED,
            )
        }
    }

    private fun createRecognitionListener(localeTag: String): RecognitionListener =
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                updateUiState { it.copy(sessionState = VoiceSessionState.LISTENING, error = null) }
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                updateUiState { it.copy(rmsLevel = rmsdB.coerceIn(0f, 12f)) }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                updateUiState { it.copy(sessionState = VoiceSessionState.PROCESSING, rmsLevel = 0f) }
            }

            override fun onError(error: Int) {
                val mapped = mapRecognizerError(error)
                destroyRecognizer()
                abandonAudioFocus()
                updateUiState {
                    it.copy(
                        sessionState = VoiceSessionState.IDLE,
                        rmsLevel = 0f,
                        error = mapped,
                    )
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val rawBest = matches.firstOrNull().orEmpty()
                val formatted = VoicePunctuationProcessor.applySpokenPunctuation(rawBest, localeTag)
                destroyRecognizer()
                abandonAudioFocus()
                updateUiState {
                    it.copy(
                        sessionState = VoiceSessionState.IDLE,
                        partialTranscript = "",
                        finalTranscript = formatted,
                        rmsLevel = 0f,
                        error = null,
                    )
                }
                if (formatted.isNotEmpty()) {
                    callbacks.onFinalTranscript(formatted)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val partial = matches.firstOrNull().orEmpty()
                if (partial.isNotEmpty()) {
                    updateUiState { it.copy(partialTranscript = partial) }
                    callbacks.onPartialTranscript(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            audioFocusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE,
            )
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(audioFocusListener)
        }
    }

    private fun destroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun buildInitialState(): VoiceUiState {
        val offline = isOnDeviceOfflineAvailable()
        val mode = resolveProcessingMode(preferOffline = true)
        return VoiceUiState(
            sessionState = if (mode == VoiceProcessingMode.UNAVAILABLE) {
                VoiceSessionState.UNAVAILABLE
            } else {
                VoiceSessionState.IDLE
            },
            processingMode = mode,
            offlineAvailable = offline,
            hasMicPermission = hasMicrophonePermission(),
        )
    }

    private fun updateUiState(transform: (VoiceUiState) -> VoiceUiState) {
        val updated = transform(_uiState.value)
        _uiState.value = updated
        _sessionState.value = updated.sessionState
        callbacks.onStateChanged(updated)
    }

    companion object {
        fun mapRecognizerError(errorCode: Int): VoiceErrorKind = when (errorCode) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceErrorKind.PERMISSION_DENIED
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_SERVER -> VoiceErrorKind.NETWORK_ERROR
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceErrorKind.NO_SPEECH_MATCH
            SpeechRecognizer.ERROR_AUDIO -> VoiceErrorKind.AUDIO_INTERRUPTED
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> VoiceErrorKind.RECOGNIZER_BUSY
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> VoiceErrorKind.LANGUAGE_UNSUPPORTED
            else -> VoiceErrorKind.UNKNOWN
        }
    }
}
