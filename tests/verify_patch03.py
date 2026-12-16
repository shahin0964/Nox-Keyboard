#!/usr/bin/env python3
"""Automated Patch 03 Layout and Interaction Verification Suite for Nox Keyboard."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

failures: list[str] = []
checks_passed = 0


def check(condition: bool, message: str) -> None:
    global checks_passed
    if condition:
        checks_passed += 1
        print(f"[PASS] {message}")
    else:
        failures.append(message)
        print(f"[FAIL] {message}")


def read_text(rel_path: str) -> str:
    return (ROOT / rel_path).read_text(encoding="utf-8")


def main() -> int:
    config_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardLayoutConfig.kt")
    layout_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardLayoutModel.kt")
    alts_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/AlternativeCharacters.kt")
    feedback_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyFeedbackController.kt")
    state_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardStateController.kt")
    view_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/NoxKeyboardView.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")

    # Tasks 1-6: Layouts
    for layout in ("QWERTY", "AZERTY", "QWERTZ", "ALPHABET"):
        check(layout in config_kt and layout in layout_kt, f"Layout supported: {layout}")
    check("SYMBOLS_PRIMARY" in layout_kt and "SYMBOLS_SECONDARY" in layout_kt, "Primary and secondary symbol layouts present")
    check("buildNumericRows" in layout_kt, "Numeric layout present")

    # Task 7: Long-press alternatives
    check("AlternativeCharacters.forKey" in layout_kt, "Long-press alternative characters wired into KeySpec")
    check("showAlternativesPopup" in view_kt and "PopupWindow" in view_kt, "Long-press popup renderer implemented")
    check('"á"' in alts_kt and '"ñ"' in alts_kt, "Accented alternative character mappings present")

    # Tasks 8-10: Shift, Caps Lock, Auto-cap, Number row
    check("CAPS_LOCK" in state_kt and "evaluateAutoCap" in state_kt, "Shift, Caps Lock, and Auto-capitalization implemented")
    check("getCursorCapsMode" in service_kt, "KeyboardService queries InputConnection.getCursorCapsMode")
    check("showNumberRow" in layout_kt and "ToggleNumberRow" in service_kt, "Configurable Number Row implemented")

    # Tasks 11-12 & 20: Key height/spacing, keyboard height, responsive sizing
    for prop in ("keyHeightDp", "keyHorizontalGapDp", "keyVerticalGapDp", "keyboardHeightScale"):
        check(prop in config_kt, f"Configurable dimension present: {prop}")
    check("ResponsiveLayoutCalculator" in config_kt and "ResponsiveLayoutCalculator" in view_kt, "Responsive layout calculator wired")

    # Tasks 13-16: Cursor controls, One-handed, Floating, Landscape
    check("CursorLeft" in service_kt and "CursorRight" in service_kt, "Cursor movement controls wired")
    check("OneHandedMode" in config_kt and "buildOneHandedContainer" in view_kt, "One-handed mode implemented")
    check("floatingMode" in config_kt and "buildFloatingContainer" in view_kt, "Floating draggable keyboard implemented")
    check("ORIENTATION_LANDSCAPE" in view_kt, "Landscape layout handling implemented")

    # Tasks 17-19: Key sound, Haptic feedback, Customizable toolbar
    check("AudioManager" in feedback_kt and "playSoundEffect" in feedback_kt, "Key sound feedback implemented")
    check("VibrationEffect" in feedback_kt and "hapticDurationMs" in config_kt, "Haptic feedback settings implemented")
    check("toolbarItems" in config_kt and "buildToolbar" in view_kt, "Customizable toolbar implemented")

    # Strict rules: Zero typed-text logging across android/ime
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/ime/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero typed-text logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
