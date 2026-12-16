package com.nox.keyboard.themes

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

sealed interface ThemeImportResult {
    data class Success(val theme: NoxThemeSpec) : ThemeImportResult
    data class Invalid(val reason: String) : ThemeImportResult
}

/**
 * Manages built-in & user themes, system dark/light synchronization,
 * save/apply, duplicate/edit, delete, and validated JSON import/export.
 */
class ThemeStudioRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val themes = LinkedHashMap<String, NoxThemeSpec>()
    var syncMode: ThemeSyncMode = ThemeSyncMode.SYSTEM
        private set
    var activeCustomThemeId: String = BUILTIN_DARK_ID
        private set

    init {
        builtInThemes().forEach { themes[it.id] = it }
    }

    fun allThemes(): List<NoxThemeSpec> = themes.values.toList()

    fun getTheme(id: String): NoxThemeSpec? = themes[id]

    fun resolveActiveTheme(systemIsDark: Boolean): NoxThemeSpec = when (syncMode) {
        ThemeSyncMode.SYSTEM -> if (systemIsDark) themes.getValue(BUILTIN_DARK_ID) else themes.getValue(BUILTIN_LIGHT_ID)
        ThemeSyncMode.LIGHT -> themes.getValue(BUILTIN_LIGHT_ID)
        ThemeSyncMode.DARK -> themes.getValue(BUILTIN_DARK_ID)
        ThemeSyncMode.CUSTOM -> themes[activeCustomThemeId] ?: if (systemIsDark) {
            themes.getValue(BUILTIN_DARK_ID)
        } else {
            themes.getValue(BUILTIN_LIGHT_ID)
        }
    }

    fun setSyncMode(mode: ThemeSyncMode) {
        syncMode = mode
    }

    fun applyTheme(id: String): Boolean {
        if (!themes.containsKey(id)) return false
        activeCustomThemeId = id
        syncMode = ThemeSyncMode.CUSTOM
        return true
    }

    fun saveTheme(spec: NoxThemeSpec): NoxThemeSpec {
        val sanitized = sanitize(spec)
        themes[sanitized.id] = sanitized
        return sanitized
    }

    fun duplicateTheme(sourceId: String, newName: String): NoxThemeSpec? {
        val source = themes[sourceId] ?: return null
        val copy = source.copy(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = newName.trim().ifEmpty { "${source.name} Copy" },
            isBuiltIn = false,
        )
        themes[copy.id] = copy
        return copy
    }

    fun deleteTheme(id: String): Boolean {
        val target = themes[id] ?: return false
        if (target.isBuiltIn) return false
        themes.remove(id)
        if (activeCustomThemeId == id) {
            syncMode = ThemeSyncMode.SYSTEM
        }
        return true
    }

    fun exportThemeJson(id: String): String? {
        val theme = themes[id] ?: return null
        return json.encodeToString(theme)
    }

    fun importThemeJson(rawJson: String): ThemeImportResult {
        if (rawJson.isBlank() || rawJson.length > MAX_IMPORT_BYTES) {
            return ThemeImportResult.Invalid("Theme payload is empty or exceeds size limit.")
        }
        val parsed = runCatching { json.decodeFromString<NoxThemeSpec>(rawJson) }
            .getOrElse { return ThemeImportResult.Invalid("Malformed theme JSON.") }

        if (parsed.schemaVersion != NoxThemeSpec.CURRENT_SCHEMA_VERSION) {
            return ThemeImportResult.Invalid("Unsupported theme schema version: ${parsed.schemaVersion}.")
        }
        if (parsed.name.isBlank()) {
            return ThemeImportResult.Invalid("Theme name must not be blank.")
        }

        val imported = sanitize(
            parsed.copy(
                id = if (parsed.id.isBlank() || themes[parsed.id]?.isBuiltIn == true) {
                    "imported_${UUID.randomUUID().toString().take(8)}"
                } else {
                    parsed.id
                },
                isBuiltIn = false,
            ),
        )
        themes[imported.id] = imported
        return ThemeImportResult.Success(imported)
    }

    private fun sanitize(spec: NoxThemeSpec): NoxThemeSpec = spec.copy(
        name = spec.name.trim().take(48).ifEmpty { "Custom Theme" },
        keyBorderWidthDp = spec.safeBorderWidthDp,
        keyOpacity = spec.safeKeyOpacity,
        keyboardBackgroundOpacity = spec.safeBgOpacity,
        keyboardHeightScale = spec.safeHeightScale,
        keyHorizontalGapDp = spec.keyHorizontalGapDp.coerceIn(1, 8),
        keyVerticalGapDp = spec.keyVerticalGapDp.coerceIn(2, 12),
        keyLabelScale = spec.safeLabelScale,
    )

    companion object {
        const val BUILTIN_LIGHT_ID = "nox_light"
        const val BUILTIN_DARK_ID = "nox_dark"
        const val BUILTIN_AMOLED_ID = "nox_amoled"
        const val BUILTIN_SLATE_ID = "nox_slate"
        private const val MAX_IMPORT_BYTES = 32_768

        fun builtInThemes(): List<NoxThemeSpec> = listOf(
            NoxThemeSpec(
                id = BUILTIN_LIGHT_ID,
                name = "Nox Light",
                isDark = false,
                isBuiltIn = true,
                backgroundArgb = NoxDesignTokens.Light.backgroundArgb,
                surfaceArgb = NoxDesignTokens.Light.surfaceArgb,
                surfaceElevatedArgb = NoxDesignTokens.Light.surfaceElevatedArgb,
                keyPrimaryArgb = NoxDesignTokens.Light.keyPrimaryArgb,
                keySecondaryArgb = NoxDesignTokens.Light.keySecondaryArgb,
                accentArgb = NoxDesignTokens.Light.accentArgb,
                textPrimaryArgb = NoxDesignTokens.Light.textPrimaryArgb,
                textSecondaryArgb = NoxDesignTokens.Light.textSecondaryArgb,
                borderSubtleArgb = NoxDesignTokens.Light.borderSubtleArgb,
            ),
            NoxThemeSpec(
                id = BUILTIN_DARK_ID,
                name = "Nox Dark",
                isDark = true,
                isBuiltIn = true,
                backgroundArgb = NoxDesignTokens.Dark.backgroundArgb,
                surfaceArgb = NoxDesignTokens.Dark.surfaceArgb,
                surfaceElevatedArgb = NoxDesignTokens.Dark.surfaceElevatedArgb,
                keyPrimaryArgb = NoxDesignTokens.Dark.keyPrimaryArgb,
                keySecondaryArgb = NoxDesignTokens.Dark.keySecondaryArgb,
                accentArgb = NoxDesignTokens.Dark.accentArgb,
                textPrimaryArgb = NoxDesignTokens.Dark.textPrimaryArgb,
                textSecondaryArgb = NoxDesignTokens.Dark.textSecondaryArgb,
                borderSubtleArgb = NoxDesignTokens.Dark.borderSubtleArgb,
            ),
            NoxThemeSpec(
                id = BUILTIN_AMOLED_ID,
                name = "Nox AMOLED",
                isDark = true,
                isBuiltIn = true,
                backgroundArgb = 0xFF000000L,
                surfaceArgb = 0xFF0A0A0AL,
                surfaceElevatedArgb = 0xFF171717L,
                keyPrimaryArgb = 0xFF121212L,
                keySecondaryArgb = 0xFF0B0B0BL,
                accentArgb = 0xFF38BDF8L,
                textPrimaryArgb = 0xFFFFFFFFL,
                textSecondaryArgb = 0xFFA1A1AAL,
                borderSubtleArgb = 0xFF262626L,
            ),
            NoxThemeSpec(
                id = BUILTIN_SLATE_ID,
                name = "Nord Slate",
                isDark = true,
                isBuiltIn = true,
                backgroundArgb = 0xFF1E2430L,
                surfaceArgb = 0xFF272F3EL,
                surfaceElevatedArgb = 0xFF333D50L,
                keyPrimaryArgb = 0xFF2E3748L,
                keySecondaryArgb = 0xFF242C3BL,
                accentArgb = 0xFF81A1C1L,
                textPrimaryArgb = 0xFFECEFF4L,
                textSecondaryArgb = 0xFFD8DEE9L,
                borderSubtleArgb = 0xFF3B465CL,
            ),
        )
    }
}
