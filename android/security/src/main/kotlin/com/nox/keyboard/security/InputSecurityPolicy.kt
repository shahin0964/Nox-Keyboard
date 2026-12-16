package com.nox.keyboard.security

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Security & privacy boundary classifier for Android input fields.
 * Ensures password, PIN, and incognito fields never trigger learning, clipboard capture, or cloud features.
 */
object InputSecurityPolicy {

    fun isSensitiveInputType(inputType: Int, imeOptions: Int = 0): Boolean {
        if ((imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) {
            return true
        }

        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        return when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }
}
