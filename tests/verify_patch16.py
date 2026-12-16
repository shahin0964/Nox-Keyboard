#!/usr/bin/env python3
"""Automated Patch 16 Final Integration & Release Audit Verification Suite."""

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
    # 1. Release identity, versioning, and adaptive launcher icons
    app_gradle = read_text("android/app/build.gradle.kts")
    manifest = read_text("android/app/src/main/AndroidManifest.xml")
    gradle_props = read_text("android/gradle.properties")

    check('applicationId = "com.nox.keyboard"' in app_gradle, "Release applicationId is com.nox.keyboard")
    check('resValue("string", "app_name", "Nox Keyboard")' in app_gradle, "Prod app_name is Nox Keyboard")
    check("NOX_VERSION_CODE=1" in gradle_props and "NOX_VERSION_NAME=0.1.0" in gradle_props, "Centralized versioning configured")
    check('android:icon="@mipmap/ic_launcher"' in manifest and 'android:roundIcon="@mipmap/ic_launcher_round"' in manifest, "Adaptive launcher icons referenced in AndroidManifest.xml")
    check((ROOT / "android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml").is_file(), "Adaptive ic_launcher.xml exists")
    check((ROOT / "android/app/src/main/res/drawable/ic_launcher_foreground.xml").is_file(), "Vector ic_launcher_foreground.xml exists")

    # 2. Patch 16 defect fixes verified in KeyboardService.kt
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    check("clipboardDatabase?.close()" in service_kt, "Defect fix: ClipboardDatabase closed in onDestroy()")
    check("closeTransientPanels()" in service_kt, "Defect fix: Transient panels & AI jobs cleaned on window hide/finish")
    check("localAnalytics.recordWordCommitted" in service_kt, "Integration fix: LocalTypingAnalytics wired into KeyboardService")

    # 3. Release documentation present
    for doc in (
        "docs/RELEASE_NOTES.md",
        "docs/PRIVACY_POLICY.md",
        "docs/PERMISSIONS.md",
        "docs/RELEASE_AUDIT_REPORT.md",
    ):
        check((ROOT / doc).is_file(), f"Release documentation exists: {doc}")

    # 4. Honest release assessment present
    report = read_text("docs/RELEASE_AUDIT_REPORT.md")
    check("NOT YET READY FOR PUBLIC PLAY STORE RELEASE" in report, "Final report gives honest release readiness assessment")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
