package com.nox.keyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertTrue
import org.junit.Test

class InputConnectionEditorTest {

    @Test
    fun `deletes active selection safely without corrupting surrounding text`() {
        val ic = mockk<InputConnection>(relaxed = true)
        every { ic.commitText("", 1) } returns true

        val result = InputConnectionEditor.deleteBackward(
            inputConnection = ic,
            selectionStart = 2,
            selectionEnd = 6,
        )

        assertTrue(result)
        verify(exactly = 1) { ic.commitText("", 1) }
        verify(exactly = 0) { ic.deleteSurroundingText(any(), any()) }
    }

    @Test
    fun `deletes single character or full utf16 surrogate pair cleanly`() {
        val ic = mockk<InputConnection>(relaxed = true)
        every { ic.getSelectedText(0) } returns null
        every { ic.getTextBeforeCursor(2, 0) } returns "a😀"
        every { ic.deleteSurroundingText(2, 0) } returns true

        val result = InputConnectionEditor.deleteBackward(
            inputConnection = ic,
            selectionStart = 3,
            selectionEnd = 3,
        )

        assertTrue(result)
        verify(exactly = 1) { ic.deleteSurroundingText(2, 0) }
    }

    @Test
    fun `moves cursor safely clamped at zero`() {
        val ic = mockk<InputConnection>(relaxed = true)
        every { ic.setSelection(0, 0) } returns true

        val result = InputConnectionEditor.moveCursor(
            inputConnection = ic,
            delta = -5,
            selectionStart = 2,
            selectionEnd = 2,
        )

        assertTrue(result)
        verify(exactly = 1) { ic.setSelection(0, 0) }
    }

    @Test
    fun `dispatches search and multiline newline editor actions`() {
        val ic = mockk<InputConnection>(relaxed = true)
        every { ic.performEditorAction(EditorInfo.IME_ACTION_SEARCH) } returns true
        every { ic.commitText("\n", 1) } returns true

        val searchProfile = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT,
            imeOptions = EditorInfo.IME_ACTION_SEARCH,
        )
        assertTrue(InputConnectionEditor.performEditorAction(ic, searchProfile))
        verify(exactly = 1) { ic.performEditorAction(EditorInfo.IME_ACTION_SEARCH) }

        val multilineProfile = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        assertTrue(InputConnectionEditor.performEditorAction(ic, multilineProfile))
        verify(exactly = 1) { ic.commitText("\n", 1) }
    }
}
