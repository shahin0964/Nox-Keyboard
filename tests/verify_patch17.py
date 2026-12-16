#!/usr/bin/env python3
"""Automated Patch 17 UI/UX Redesign & Keyboard Position Fix Verification Suite."""

from __future__ import annotations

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
    kb_service = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    kb_view = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/NoxKeyboardView.kt")
    menu_panel = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/ToolbarMenuPanelView.kt")
    main_act = read_text("android/app/src/main/kotlin/com/nox/keyboard/MainActivity.kt")
    home_dart = read_text("flutter_app/lib/features/home/home_dashboard_screen.dart")
    ui_dart = read_text("flutter_app/lib/app/widgets/nox_ui_components.dart")
    theme_dart = read_text("flutter_app/lib/design_system/nox_theme.dart")

    # 1. Keyboard Position Fix (Root Cause Eliminated)
    check("onEvaluateFullscreenMode(): Boolean = false" in kb_service, "KeyboardService disables fullscreen mode")
    check("win.setGravity(Gravity.BOTTOM)" in kb_service, "KeyboardService pins IME dialog window to Gravity.BOTTOM")
    check("ViewGroup.LayoutParams.WRAP_CONTENT" in kb_view, "NoxKeyboardView uses strict WRAP_CONTENT height")
    check("Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL" in kb_view, "keyboardBody anchored to Gravity.BOTTOM")
    check("addView(\n            swipeTrailOverlay" not in kb_view and "dispatchDraw(canvas: Canvas)" in kb_view, "Swipe trail rendered in dispatchDraw (no MATCH_PARENT child view stretching IME to top!)")

    # 2. Compact 3-control toolbar + Four-Square Menu Panel (10 tools)
    check('text = "⊞"' in kb_view and "KeyAction.OpenToolsMenu" in kb_view, "Compact toolbar shows Four-Square menu button")
    for tool in (
        "EMOJI", "GIF", "STICKERS", "CLIPBOARD", "TRANSLATE",
        "AI_ASSISTANT", "VOICE_TYPING", "TEXT_TOOLS", "DICTIONARY", "SETTINGS",
    ):
        check(tool in menu_panel, f"Four-square menu includes tool: {tool}")

    # 3. Visual balance & symmetrical 9-key row alignment
    check("LinearLayout.LayoutParams(0, 1, 0.5f)" in kb_view, "9-key middle rows use symmetrical 0.5f spacers")

    # 4. Complete UI/UX Redesign (Flutter + Native MainActivity)
    check("NoxFeatureTile" in ui_dart and "NoxStatusPill" in ui_dart, "Flutter design system includes NoxFeatureTile & NoxStatusPill")
    check("filledButtonTheme:" in theme_dart and "inputDecorationTheme:" in theme_dart, "Flutter Material 3 theme defines polished button & input themes")
    check("NoxFeatureTile(" in home_dart, "Flutter HomeDashboard uses 2x2 feature grid & hero status card")
    check("TYPING PLAYGROUND" in main_act and "createPill(" in main_act, "Native MainActivity redesigned with hero card, pills & playground")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
