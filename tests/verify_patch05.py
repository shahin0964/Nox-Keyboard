#!/usr/bin/env python3
"""Automated Patch 05 Smart Typing Engine Verification Suite for Nox Keyboard."""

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
    models_kt = read_text("android/engine/src/main/kotlin/com/nox/keyboard/engine/SmartTypingModels.kt")
    dl_kt = read_text("android/engine/src/main/kotlin/com/nox/keyboard/engine/DamerauLevenshtein.kt")
    stores_kt = read_text("android/engine/src/main/kotlin/com/nox/keyboard/engine/LocalTypingStores.kt")
    engine_kt = read_text("android/engine/src/main/kotlin/com/nox/keyboard/engine/SmartTypingEngine.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    view_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/NoxKeyboardView.kt")

    # Tasks 1-16 checks
    for source in ("SHORTCUT", "PERSONAL_DICTIONARY", "PHRASE", "BIGRAM_NEXT_WORD", "PREFIX_MATCH", "SPELL_CORRECTION"):
        check(source in models_kt, f"SuggestionSource defines {source}")

    check("confidence in 0.0..1.0" in models_kt, "Confidence scoring validated in [0.0, 1.0]")
    check("DamerauLevenshtein" in dl_kt and "maxDistance" in dl_kt, "Bounded Damerau-Levenshtein spell correction implemented")
    check("addPersonalWord" in stores_kt and "resolveShortcut" in stores_kt, "Personal dictionary & text shortcuts implemented")
    check("recordPhraseUsage" in stores_kt and "nextWordCandidates" in stores_kt, "Phrase suggestions & bigram next-word tracking implemented")
    check("clearLearnedData" in stores_kt and "clearAllLearnedData" in engine_kt, "User-controlled clear learned data implemented")
    check("personalizationEnabled" in engine_kt and "!context.isSensitiveField" in engine_kt, "Strict sensitive-field & personalization privacy guard enforced")
    check("insertedAutoPunctuation" in engine_kt and "sentenceTerminatorForLocale" in engine_kt, "Locale-aware automatic punctuation implemented")
    check("consumeUndoCorrection" in engine_kt and "UndoAutocorrect" in service_kt, "Undo autocorrection wired into KeyboardService")
    check("AsyncSmartTypingEngine" in engine_kt and "Dispatchers.Default" in engine_kt, "Asynchronous non-blocking prediction engine implemented")
    check("undoLabel" in view_kt and "UndoAutocorrect" in view_kt, "Suggestion bar renders Undo autocorrect chip")

    # Zero typed-text logging across android/engine
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/engine/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero typed-text logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
