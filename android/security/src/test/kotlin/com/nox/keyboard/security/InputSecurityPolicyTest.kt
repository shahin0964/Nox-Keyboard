package com.nox.keyboard.security

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputSecurityPolicyTest {

    @Test
    fun `detects password and incognito input fields`() {
        assertTrue(
            InputSecurityPolicy.isSensitiveInputType(
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            )
        )
        assertTrue(
            InputSecurityPolicy.isSensitiveInputType(
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        )
        assertTrue(
            InputSecurityPolicy.isSensitiveInputType(
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            )
        )
        assertTrue(
            InputSecurityPolicy.isSensitiveInputType(
                InputType.TYPE_CLASS_TEXT,
                EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING,
            )
        )
    }

    @Test
    fun `allows standard text fields`() {
        assertFalse(
            InputSecurityPolicy.isSensitiveInputType(
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL
            )
        )
    }
}
