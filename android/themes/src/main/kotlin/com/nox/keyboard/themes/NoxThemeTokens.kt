package com.nox.keyboard.themes

/**
 * Minimal premium visual design tokens for native Android Views.
 * Synchronized 1:1 with `flutter_app/lib/design_system/nox_colors.dart`.
 */
data class NoxThemePalette(
    val id: String,
    val isDark: Boolean,
    val backgroundArgb: Long,
    val surfaceArgb: Long,
    val surfaceElevatedArgb: Long,
    val keyPrimaryArgb: Long,
    val keySecondaryArgb: Long,
    val accentArgb: Long,
    val textPrimaryArgb: Long,
    val textSecondaryArgb: Long,
    val borderSubtleArgb: Long,
)

object NoxDesignTokens {
    val Light = NoxThemePalette(
        id = "nox_light",
        isDark = false,
        backgroundArgb = 0xFFF5F6F8L,
        surfaceArgb = 0xFFFFFFFFL,
        surfaceElevatedArgb = 0xFFECEEF2L,
        keyPrimaryArgb = 0xFFFFFFFFL,
        keySecondaryArgb = 0xFFE3E7EEL,
        accentArgb = 0xFF2563EBL,
        textPrimaryArgb = 0xFF0F172AL,
        textSecondaryArgb = 0xFF475569L,
        borderSubtleArgb = 0xFFDCE1EBL,
    )

    val Dark = NoxThemePalette(
        id = "nox_dark",
        isDark = true,
        backgroundArgb = 0xFF0B0E14L,
        surfaceArgb = 0xFF131822L,
        surfaceElevatedArgb = 0xFF1C2331L,
        keyPrimaryArgb = 0xFF1E2636L,
        keySecondaryArgb = 0xFF151B26L,
        accentArgb = 0xFF60A5FAL,
        textPrimaryArgb = 0xFFF8FAFCL,
        textSecondaryArgb = 0xFF94A3B8L,
        borderSubtleArgb = 0xFF263042L,
    )
}
