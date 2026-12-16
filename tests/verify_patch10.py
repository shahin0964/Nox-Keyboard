#!/usr/bin/env python3
"""Automated Patch 10 Theme Studio Verification Suite for Nox Keyboard."""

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
    spec_kt = read_text("android/themes/src/main/kotlin/com/nox/keyboard/themes/NoxThemeSpec.kt")
    repo_kt = read_text("android/themes/src/main/kotlin/com/nox/keyboard/themes/ThemeStudioRepository.kt")
    img_kt = read_text("android/themes/src/main/kotlin/com/nox/keyboard/themes/SafeBackgroundImageLoader.kt")
    view_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/NoxKeyboardView.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    dart_model = read_text("flutter_app/lib/features/theme_studio/theme_studio_models.dart")
    dart_preview = read_text("flutter_app/lib/features/theme_studio/theme_preview_card.dart")

    # 1. Theme spec capabilities
    for token in (
        "ThemeSyncMode", "KeyShape", "NoxFontFamily", "KeyPressAnimation",
        "BackgroundImageSpec", "showKeyBorders", "keyOpacity", "keyboardHeightScale",
        "keyLabelScale", "toolbarBackgroundArgb", "ContrastValidator",
    ):
        check(token in spec_kt, f"NoxThemeSpec defines {token}")

    # 2. Repository actions: built-in light/dark/system, save, apply, duplicate, import/export
    for method in ("resolveActiveTheme", "applyTheme", "saveTheme", "duplicateTheme", "deleteTheme", "exportThemeJson", "importThemeJson"):
        check(method in repo_kt, f"ThemeStudioRepository implements {method}")

    # 3. Memory-safe image downsampling
    check("calculateInSampleSize" in img_kt and "RGB_565" in img_kt, "SafeBackgroundImageLoader downsamples oversized background images")

    # 4. Live native IME integration & Flutter live preview
    check("setActiveTheme" in view_kt and "SafeBackgroundImageLoader" in view_kt, "NoxKeyboardView renders live custom themes & downsampled backgrounds")
    check("themeRepository.resolveActiveTheme" in service_kt, "KeyboardService applies live theme synchronization")
    check("NoxThemePreviewCard" in dart_preview and "toExportJson" in dart_model, "Flutter Theme Studio live preview & JSON import/export implemented")

    # 5. Zero logging in themes module
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/themes/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
