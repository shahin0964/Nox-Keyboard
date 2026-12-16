package com.nox.keyboard.themes

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoxThemeTokensTest {

    @Test
    fun `light and dark palettes are distinct and properly flagged`() {
        assertFalse(NoxDesignTokens.Light.isDark)
        assertTrue(NoxDesignTokens.Dark.isDark)
        assertNotEquals(
            NoxDesignTokens.Light.backgroundArgb,
            NoxDesignTokens.Dark.backgroundArgb,
        )
    }
}
