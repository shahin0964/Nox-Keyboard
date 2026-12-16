package com.nox.keyboard.ime

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

/**
 * Selection-safe text editing operations over Android [InputConnection].
 * Strictly never logs or persists typed user text.
 */
object InputConnectionEditor {

    fun commitText(inputConnection: InputConnection?, text: CharSequence): Boolean {
        val ic = inputConnection ?: return false
        return ic.commitText(text, 1)
    }

    /**
     * Deletes the active selection if one exists; otherwise deletes one logical character
     * (safely handling UTF-16 surrogate pairs such as emoji).
     */
    fun deleteBackward(
        inputConnection: InputConnection?,
        selectionStart: Int,
        selectionEnd: Int,
    ): Boolean {
        val ic = inputConnection ?: return false

        // Selection-safe deletion: replace active selection with empty text.
        if (selectionStart >= 0 && selectionEnd >= 0 && selectionStart != selectionEnd) {
            return ic.commitText("", 1)
        }

        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            return ic.commitText("", 1)
        }

        val before = ic.getTextBeforeCursor(2, 0)
        if (before.isNullOrEmpty()) {
            return false
        }

        val deleteCount = if (
            before.length >= 2 &&
            Character.isSurrogatePair(before[before.length - 2], before[before.length - 1])
        ) {
            2
        } else {
            1
        }
        return ic.deleteSurroundingText(deleteCount, 0)
    }

    /**
     * Moves cursor relative to the current selection position safely without out-of-bounds indices.
     */
    fun moveCursor(
        inputConnection: InputConnection?,
        delta: Int,
        selectionStart: Int,
        selectionEnd: Int,
    ): Boolean {
        val ic = inputConnection ?: return false
        if (delta == 0) return false

        val anchor = if (selectionEnd >= 0) selectionEnd else selectionStart
        if (anchor < 0) return false

        val target = (anchor + delta).coerceAtLeast(0)
        return ic.setSelection(target, target)
    }

    fun performSelectAll(inputConnection: InputConnection?): Boolean =
        inputConnection?.performContextMenuAction(android.R.id.selectAll) ?: false

    fun performCopy(inputConnection: InputConnection?): Boolean =
        inputConnection?.performContextMenuAction(android.R.id.copy) ?: false

    fun performCut(inputConnection: InputConnection?): Boolean =
        inputConnection?.performContextMenuAction(android.R.id.cut) ?: false

    fun performPaste(inputConnection: InputConnection?): Boolean =
        inputConnection?.performContextMenuAction(android.R.id.paste) ?: false

    /**
     * Executes the active [EditorActionKind] (Next, Done, Search, Go, Send, Previous)
     * or inserts a newline for multiline/enter fields.
     */
    fun performEditorAction(
        inputConnection: InputConnection?,
        profile: InputFieldProfile,
    ): Boolean {
        val ic = inputConnection ?: return false

        return when (profile.actionKind) {
            EditorActionKind.ENTER -> {
                if (profile.fieldKind == InputFieldKind.MULTILINE_TEXT) {
                    ic.commitText("\n", 1)
                } else {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)) &&
                        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                }
            }
            EditorActionKind.SEARCH -> ic.performEditorAction(EditorInfo.IME_ACTION_SEARCH)
            EditorActionKind.GO -> ic.performEditorAction(EditorInfo.IME_ACTION_GO)
            EditorActionKind.SEND -> ic.performEditorAction(EditorInfo.IME_ACTION_SEND)
            EditorActionKind.NEXT -> ic.performEditorAction(EditorInfo.IME_ACTION_NEXT)
            EditorActionKind.PREVIOUS -> ic.performEditorAction(EditorInfo.IME_ACTION_PREVIOUS)
            EditorActionKind.DONE -> ic.performEditorAction(EditorInfo.IME_ACTION_DONE)
        }
    }
}
