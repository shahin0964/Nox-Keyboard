package com.nox.keyboard.ime

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Real Android audio and haptic feedback controller respecting user settings.
 */
class KeyFeedbackController(
    context: Context,
) {
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun performKeyFeedback(
        view: View?,
        action: KeyAction,
        config: KeyboardLayoutConfig,
    ) {
        if (config.hapticEnabled) {
            triggerHaptic(view, config.safeHapticDurationMs)
        }
        if (config.soundEnabled) {
            triggerSound(action, config.safeSoundVolume)
        }
    }

    private fun triggerHaptic(view: View?, durationMs: Int) {
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(
                        VibrationEffect.createOneShot(
                            durationMs.toLong(),
                            VibrationEffect.DEFAULT_AMPLITUDE,
                        ),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(durationMs.toLong())
                }
            }.onFailure {
                view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        } else {
            view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun triggerSound(action: KeyAction, volume: Float) {
        val am = audioManager ?: return
        val effect = when (action) {
            KeyAction.Backspace -> AudioManager.FX_KEYPRESS_DELETE
            KeyAction.Space -> AudioManager.FX_KEYPRESS_SPACEBAR
            KeyAction.EditorAction -> AudioManager.FX_KEYPRESS_RETURN
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        am.playSoundEffect(effect, volume)
    }
}
