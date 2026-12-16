package com.nox.keyboard.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.nox.keyboard.themes.NoxThemePalette
import com.nox.keyboard.voice.VoiceSessionState
import com.nox.keyboard.voice.VoiceUiState

/**
 * Pure native Android View panel for Voice Typing (Patch 07).
 * Displays listening status, active language, local-vs-external processing disclosure,
 * offline availability info, partial transcript, error state, and Start/Pause/Stop/Cancel controls.
 */
class VoiceTypingPanelView(
    context: Context,
    private val callbacks: PanelCallbacks,
) : LinearLayout(context) {

    interface PanelCallbacks {
        fun onVoiceStart()
        fun onVoicePause()
        fun onVoiceStop()
        fun onVoiceCancel()
        fun onVoiceSwitchLanguage()
        fun onVoiceClose()
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }

    fun render(
        state: VoiceUiState,
        languageDisplayName: String,
        palette: NoxThemePalette,
    ) {
        removeAllViews()
        setBackgroundColor(palette.backgroundArgb.toInt())
        setPadding(dp(14), dp(12), dp(14), dp(14))

        // Top header: language selector + back to keyboard for manual correction
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val langChip = TextView(context).apply {
            text = "🌐 $languageDisplayName"
            contentDescription = "Switch voice language"
            setTextColor(palette.accentArgb.toInt())
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener { callbacks.onVoiceSwitchLanguage() }
        }

        val spacer = TextView(context).apply {
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val backToKeyboardBtn = TextView(context).apply {
            text = "⌨ Edit"
            contentDescription = "Return to keyboard for manual text correction"
            setTextColor(palette.textPrimaryArgb.toInt())
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(10), dp(6), dp(8), dp(6))
            setOnClickListener { callbacks.onVoiceClose() }
        }

        header.addView(langChip)
        header.addView(spacer)
        header.addView(backToKeyboardBtn)
        addView(header)

        // Status label
        val statusLabel = when (state.sessionState) {
            VoiceSessionState.LISTENING -> "● Listening…"
            VoiceSessionState.PROCESSING -> "Processing speech…"
            VoiceSessionState.UNAVAILABLE -> "Speech service unavailable"
            VoiceSessionState.IDLE -> if (state.error != null) "Paused / Ready to retry" else "Tap Start to dictate"
        }

        val statusView = TextView(context).apply {
            text = statusLabel
            setTextColor(
                if (state.sessionState == VoiceSessionState.LISTENING) {
                    palette.accentArgb.toInt()
                } else {
                    palette.textPrimaryArgb.toInt()
                },
            )
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(4))
        }
        addView(statusView)

        // Privacy & Offline availability disclosure
        val offlineBadge = if (state.offlineAvailable) "Offline ready" else "Offline unavailable"
        val disclosureView = TextView(context).apply {
            text = "${state.processingMode.disclosureText} · $offlineBadge"
            setTextColor(palette.textSecondaryArgb.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(2), dp(8), dp(8))
        }
        addView(disclosureView)

        // Live partial transcript or error message
        val voiceError = state.error
        val previewText = when {
            voiceError != null -> voiceError.userMessage
            state.partialTranscript.isNotEmpty() -> state.partialTranscript
            else -> ""
        }
        if (previewText.isNotEmpty()) {
            val previewView = TextView(context).apply {
                text = previewText
                setTextColor(palette.textPrimaryArgb.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                maxLines = 2
                setPadding(dp(8), dp(6), dp(8), dp(10))
            }
            addView(previewView)
        }

        // Control row: Start / Pause / Stop / Cancel
        val controls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        }

        val isListening = state.sessionState == VoiceSessionState.LISTENING
        controls.addView(
            buildControlButton(
                label = if (isListening) "Pause" else "Start",
                accent = !isListening,
                palette = palette,
            ) {
                if (isListening) callbacks.onVoicePause() else callbacks.onVoiceStart()
            },
        )
        controls.addView(
            buildControlButton(
                label = "Stop",
                accent = false,
                palette = palette,
            ) {
                callbacks.onVoiceStop()
            },
        )
        controls.addView(
            buildControlButton(
                label = "Cancel",
                accent = false,
                palette = palette,
            ) {
                callbacks.onVoiceCancel()
            },
        )
        addView(controls)
    }

    private fun buildControlButton(
        label: String,
        accent: Boolean,
        palette: NoxThemePalette,
        onClick: () -> Unit,
    ): TextView {
        return TextView(context).apply {
            text = label
            contentDescription = "Voice $label"
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(if (accent) Color.WHITE else palette.textPrimaryArgb.toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(if (accent) palette.accentArgb.toInt() else palette.keySecondaryArgb.toInt())
                setStroke(dp(1), palette.borderSubtleArgb.toInt())
            }
            layoutParams = LayoutParams(0, dp(42), 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }
}
