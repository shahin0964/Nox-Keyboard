package com.nox.keyboard.themes

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@Serializable
enum class ThemeSyncMode {
    SYSTEM,
    LIGHT,
    DARK,
    CUSTOM,
}

@Serializable
enum class KeyShape(val cornerRadiusDp: Float) {
    SHARP(2f),
    SOFT_SQUARE(6f),
    ROUNDED(10f),
    PILL(22f),
}

@Serializable
enum class NoxFontFamily {
    SYSTEM_SANS,
    SYSTEM_SERIF,
    SYSTEM_MONOSPACE,
}

@Serializable
enum class KeyPressAnimation {
    NONE,
    SUBTLE_FADE,
    SCALE_PULSE,
}

@Serializable
data class BackgroundImageSpec(
    val imagePath: String,
    val dimOverlayAlpha: Float = 0.35f,
) {
    val safeDimAlpha: Float get() = dimOverlayAlpha.coerceIn(0f, 0.85f)
}

/**
 * Complete serializable theme specification for Nox Keyboard Theme Studio (Patch 10).
 */
@Serializable
data class NoxThemeSpec(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val id: String,
    val name: String,
    val isDark: Boolean,
    val isBuiltIn: Boolean = false,
    // Colors
    val backgroundArgb: Long,
    val surfaceArgb: Long,
    val surfaceElevatedArgb: Long,
    val keyPrimaryArgb: Long,
    val keySecondaryArgb: Long,
    val accentArgb: Long,
    val textPrimaryArgb: Long,
    val textSecondaryArgb: Long,
    val borderSubtleArgb: Long,
    // Toolbar appearance
    val toolbarBackgroundArgb: Long = backgroundArgb,
    val toolbarIconArgb: Long = textSecondaryArgb,
    // Shape, borders, transparency
    val keyShape: KeyShape = KeyShape.ROUNDED,
    val showKeyBorders: Boolean = true,
    val keyBorderWidthDp: Float = 1f,
    val keyOpacity: Float = 1.0f,
    val keyboardBackgroundOpacity: Float = 1.0f,
    // Geometry & Typography
    val keyboardHeightScale: Float = 1.0f,
    val keyHorizontalGapDp: Int = 3,
    val keyVerticalGapDp: Int = 6,
    val fontFamily: NoxFontFamily = NoxFontFamily.SYSTEM_SANS,
    val keyLabelScale: Float = 1.0f,
    val keyPressAnimation: KeyPressAnimation = KeyPressAnimation.SUBTLE_FADE,
    // Optional background image
    val backgroundImage: BackgroundImageSpec? = null,
) {
    val safeKeyOpacity: Float get() = keyOpacity.coerceIn(0.25f, 1.0f)
    val safeBgOpacity: Float get() = keyboardBackgroundOpacity.coerceIn(0.35f, 1.0f)
    val safeBorderWidthDp: Float get() = keyBorderWidthDp.coerceIn(0f, 3f)
    val safeHeightScale: Float get() = keyboardHeightScale.coerceIn(0.85f, 1.25f)
    val safeLabelScale: Float get() = keyLabelScale.coerceIn(0.85f, 1.30f)

    fun toPalette(): NoxThemePalette = NoxThemePalette(
        id = id,
        isDark = isDark,
        backgroundArgb = backgroundArgb,
        surfaceArgb = surfaceArgb,
        surfaceElevatedArgb = surfaceElevatedArgb,
        keyPrimaryArgb = keyPrimaryArgb,
        keySecondaryArgb = keySecondaryArgb,
        accentArgb = accentArgb,
        textPrimaryArgb = textPrimaryArgb,
        textSecondaryArgb = textSecondaryArgb,
        borderSubtleArgb = borderSubtleArgb,
    )

    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 1
    }
}

/**
 * WCAG 2.1 color contrast calculator ensuring readable key labels across custom themes.
 */
object ContrastValidator {

    fun contrastRatio(foregroundArgb: Long, backgroundArgb: Long): Double {
        val l1 = relativeLuminance(foregroundArgb)
        val l2 = relativeLuminance(backgroundArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun meetsMinimumReadability(spec: NoxThemeSpec): Boolean =
        contrastRatio(spec.textPrimaryArgb, spec.keyPrimaryArgb) >= 4.5

    private fun relativeLuminance(argb: Long): Double {
        val r = linearize(((argb shr 16) and 0xFF) / 255.0)
        val g = linearize(((argb shr 8) and 0xFF) / 255.0)
        val b = linearize((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}
