package com.nox.keyboard.clipboard

import android.content.ClipDescription
import android.os.Build

/**
 * Detects sensitive clipboard content to exclude it from clipboard history.
 * Checks Android 13+ EXTRA_IS_SENSITIVE metadata plus heuristic detectors
 * for payment cards (Luhn-validated), PEM private keys, JWT/Bearer tokens, and OTP codes.
 */
object ClipboardSensitivityDetector {

    private val privateKeyRegex = Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----")
    private val jwtRegex = Regex("\\beyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\b")
    private val bearerRegex = Regex("\\bBearer\\s+[A-Za-z0-9._-]{20,}\\b", RegexOption.IGNORE_CASE)
    private val otpPhraseRegex = Regex("\\b(otp|verification code|one[- ]time password|passcode)\\b", RegexOption.IGNORE_CASE)
    private val cardCandidateRegex = Regex("\\b(?:\\d[ -]?){13,19}\\b")

    fun isMarkedSensitiveByAndroid(description: ClipDescription?): Boolean {
        if (description == null) return false
        val extras = description.extras ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)
        } else {
            extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
        }
    }

    fun isSensitiveText(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false

        if (privateKeyRegex.containsMatchIn(trimmed)) return true
        if (jwtRegex.containsMatchIn(trimmed)) return true
        if (bearerRegex.containsMatchIn(trimmed)) return true
        if (otpPhraseRegex.containsMatchIn(trimmed) && Regex("\\b\\d{4,8}\\b").containsMatchIn(trimmed)) {
            return true
        }

        // Luhn-validated payment card detection
        for (match in cardCandidateRegex.findAll(trimmed)) {
            val digits = match.value.filter { it.isDigit() }
            if (digits.length in 13..19 && passesLuhnCheck(digits)) {
                return true
            }
        }
        return false
    }

    internal fun passesLuhnCheck(digits: String): Boolean {
        var sum = 0
        var doubleNext = false
        for (i in digits.length - 1 downTo 0) {
            var d = digits[i] - '0'
            if (doubleNext) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            doubleNext = !doubleNext
        }
        return sum > 0 && sum % 10 == 0
    }
}
