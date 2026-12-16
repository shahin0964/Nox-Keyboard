package com.nox.keyboard.ime

import com.nox.keyboard.engine.swipe.SwipeConfig
import kotlin.math.roundToInt

enum class AlphaLayoutType(val displayLabel: String) {
    QWERTY("QWERTY"),
    AZERTY("AZERTY"),
    QWERTZ("QWERTZ"),
    ALPHABET("ABC");

    fun next(): AlphaLayoutType {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

enum class OneHandedMode {
    OFF,
    LEFT,
    RIGHT,
}

enum class ToolbarItem(val label: String, val contentDescription: String) {
    LAYOUT_SWITCH("Layout", "Cycle keyboard layout"),
    NUMBER_ROW("123", "Toggle number row"),
    EMOJI("😀", "Emoji and media"),
    CLIPBOARD("📋", "Clipboard and text tools"),
    VOICE("🎤", "Voice typing"),
    AI("✦", "AI writing assistant"),
    CURSOR_LEFT("◀", "Move cursor left"),
    CURSOR_RIGHT("▶", "Move cursor right"),
    ONE_HANDED("◧", "Toggle one-handed mode"),
    FLOATING("❏", "Toggle floating keyboard"),
    HIDE_KEYBOARD("⌄", "Hide keyboard"),
}

data class FloatingPosition(
    val offsetXFraction: Float = 0.5f,
    val offsetYDp: Int = 24,
) {
    val clampedXFraction: Float get() = offsetXFraction.coerceIn(0f, 1f)
    val clampedYDp: Int get() = offsetYDp.coerceIn(0, 240)
}

/**
 * Centralized layout and interaction configuration for Patch 03.
 */
data class KeyboardLayoutConfig(
    val alphaLayout: AlphaLayoutType = AlphaLayoutType.QWERTY,
    val showNumberRow: Boolean = false,
    val autoCapitalization: Boolean = true,
    val keyHeightDp: Int = 48,
    val keyHorizontalGapDp: Int = 3,
    val keyVerticalGapDp: Int = 6,
    val keyboardHeightScale: Float = 1.0f,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val floatingMode: Boolean = false,
    val floatingPosition: FloatingPosition = FloatingPosition(),
    val soundEnabled: Boolean = false,
    val soundVolume: Float = 0.5f,
    val hapticEnabled: Boolean = true,
    val hapticDurationMs: Int = 18,
    val toolbarItems: List<ToolbarItem> = defaultToolbarItems(),
    val swipeConfig: SwipeConfig = SwipeConfig(),
) {
    val safeKeyHeightDp: Int get() = keyHeightDp.coerceIn(36, 64)
    val safeHorizontalGapDp: Int get() = keyHorizontalGapDp.coerceIn(1, 8)
    val safeVerticalGapDp: Int get() = keyVerticalGapDp.coerceIn(2, 12)
    val safeHeightScale: Float get() = keyboardHeightScale.coerceIn(0.85f, 1.25f)
    val safeSoundVolume: Float get() = soundVolume.coerceIn(0f, 1f)
    val safeHapticDurationMs: Int get() = hapticDurationMs.coerceIn(5, 50)

    companion object {
        fun defaultToolbarItems(): List<ToolbarItem> = listOf(
            ToolbarItem.LAYOUT_SWITCH,
            ToolbarItem.EMOJI,
            ToolbarItem.CLIPBOARD,
            ToolbarItem.VOICE,
            ToolbarItem.AI,
            ToolbarItem.CURSOR_LEFT,
            ToolbarItem.CURSOR_RIGHT,
            ToolbarItem.ONE_HANDED,
            ToolbarItem.FLOATING,
            ToolbarItem.HIDE_KEYBOARD,
        )
    }
}

data class ResponsiveMetrics(
    val keyHeightPx: Int,
    val horizontalGapPx: Int,
    val verticalGapPx: Int,
    val keyboardWidthPx: Int,
    val letterTextSizeSp: Float,
    val labelTextSizeSp: Float,
)

/**
 * Computes responsive dimensions for phones, foldables, and tablets across orientations and densities.
 */
object ResponsiveLayoutCalculator {

    private const val TABLET_WIDTH_DP = 600f
    private const val COMPACT_WIDTH_DP = 340f
    private const val ONE_HANDED_WIDTH_RATIO = 0.82f
    private const val FLOATING_WIDTH_RATIO = 0.86f
    private const val MAX_FLOATING_WIDTH_DP = 380f
    private const val MAX_TABLET_WIDTH_DP = 760f

    fun calculate(
        screenWidthPx: Int,
        density: Float,
        isLandscape: Boolean,
        config: KeyboardLayoutConfig,
    ): ResponsiveMetrics {
        val safeDensity = density.coerceAtLeast(1f)
        val screenWidthDp = screenWidthPx / safeDensity
        val isTablet = screenWidthDp >= TABLET_WIDTH_DP
        val isCompactPhone = screenWidthDp < COMPACT_WIDTH_DP

        val orientationFactor = if (isLandscape) 0.82f else 1.0f
        val tabletHeightBoost = if (isTablet) 1.08f else 1.0f
        val effectiveKeyHeightDp = (
            config.safeKeyHeightDp *
                config.safeHeightScale *
                orientationFactor *
                tabletHeightBoost
            ).coerceIn(32f, 72f)

        val effectiveHorizontalGapDp = when {
            isCompactPhone -> (config.safeHorizontalGapDp - 1).coerceAtLeast(1)
            isTablet -> config.safeHorizontalGapDp + 1
            else -> config.safeHorizontalGapDp
        }

        val effectiveVerticalGapDp = if (isLandscape) {
            (config.safeVerticalGapDp - 2).coerceAtLeast(2)
        } else {
            config.safeVerticalGapDp
        }

        val keyboardWidthDp = when {
            config.floatingMode -> (screenWidthDp * FLOATING_WIDTH_RATIO).coerceAtMost(MAX_FLOATING_WIDTH_DP)
            config.oneHandedMode != OneHandedMode.OFF && !isLandscape -> screenWidthDp * ONE_HANDED_WIDTH_RATIO
            isTablet -> screenWidthDp.coerceAtMost(MAX_TABLET_WIDTH_DP)
            else -> screenWidthDp
        }

        val letterSp = when {
            isCompactPhone -> 17f
            isLandscape -> 17f
            isTablet -> 22f
            else -> 20f
        }

        val labelSp = when {
            isCompactPhone -> 12f
            isTablet -> 15f
            else -> 13f
        }

        return ResponsiveMetrics(
            keyHeightPx = (effectiveKeyHeightDp * safeDensity).roundToInt(),
            horizontalGapPx = (effectiveHorizontalGapDp * safeDensity).roundToInt(),
            verticalGapPx = (effectiveVerticalGapDp * safeDensity).roundToInt(),
            keyboardWidthPx = (keyboardWidthDp * safeDensity).roundToInt(),
            letterTextSizeSp = letterSp,
            labelTextSizeSp = labelSp,
        )
    }
}
