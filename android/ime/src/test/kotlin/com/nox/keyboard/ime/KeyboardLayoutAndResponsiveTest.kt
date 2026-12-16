package com.nox.keyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutAndResponsiveTest {

    private val defaultProfile = EditorInputClassifier.classifyRaw(
        inputType = InputType.TYPE_CLASS_TEXT,
        imeOptions = EditorInfo.IME_ACTION_DONE,
    )

    @Test
    fun `builds distinct qwerty, azerty, qwertz, and alphabet layouts`() {
        val qwertyRow1 = KeyboardLayoutBuilder.buildRows(
            KeyboardMode.QWERTY,
            ShiftState.OFF,
            defaultProfile,
            KeyboardLayoutConfig(alphaLayout = AlphaLayoutType.QWERTY),
        )[0].map { it.label }
        assertEquals(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"), qwertyRow1)

        val azertyRow1 = KeyboardLayoutBuilder.buildRows(
            KeyboardMode.QWERTY,
            ShiftState.OFF,
            defaultProfile,
            KeyboardLayoutConfig(alphaLayout = AlphaLayoutType.AZERTY),
        )[0].map { it.label }
        assertEquals(listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"), azertyRow1)

        val qwertzRow1 = KeyboardLayoutBuilder.buildRows(
            KeyboardMode.QWERTY,
            ShiftState.OFF,
            defaultProfile,
            KeyboardLayoutConfig(alphaLayout = AlphaLayoutType.QWERTZ),
        )[0].map { it.label }
        assertEquals(listOf("q", "w", "e", "r", "t", "z", "u", "i", "o", "p"), qwertzRow1)

        val abcRow1 = KeyboardLayoutBuilder.buildRows(
            KeyboardMode.QWERTY,
            ShiftState.OFF,
            defaultProfile,
            KeyboardLayoutConfig(alphaLayout = AlphaLayoutType.ALPHABET),
        )[0].map { it.label }
        assertEquals(listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"), abcRow1)
    }

    @Test
    fun `adds dedicated number row when enabled and provides long-press alternatives`() {
        val withNumRow = KeyboardLayoutBuilder.buildRows(
            KeyboardMode.QWERTY,
            ShiftState.OFF,
            defaultProfile,
            KeyboardLayoutConfig(showNumberRow = true),
        )
        assertEquals(5, withNumRow.size)
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), withNumRow[0].map { it.label })

        val aAlternatives = AlternativeCharacters.forKey("a", uppercase = false)
        assertTrue(aAlternatives.contains("á"))
        val upperAAlternatives = AlternativeCharacters.forKey("a", uppercase = true)
        assertTrue(upperAAlternatives.contains("Á"))
    }

    @Test
    fun `supports one-handed, floating mode, and automatic capitalization safely`() {
        val controller = KeyboardStateController()
        controller.onStartInput(defaultProfile, restarting = false)

        // Auto-cap turns SHIFT_ONCE on when cursorCapsMode != 0
        assertTrue(controller.evaluateAutoCap(InputType.TYPE_TEXT_FLAG_CAP_SENTENCES))
        assertEquals(ShiftState.SHIFT_ONCE, controller.shiftState)

        // One-handed mode toggles and switches sides cleanly
        controller.toggleOneHanded()
        assertEquals(OneHandedMode.RIGHT, controller.config.oneHandedMode)
        controller.switchOneHandedSide()
        assertEquals(OneHandedMode.LEFT, controller.config.oneHandedMode)

        // Floating mode disables one-handed mode and clamps coordinates
        controller.toggleFloating()
        assertTrue(controller.config.floatingMode)
        assertEquals(OneHandedMode.OFF, controller.config.oneHandedMode)
        controller.updateFloatingPosition(1.8f, 999)
        assertEquals(1.0f, controller.config.floatingPosition.clampedXFraction)
        assertEquals(240, controller.config.floatingPosition.clampedYDp)

        // Sensitive fields never trigger auto-capitalization
        val passwordProfile = EditorInputClassifier.classifyRaw(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            imeOptions = EditorInfo.IME_ACTION_DONE,
        )
        controller.onStartInput(passwordProfile, restarting = false)
        assertFalse(controller.evaluateAutoCap(InputType.TYPE_TEXT_FLAG_CAP_SENTENCES))
    }

    @Test
    fun `responsive calculator scales across compact, standard, landscape, and tablet screens`() {
        val baseConfig = KeyboardLayoutConfig()

        val standardPortrait = ResponsiveLayoutCalculator.calculate(
            screenWidthPx = 1080,
            density = 3.0f,
            isLandscape = false,
            config = baseConfig,
        )
        val landscape = ResponsiveLayoutCalculator.calculate(
            screenWidthPx = 2400,
            density = 3.0f,
            isLandscape = true,
            config = baseConfig,
        )
        val oneHanded = ResponsiveLayoutCalculator.calculate(
            screenWidthPx = 1080,
            density = 3.0f,
            isLandscape = false,
            config = baseConfig.copy(oneHandedMode = OneHandedMode.RIGHT),
        )
        val tablet = ResponsiveLayoutCalculator.calculate(
            screenWidthPx = 1600,
            density = 2.0f,
            isLandscape = false,
            config = baseConfig,
        )

        assertTrue(landscape.keyHeightPx < standardPortrait.keyHeightPx)
        assertTrue(oneHanded.keyboardWidthPx < standardPortrait.keyboardWidthPx)
        assertTrue(tablet.keyboardWidthPx <= (760 * 2.0f).toInt())
    }
}
