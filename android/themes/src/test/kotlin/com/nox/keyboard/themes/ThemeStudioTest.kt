package com.nox.keyboard.themes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeStudioTest {

    @Test
    fun `built-in themes meet WCAG AA contrast and sync with system light and dark mode`() {
        val repo = ThemeStudioRepository()
        repo.allThemes().forEach { theme ->
            assertTrue(
                "Theme ${theme.name} must meet >= 4.5 contrast ratio",
                ContrastValidator.meetsMinimumReadability(theme),
            )
        }

        repo.setSyncMode(ThemeSyncMode.SYSTEM)
        assertFalse(repo.resolveActiveTheme(systemIsDark = false).isDark)
        assertTrue(repo.resolveActiveTheme(systemIsDark = true).isDark)

        repo.setSyncMode(ThemeSyncMode.LIGHT)
        assertFalse(repo.resolveActiveTheme(systemIsDark = true).isDark)

        repo.setSyncMode(ThemeSyncMode.DARK)
        assertTrue(repo.resolveActiveTheme(systemIsDark = false).isDark)
    }

    @Test
    fun `supports save, apply, duplicate, edit, delete, and protects built-in themes`() {
        val repo = ThemeStudioRepository()
        assertFalse(repo.deleteTheme(ThemeStudioRepository.BUILTIN_DARK_ID))

        val copy = repo.duplicateTheme(ThemeStudioRepository.BUILTIN_DARK_ID, "Midnight Custom")
        assertNotNull(copy)
        assertFalse(copy!!.isBuiltIn)

        val edited = repo.saveTheme(
            copy.copy(
                keyShape = KeyShape.PILL,
                showKeyBorders = false,
                keyOpacity = 0.85f,
                fontFamily = NoxFontFamily.SYSTEM_MONOSPACE,
                keyLabelScale = 1.15f,
                keyPressAnimation = KeyPressAnimation.SCALE_PULSE,
            ),
        )
        assertTrue(repo.applyTheme(edited.id))
        assertEquals(edited.id, repo.resolveActiveTheme(systemIsDark = false).id)
        assertEquals(KeyShape.PILL, repo.resolveActiveTheme(systemIsDark = false).keyShape)

        assertTrue(repo.deleteTheme(edited.id))
        assertEquals(ThemeSyncMode.SYSTEM, repo.syncMode)
    }

    @Test
    fun `validates JSON export and import round-trip and rejects malformed payloads`() {
        val repo = ThemeStudioRepository()
        val exported = repo.exportThemeJson(ThemeStudioRepository.BUILTIN_SLATE_ID)
        assertNotNull(exported)

        val imported = repo.importThemeJson(exported!!)
        assertTrue(imported is ThemeImportResult.Success)
        val success = imported as ThemeImportResult.Success
        assertFalse(success.theme.isBuiltIn)
        assertEquals("Nord Slate", success.theme.name)

        assertTrue(repo.importThemeJson("not valid json") is ThemeImportResult.Invalid)
        assertTrue(repo.importThemeJson("") is ThemeImportResult.Invalid)
    }

    @Test
    fun `downsamples oversized camera images to keep IME memory bounded`() {
        // 4000x3000 camera photo -> inSampleSize must be >= 2
        val sample4k = SafeBackgroundImageLoader.calculateInSampleSize(4000, 3000)
        assertTrue(sample4k >= 2)

        // Small image -> inSampleSize == 1
        assertEquals(1, SafeBackgroundImageLoader.calculateInSampleSize(800, 480))
    }
}
