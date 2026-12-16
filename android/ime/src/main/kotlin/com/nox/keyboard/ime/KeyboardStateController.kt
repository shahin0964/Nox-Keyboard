package com.nox.keyboard.ime

/**
 * Pure state machine governing keyboard layout mode, shift/caps-lock,
 * automatic capitalization, one-handed/floating modes, and clean resets across app switches.
 */
class KeyboardStateController(
    private val doubleTapWindowMs: Long = 350L,
    initialConfig: KeyboardLayoutConfig = KeyboardLayoutConfig(),
) {
    var profile: InputFieldProfile = EditorInputClassifier.classify(null)
        private set

    var config: KeyboardLayoutConfig = initialConfig
        private set

    var mode: KeyboardMode = KeyboardMode.QWERTY
        private set

    var shiftState: ShiftState = ShiftState.OFF
        private set

    private var lastShiftTapMs: Long = 0L

    fun updateConfig(newConfig: KeyboardLayoutConfig) {
        config = newConfig
    }

    fun onStartInput(newProfile: InputFieldProfile, restarting: Boolean) {
        profile = newProfile
        if (!restarting) {
            mode = newProfile.defaultMode
            lastShiftTapMs = 0L
            shiftState = if (config.autoCapitalization) {
                when (newProfile.autoCapMode) {
                    AutoCapMode.CHARACTERS -> ShiftState.CAPS_LOCK
                    AutoCapMode.SENTENCES, AutoCapMode.WORDS -> ShiftState.SHIFT_ONCE
                    AutoCapMode.NONE -> ShiftState.OFF
                }
            } else {
                ShiftState.OFF
            }
        }
    }

    /**
     * Evaluates context-aware automatic capitalization using Android's [cursorCapsMode].
     * Never overrides an active [ShiftState.CAPS_LOCK] and never runs in sensitive fields.
     */
    fun evaluateAutoCap(cursorCapsMode: Int): Boolean {
        if (!config.autoCapitalization || profile.isSensitive || mode != KeyboardMode.QWERTY) {
            return false
        }
        if (shiftState == ShiftState.CAPS_LOCK) {
            return false
        }
        val desired = if (cursorCapsMode != 0) ShiftState.SHIFT_ONCE else ShiftState.OFF
        if (desired != shiftState) {
            shiftState = desired
            return true
        }
        return false
    }

    fun onShiftTap(nowMs: Long) {
        val isDoubleTap = (nowMs - lastShiftTapMs) in 1..doubleTapWindowMs
        lastShiftTapMs = nowMs

        shiftState = when (shiftState) {
            ShiftState.OFF -> ShiftState.SHIFT_ONCE
            ShiftState.SHIFT_ONCE -> if (isDoubleTap) ShiftState.CAPS_LOCK else ShiftState.OFF
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
    }

    fun onTextCommitted(text: String) {
        if (shiftState == ShiftState.SHIFT_ONCE && text.any { it.isLetter() }) {
            shiftState = ShiftState.OFF
        }
    }

    fun onSwitchMode(targetMode: KeyboardMode) {
        mode = targetMode
        if (targetMode != KeyboardMode.QWERTY && shiftState == ShiftState.SHIFT_ONCE) {
            shiftState = ShiftState.OFF
        }
    }

    fun cycleAlphaLayout() {
        config = config.copy(alphaLayout = config.alphaLayout.next())
        mode = KeyboardMode.QWERTY
    }

    fun toggleNumberRow() {
        config = config.copy(showNumberRow = !config.showNumberRow)
    }

    fun toggleOneHanded() {
        val next = if (config.oneHandedMode == OneHandedMode.OFF) {
            OneHandedMode.RIGHT
        } else {
            OneHandedMode.OFF
        }
        config = config.copy(
            oneHandedMode = next,
            floatingMode = if (next != OneHandedMode.OFF) false else config.floatingMode,
        )
    }

    fun switchOneHandedSide() {
        val next = when (config.oneHandedMode) {
            OneHandedMode.LEFT -> OneHandedMode.RIGHT
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.OFF -> OneHandedMode.RIGHT
        }
        config = config.copy(oneHandedMode = next, floatingMode = false)
    }

    fun toggleFloating() {
        val nextFloating = !config.floatingMode
        config = config.copy(
            floatingMode = nextFloating,
            oneHandedMode = if (nextFloating) OneHandedMode.OFF else config.oneHandedMode,
        )
    }

    fun updateFloatingPosition(offsetXFraction: Float, offsetYDp: Int) {
        config = config.copy(
            floatingPosition = FloatingPosition(
                offsetXFraction = offsetXFraction.coerceIn(0f, 1f),
                offsetYDp = offsetYDp.coerceIn(0, 240),
            ),
        )
    }

    fun reset() {
        shiftState = ShiftState.OFF
        mode = profile.defaultMode
        lastShiftTapMs = 0L
    }
}
