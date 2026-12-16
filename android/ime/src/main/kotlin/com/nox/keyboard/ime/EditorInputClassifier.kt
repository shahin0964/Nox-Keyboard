package com.nox.keyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.nox.keyboard.security.InputSecurityPolicy

enum class InputFieldKind {
    NORMAL_TEXT,
    MULTILINE_TEXT,
    EMAIL,
    URL,
    PHONE,
    NUMERIC,
    PASSWORD,
    PIN,
    SEARCH,
}

enum class KeyboardMode {
    QWERTY,
    SYMBOLS_PRIMARY,
    SYMBOLS_SECONDARY,
    NUMERIC,
    PHONE,
}

enum class EditorActionKind(val label: String) {
    ENTER("↵"),
    DONE("Done"),
    NEXT("Next"),
    PREVIOUS("Prev"),
    SEARCH("Search"),
    GO("Go"),
    SEND("Send"),
}

enum class AutoCapMode {
    NONE,
    SENTENCES,
    WORDS,
    CHARACTERS,
}

data class InputFieldProfile(
    val fieldKind: InputFieldKind,
    val defaultMode: KeyboardMode,
    val actionKind: EditorActionKind,
    val imeActionId: Int,
    val isSensitive: Boolean,
    val allowPersonalDataCollection: Boolean,
    val allowPrediction: Boolean,
    val autoCapMode: AutoCapMode,
)

/**
 * Classifies Android [EditorInfo] and [InputType] into a deterministic [InputFieldProfile].
 * Enforces privacy boundaries via [InputSecurityPolicy] for password, PIN, and incognito fields.
 */
object EditorInputClassifier {

    fun classify(editorInfo: EditorInfo?): InputFieldProfile {
        if (editorInfo == null) {
            return classifyRaw(
                inputType = InputType.TYPE_CLASS_TEXT,
                imeOptions = EditorInfo.IME_ACTION_NONE,
            )
        }
        return classifyRaw(
            inputType = editorInfo.inputType,
            imeOptions = editorInfo.imeOptions,
        )
    }

    fun classifyRaw(inputType: Int, imeOptions: Int): InputFieldProfile {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        val isSensitive = InputSecurityPolicy.isSensitiveInputType(inputType, imeOptions)
        val isMultiLine = inputClass == InputType.TYPE_CLASS_TEXT &&
            (flags and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        val imeAction = imeOptions and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        val fieldKind = when (inputClass) {
            InputType.TYPE_CLASS_PHONE -> InputFieldKind.PHONE
            InputType.TYPE_CLASS_NUMBER -> {
                if (variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) {
                    InputFieldKind.PIN
                } else {
                    InputFieldKind.NUMERIC
                }
            }
            InputType.TYPE_CLASS_DATETIME -> InputFieldKind.NUMERIC
            InputType.TYPE_CLASS_TEXT -> when {
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> InputFieldKind.PASSWORD
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> InputFieldKind.EMAIL
                variation == InputType.TYPE_TEXT_VARIATION_URI -> InputFieldKind.URL
                imeAction == EditorInfo.IME_ACTION_SEARCH -> InputFieldKind.SEARCH
                isMultiLine -> InputFieldKind.MULTILINE_TEXT
                else -> InputFieldKind.NORMAL_TEXT
            }
            else -> InputFieldKind.NORMAL_TEXT
        }

        val defaultMode = when (fieldKind) {
            InputFieldKind.PHONE -> KeyboardMode.PHONE
            InputFieldKind.NUMERIC, InputFieldKind.PIN -> KeyboardMode.NUMERIC
            else -> KeyboardMode.QWERTY
        }

        val actionKind = resolveActionKind(
            imeAction = imeAction,
            noEnterAction = noEnterAction,
            isMultiLine = isMultiLine,
        )

        val autoCapMode = if (
            inputClass == InputType.TYPE_CLASS_TEXT &&
            !isSensitive &&
            fieldKind != InputFieldKind.EMAIL &&
            fieldKind != InputFieldKind.URL
        ) {
            when {
                (flags and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0 -> AutoCapMode.CHARACTERS
                (flags and InputType.TYPE_TEXT_FLAG_CAP_WORDS) != 0 -> AutoCapMode.WORDS
                (flags and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0 -> AutoCapMode.SENTENCES
                else -> AutoCapMode.NONE
            }
        } else {
            AutoCapMode.NONE
        }

        val noSuggestions = inputClass == InputType.TYPE_CLASS_TEXT &&
            (flags and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0

        val allowPrediction = !isSensitive &&
            !noSuggestions &&
            fieldKind != InputFieldKind.PASSWORD &&
            fieldKind != InputFieldKind.PIN &&
            fieldKind != InputFieldKind.NUMERIC &&
            fieldKind != InputFieldKind.PHONE &&
            fieldKind != InputFieldKind.URL &&
            fieldKind != InputFieldKind.EMAIL

        return InputFieldProfile(
            fieldKind = fieldKind,
            defaultMode = defaultMode,
            actionKind = actionKind,
            imeActionId = imeAction,
            isSensitive = isSensitive,
            allowPersonalDataCollection = !isSensitive,
            allowPrediction = allowPrediction,
            autoCapMode = autoCapMode,
        )
    }

    private fun resolveActionKind(
        imeAction: Int,
        noEnterAction: Boolean,
        isMultiLine: Boolean,
    ): EditorActionKind {
        if (noEnterAction || isMultiLine) {
            return EditorActionKind.ENTER
        }
        return when (imeAction) {
            EditorInfo.IME_ACTION_SEARCH -> EditorActionKind.SEARCH
            EditorInfo.IME_ACTION_GO -> EditorActionKind.GO
            EditorInfo.IME_ACTION_SEND -> EditorActionKind.SEND
            EditorInfo.IME_ACTION_NEXT -> EditorActionKind.NEXT
            EditorInfo.IME_ACTION_PREVIOUS -> EditorActionKind.PREVIOUS
            EditorInfo.IME_ACTION_DONE -> EditorActionKind.DONE
            else -> EditorActionKind.ENTER
        }
    }
}
