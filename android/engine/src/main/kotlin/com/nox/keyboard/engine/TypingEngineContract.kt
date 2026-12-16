package com.nox.keyboard.engine

/**
 * Architectural contract for Nox Keyboard's typing and text-processing engine.
 * Concrete typing, composing, and prediction engines will be implemented in subsequent patches.
 */
sealed interface InputEvent {
    data class CharacterKey(val codePoint: Int) : InputEvent
    data object Backspace : InputEvent
    data object Enter : InputEvent
    data object Space : InputEvent
}

data class ComposingState(
    val composingText: String = "",
    val isSensitiveField: Boolean = false,
)

interface TypingEngine {
    fun onInputEvent(event: InputEvent, state: ComposingState): ComposingState
    fun reset()
}
