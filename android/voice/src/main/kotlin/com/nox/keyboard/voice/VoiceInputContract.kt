package com.nox.keyboard.voice

import kotlinx.coroutines.flow.StateFlow

/**
 * Architectural contract for future voice dictation input.
 */
enum class VoiceSessionState {
    IDLE,
    LISTENING,
    PROCESSING,
    UNAVAILABLE,
}

interface VoiceInputController {
    val state: StateFlow<VoiceSessionState>
    fun startListening(localeTag: String)
    fun stopListening()
}
