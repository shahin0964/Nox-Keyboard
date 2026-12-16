#!/usr/bin/env python3
"""Automated Patch 01 Foundation Verification Suite for Nox Keyboard."""

from __future__ import annotations

import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

REQUIRED_ANDROID_MODULES = [
    "app",
    "core",
    "ime",
    "engine",
    "languages",
    "themes",
    "ai",
    "clipboard",
    "voice",
    "security",
]

REQUIRED_TOP_DIRS = [
    "android",
    "flutter_app",
    "backend",
    "tests",
    "docs",
]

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
    # 1. Top-level modular directory structure
    for d in REQUIRED_TOP_DIRS:
        check((ROOT / d).is_dir(), f"Top-level directory exists: {d}/")

    # 2. Android Gradle multi-module layout & settings.gradle.kts inclusion
    settings_kts = read_text("android/settings.gradle.kts")
    for mod in REQUIRED_ANDROID_MODULES:
        mod_dir = ROOT / "android" / mod
        check(mod_dir.is_dir(), f"Android module directory exists: android/{mod}/")
        check((mod_dir / "build.gradle.kts").is_file(), f"Gradle script exists: android/{mod}/build.gradle.kts")
        check(f'":{mod}"' in settings_kts, f"settings.gradle.kts includes :{mod}")

        build_kts = (mod_dir / "build.gradle.kts").read_text(encoding="utf-8")
        expected_ns = "com.nox.keyboard" if mod == "app" else f"com.nox.keyboard.{mod}"
        check(
            f'namespace = "{expected_ns}"' in build_kts,
            f"android/{mod} namespace is exactly {expected_ns}",
        )

    # 3. Exact package identity verification
    app_gradle = read_text("android/app/build.gradle.kts")
    check('applicationId = "com.nox.keyboard"' in app_gradle, "applicationId is exactly com.nox.keyboard")
    check("applicationIdSuffix" not in app_gradle, "No applicationIdSuffix altering com.nox.keyboard")
    check('create("dev")' in app_gradle and 'create("prod")' in app_gradle, "dev and prod flavors configured")

    kt_identity = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/config/NoxIdentity.kt")
    dart_identity = read_text("flutter_app/lib/core/constants/app_identity.dart")
    for token in ("Nox Keyboard", "com.nox.keyboard", "Nox Studios"):
        check(token in kt_identity, f"Kotlin NoxIdentity contains '{token}'")
        check(token in dart_identity, f"Dart AppIdentity contains '{token}'")

    # 4. Platform Channel parity between Kotlin and Dart
    kt_bridge = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/bridge/NoxBridgeContract.kt")
    dart_bridge = read_text("flutter_app/lib/core/bridge/nox_platform_channel.dart")
    for symbol in (
        "com.nox.keyboard/bridge",
        "com.nox.keyboard/events",
        "getAppIdentity",
        "getEnvironmentConfig",
        "getImeRegistrationStatus",
        "openSystemImeSettings",
        "openInputMethodPicker",
    ):
        check(symbol in kt_bridge and symbol in dart_bridge, f"Platform channel parity for '{symbol}'")

    # 5. Design system color token parity (Light & Dark)
    kt_tokens = read_text("android/themes/src/main/kotlin/com/nox/keyboard/themes/NoxThemeTokens.kt")
    dart_tokens = read_text("flutter_app/lib/design_system/nox_colors.dart")
    for hex_val in ("0xFFF5F6F8", "0xFF2563EB", "0xFF0B0E14", "0xFF60A5FA"):
        check(
            hex_val.upper() in kt_tokens.upper() and hex_val.upper() in dart_tokens.upper(),
            f"Light/Dark design token synced across Kotlin & Dart: {hex_val}",
        )

    # 6. Strict zero-Firebase check across build/config files
    firebase_pattern = re.compile(r"\bfirebase\b|google-services", re.IGNORECASE)
    for rel in (
        "android/gradle/libs.versions.toml",
        "android/build.gradle.kts",
        "android/app/build.gradle.kts",
        "flutter_app/pubspec.yaml",
    ):
        content = read_text(rel)
        # Ignore comments explaining zero Firebase
        non_comment_lines = "\n".join(
            line for line in content.splitlines() if not line.lstrip().startswith(("#", "//"))
        )
        check(firebase_pattern.search(non_comment_lines) is None, f"Zero Firebase dependencies in {rel}")

    # 7. Validate all XML files in android/
    xml_files = sorted((ROOT / "android").rglob("*.xml"))
    check(len(xml_files) >= 15, f"Android XML resources & manifests present ({len(xml_files)} files)")
    for xml_file in xml_files:
        try:
            ET.parse(xml_file)
            check(True, f"Valid XML: {xml_file.relative_to(ROOT)}")
        except ET.ParseError as exc:
            check(False, f"Invalid XML in {xml_file.relative_to(ROOT)}: {exc}")

    # 8. Validate JSON asset
    defaults_path = ROOT / "flutter_app/assets/config/app_defaults.json"
    defaults = json.loads(defaults_path.read_text(encoding="utf-8"))
    check(defaults.get("packageName") == "com.nox.keyboard", "app_defaults.json packageName is com.nox.keyboard")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
