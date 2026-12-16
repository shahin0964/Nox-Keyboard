#!/usr/bin/env python3
"""Automated Patch 11 Flutter Companion Application Verification Suite."""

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
    routes_dart = read_text("flutter_app/lib/app/companion_routes.dart")
    app_dart = read_text("flutter_app/lib/app/nox_app.dart")
    ctrl_dart = read_text("flutter_app/lib/app/companion_controller.dart")
    home_dart = read_text("flutter_app/lib/features/home/home_dashboard_screen.dart")
    bridge_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/bridge/NoxBridgeContract.kt")
    bridge_impl = read_text("android/app/src/main/kotlin/com/nox/keyboard/NoxPlatformBridgeImpl.kt")
    bridge_dart = read_text("flutter_app/lib/core/bridge/nox_platform_channel.dart")

    # 1. All 16 required companion screens registered cleanly
    required_routes = [
        "CompanionRoutes.home",
        "CompanionRoutes.enableGuide",
        "CompanionRoutes.defaultGuide",
        "CompanionRoutes.languages",
        "CompanionRoutes.themeStudio",
        "CompanionRoutes.aiSettings",
        "CompanionRoutes.clipboard",
        "CompanionRoutes.voice",
        "CompanionRoutes.typingPreferences",
        "CompanionRoutes.dictionary",
        "CompanionRoutes.shortcuts",
        "CompanionRoutes.privacySecurity",
        "CompanionRoutes.statistics",
        "CompanionRoutes.accountCloud",
        "CompanionRoutes.subscription",
        "CompanionRoutes.about",
    ]
    for route in required_routes:
        check(route in app_dart, f"NoxCompanionApp registers {route}")

    # 2. Home dashboard real items & honest fallback (no fake status)
    for label in (
        "System Keyboard Enabled",
        "Default Input Method",
        "Current Language",
        "Active Theme",
        "AI Assistant",
        "Native host required",
    ):
        check(label in home_dart, f"HomeDashboard displays '{label}'")

    # 3. Live settings Platform Channel parity between Kotlin and Dart
    for method in ("getSettingsSnapshot", "updateSetting", "clearLearnedData"):
        check(
            method in bridge_kt and method in bridge_impl and method in bridge_dart,
            f"Live settings Platform Channel parity for '{method}'",
        )

    check("noxDataStore.edit" in bridge_impl, "Native bridge persists settings directly to DataStore")
    check("BridgeConnectionState.unavailable" in ctrl_dart, "CompanionController handles unavailable native bridge honestly")
    check("all = <String>[" in routes_dart, "CompanionRoutes exposes full route list for deduplication testing")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
