package com.nox.keyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorInputClassifierTest {

    @Test
    fun `classifies normal and multiline text fields`() {
        val normal = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        assertEquals(InputFieldKind.NORMAL_TEXT, normal.fieldKind)
        assertEquals(KeyboardMode.QWERTY, normal.defaultMode)
        assertEquals(EditorActionKind.DONE, normal.actionKind)
        assertFalse(normal.isSensitive)
        assertTrue(normal.allowPrediction)

        val multiline = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        assertEquals(InputFieldKind.MULTILINE_TEXT, multiline.fieldKind)
        assertEquals(EditorActionKind.ENTER, multiline.actionKind)
    }

    @Test
    fun `classifies email, url, search, phone, and numeric fields`() {
        val email = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            imeOptions = EditorInfo.IME_ACTION_NEXT,
        )
        assertEquals(InputFieldKind.EMAIL, email.fieldKind)
        assertEquals(EditorActionKind.NEXT, email.actionKind)
        assertFalse(email.allowPrediction)

        val url = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI,
            imeOptions = EditorInfo.IME_ACTION_GO,
        )
        assertEquals(InputFieldKind.URL, url.fieldKind)
        assertEquals(EditorActionKind.GO, url.actionKind)

        val search = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT,
            imeOptions = EditorInfo.IME_ACTION_SEARCH,
        )
        assertEquals(InputFieldKind.SEARCH, search.fieldKind)
        assertEquals(EditorActionKind.SEARCH, search.actionKind)

        val phone = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_PHONE,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        assertEquals(InputFieldKind.PHONE, phone.fieldKind)
        assertEquals(KeyboardMode.PHONE, phone.defaultMode)

        val numeric = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_NUMBER,
            imeOptions = EditorInfo.IME_ACTION_NEXT,
        )
        assertEquals(InputFieldKind.NUMERIC, numeric.fieldKind)
        assertEquals(KeyboardMode.NUMERIC, numeric.defaultMode)
    }

    @Test
    fun `detects password and pin fields as sensitive and disables data collection and prediction`() {
        val password = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        assertEquals(InputFieldKind.PASSWORD, password.fieldKind)
        assertTrue(password.isSensitive)
        assertFalse(password.allowPersonalDataCollection)
        assertFalse(password.allowPrediction)

        val pin = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        assertEquals(InputFieldKind.PIN, pin.fieldKind)
        assertEquals(KeyboardMode.NUMERIC, pin.defaultMode)
        assertTrue(pin.isSensitive)
        assertFalse(pin.allowPersonalDataCollection)
        assertFalse(pin.allowPrediction)
    }
}
