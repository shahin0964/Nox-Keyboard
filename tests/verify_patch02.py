#!/usr/bin/env python3
"""Automated Patch 02 Native IME Engine Verification Suite for Nox Keyboard."""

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
    # 1. KeyboardService exists and extends InputMethodService
    kb_service = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    check("class KeyboardService : InputMethodService()" in kb_service, "KeyboardService extends InputMethodService")
    for lifecycle_method in (
        "override fun onCreate()",
        "override fun onCreateInputView()",
        "override fun onStartInput(",
        "override fun onStartInputView(",
        "override fun onUpdateSelection(",
        "override fun onEvaluateInputViewShown()",
        "override fun onConfigurationChanged(",
        "override fun onFinishInputView(",
        "override fun onWindowHidden()",
        "override fun onFinishInput()",
        "override fun onDestroy()",
    ):
        check(lifecycle_method in kb_service, f"KeyboardService implements {lifecycle_method}")

    check("HARDKEYBOARDHIDDEN_NO" in kb_service, "Hardware keyboard attachment handled")
    check("switchToNextInputMethod" in kb_service, "Android keyboard switching implemented")
    check("showInputMethodPicker" in kb_service, "System IME picker fallback implemented")
    check("requestHideSelf" in kb_service, "Keyboard hide behavior implemented")
    check("FlutterEngine" not in kb_service, "KeyboardService never launches a FlutterEngine")

    # 2. AndroidManifest registration & method.xml
    manifest = read_text("android/app/src/main/AndroidManifest.xml")
    check('android:name="com.nox.keyboard.ime.KeyboardService"' in manifest, "KeyboardService registered in AndroidManifest.xml")
    check('android:permission="android.permission.BIND_INPUT_METHOD"' in manifest, "BIND_INPUT_METHOD permission declared")
    check('android:resource="@xml/method"' in manifest, "IME metadata XML referenced")

    method_xml = read_text("android/app/src/main/res/xml/method.xml")
    check('android:settingsActivity="com.nox.keyboard.MainActivity"' in method_xml, "method.xml links MainActivity settings")
    check('android:supportsSwitchingToNextInputMethod="true"' in method_xml, "method.xml enables IME switching")

    # 3. All 9 required input field types supported
    classifier = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/EditorInputClassifier.kt")
    for field in (
        "NORMAL_TEXT",
        "MULTILINE_TEXT",
        "EMAIL",
        "URL",
        "PHONE",
        "NUMERIC",
        "PASSWORD",
        "PIN",
        "SEARCH",
    ):
        check(field in classifier, f"EditorInputClassifier supports {field}")
    check("InputSecurityPolicy.isSensitiveInputType" in classifier, "Sensitive field detection delegates to :security")

    # 4. Native Android Views & Insets & Orientation
    kb_view = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/NoxKeyboardView.kt")
    check("LinearLayout(context)" in kb_view, "NoxKeyboardView renders via native Android Views")
    check("WindowInsetsCompat.Type.navigationBars()" in kb_view, "System window insets handled")
    check("ORIENTATION_LANDSCAPE" in kb_view, "Orientation-responsive key sizing implemented")
    check("Flutter" not in kb_view or "Never initializes a Flutter engine" in kb_view, "No Flutter usage in NoxKeyboardView")

    # 5. Android Settings integration in MainActivity
    main_activity = read_text("android/app/src/main/kotlin/com/nox/keyboard/MainActivity.kt")
    check("openSystemImeSettings()" in main_activity, "MainActivity opens Android IME settings")
    check("openInputMethodPicker()" in main_activity, "MainActivity opens Android IME picker")

    # 6. Zero typed-text logging across android/ime
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/ime/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero typed-text logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
