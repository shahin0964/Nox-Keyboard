package com.nox.keyboard.ime

import android.graphics.RectF

enum class KeyAction {
    CHARACTER,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    SYMBOLS,
    SYMBOLS_MORE,
    ALPHA,
    SWITCH_LANGUAGE
}

data class KeySpec(
    val label: String,
    val output: String = "",
    val hint: String = "",
    val subKeys: List<String> = emptyList(),
    val action: KeyAction = KeyAction.CHARACTER,
    val weight: Float = 1f,
    val isFunctional: Boolean = false,
    val isAction: Boolean = false
)

data class MeasuredKey(
    val spec: KeySpec,
    val rect: RectF
)
