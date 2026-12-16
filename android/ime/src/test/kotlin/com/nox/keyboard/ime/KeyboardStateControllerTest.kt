package com.nox.keyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardStateControllerTest {

    @Test
    fun `shift once resets after committing a letter and double tap enables caps lock`() {
        val controller = KeyboardStateController(doubleTapWindowMs = 350L)

        controller.onShiftTap(1000L)
        assertEquals(ShiftState.SHIFT_ONCE, controller.shiftState)

        controller.onTextCommitted("A")
        assertEquals(ShiftState.OFF, controller.shiftState)

        // Double-tap shift enters CAPS_LOCK
        controller.onShiftTap(2000L)
        controller.onShiftTap(2200L)
        assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)

        // Caps lock persists after letter commit
        controller.onTextCommitted("B")
        assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)

        // Next tap turns off caps lock
        controller.onShiftTap(3000L)
        assertEquals(ShiftState.OFF, controller.shiftState)
    }

    @Test
    fun `switches layout mode automatically when moving between text and numeric fields`() {
        val controller = KeyboardStateController()

        val numericProfile = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_NUMBER,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        controller.onStartInput(numericProfile, restarting = false)
        assertEquals(KeyboardMode.NUMERIC, controller.mode)

        val textProfile = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT,
            imeOptions = EditorInfo.IME_ACTION_SEND,
        )
        controller.onStartInput(textProfile, restarting = false)
        assertEquals(KeyboardMode.QWERTY, controller.mode)
        assertEquals(EditorActionKind.SEND, controller.profile.actionKind)
    }
}
