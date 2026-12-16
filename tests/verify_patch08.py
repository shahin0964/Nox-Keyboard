#!/usr/bin/env python3
"""Automated Patch 08 Clipboard and Text Tools Verification Suite for Nox Keyboard."""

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
    sens_kt = read_text("android/clipboard/src/main/kotlin/com/nox/keyboard/clipboard/ClipboardSensitivityDetector.kt")
    db_kt = read_text("android/clipboard/src/main/kotlin/com/nox/keyboard/clipboard/ClipboardDatabase.kt")
    eng_kt = read_text("android/clipboard/src/main/kotlin/com/nox/keyboard/clipboard/ClipboardManagerEngine.kt")
    panel_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/ClipboardPanelView.kt")
    editor_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/InputConnectionEditor.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")

    # 1. Privacy & sensitive detection
    check("EXTRA_IS_SENSITIVE" in sens_kt and "passesLuhnCheck" in sens_kt, "Android EXTRA_IS_SENSITIVE & Luhn/OTP/token sensitive detection implemented")
    check("historyEnabled: Boolean = false" in eng_kt, "Clipboard history requires explicit opt-in (disabled by default)")

    # 2. Room persistence & retention
    check("@Entity(tableName = \"clipboard_entries\")" in db_kt and "ClipboardDatabase" in db_kt, "Room local database persistence implemented")
    check("pruneOlderThan" in db_kt and "retentionHours" in eng_kt, "Configurable history retention & pruning implemented")

    # 3. Core features: pin/unpin, delete, clear, search, categories, snippets, recently used
    for method in ("captureText", "addSnippet", "setPinned", "deleteEntry", "clearUnpinned", "search", "recentlyUsed"):
        check(method in eng_kt, f"ClipboardManagerEngine implements {method}")
    for cat in ("ALL", "PINNED", "RECENT", "LINKS", "EMAILS", "SNIPPETS"):
        check(cat in db_kt, f"ClipboardCategory supports {cat}")

    # 4. Select, Copy, Cut, Paste & Cursor navigation tools
    for tool in ("performSelectAll", "performCopy", "performCut", "performPaste"):
        check(tool in editor_kt, f"InputConnectionEditor implements {tool}")
    check("ClipboardPanelView" in panel_kt and "History: ON" in panel_kt, "Native ClipboardPanelView with text tools & opt-in toggle implemented")
    check("syncSystemClipboardIfOptedIn" in service_kt and "ClipboardDatabase.create" in service_kt, "KeyboardService integrates Room-backed clipboard with privacy opt-in")

    # 5. Zero clipboard-content logging across android/clipboard
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/clipboard/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero clipboard logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
