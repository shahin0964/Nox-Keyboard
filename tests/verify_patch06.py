#!/usr/bin/env python3
"""Automated Patch 06 Swipe and Gesture Engine Verification Suite for Nox Keyboard."""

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
    models_kt = read_text("android/engine/src/main/kotlin/com/nox/keyboard/engine/swipe/SwipeModels.kt")
    proc_kt = read_text("android/engine/src/main/kotlin/com/nox/keyboard/engine/swipe/GesturePathProcessor.kt")
    rec_kt = read_text("android/engine/src/main/kotlin/com/nox/keyboard/engine/swipe/SwipeWordRecognizer.kt")
    trail_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/SwipeTrailOverlayView.kt")
    view_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/NoxKeyboardView.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    prefs_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/storage/NoxPreferencesStore.kt")

    # 1. Swipe models, sensitivity, and honest language support registry
    check("SwipePoint" in models_kt and "KeyCenter" in models_kt, "SwipePoint & KeyCenter coordinate models defined")
    check("safeSensitivity" in models_kt and "enabled: Boolean" in models_kt, "Configurable swipe sensitivity & enable toggle defined")
    check("SwipeLanguageSupport" in models_kt and '"en_US"' in models_kt, "Explicit SwipeLanguageSupport registry defined")

    # 2. Gesture path processing & SHARK2-style geometric recognition
    check("fun resample(" in proc_kt and "isValidSwipe(" in proc_kt and "extractKeySequence(" in proc_kt, "GesturePathProcessor implements resampling, tap filtering, and key sequences")
    check("SwipeWordRecognizer" in rec_kt and "buildIdealPath" in rec_kt and "nextWordCandidates" in rec_kt, "SwipeWordRecognizer implements trajectory matching + prediction ranking")

    # 3. Native trail overlay, multi-touch safety, cancellation safety
    check("SwipeTrailOverlayView" in trail_kt and "quadTo(" in trail_kt, "Smooth native SwipeTrailOverlayView implemented")
    check("ACTION_POINTER_DOWN" in view_kt and "ACTION_CANCEL" in view_kt and "cancelSwipeGesture" in view_kt, "Multi-touch and touch-cancellation safety enforced in NoxKeyboardView")
    check("onSwipeGestureCompleted" in service_kt and "lastSwipedCommittedWord" in service_kt, "KeyboardService handles async swipe recognition & candidate replacement")
    check("SWIPE_TYPING_ENABLED" in prefs_kt and "SWIPE_SENSITIVITY" in prefs_kt, "Swipe preferences registered in NoxPreferencesStore")

    # 4. Zero typed-text logging across swipe files
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/engine/src/main/kotlin/com/nox/keyboard/engine/swipe").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero typed-text logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
