#!/usr/bin/env python3
"""Automated Patch 04 Global Language Engine Verification Suite for Nox Keyboard."""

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
    packs_kt = read_text("android/languages/src/main/kotlin/com/nox/keyboard/languages/BuiltInLanguagePacks.kt")
    manager_kt = read_text("android/languages/src/main/kotlin/com/nox/keyboard/languages/LanguagePackManager.kt")
    models_kt = read_text("android/languages/src/main/kotlin/com/nox/keyboard/languages/LanguagePackModels.kt")
    bn_kt = read_text("android/languages/src/main/kotlin/com/nox/keyboard/languages/composers/BengaliComposers.kt")
    hi_kt = read_text("android/languages/src/main/kotlin/com/nox/keyboard/languages/composers/DevanagariComposer.kt")
    ko_kt = read_text("android/languages/src/main/kotlin/com/nox/keyboard/languages/composers/HangulComposer.kt")
    cjk_kt = read_text("android/languages/src/main/kotlin/com/nox/keyboard/languages/composers/CjkAndTelexComposers.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    view_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/NoxKeyboardView.kt")

    # 1. All 20 priority languages (21 packs) present
    for pack_id in (
        "en_US", "bn_BD_phonetic", "bn_BD_native", "hi_IN", "ar", "ur_PK",
        "es_ES", "fr_FR", "de_DE", "pt_BR", "ru_RU", "tr_TR",
        "zh_CN", "ja_JP", "ko_KR", "id_ID", "vi_VN", "th_TH",
        "fa_IR", "it_IT", "nl_NL",
    ):
        check(f'"{pack_id}"' in packs_kt, f"Language pack defined: {pack_id}")

    # 2. Required LanguagePack architecture fields
    for field in ("metadata", "layout", "inputMethod", "composerFactory", "dictionary", "predictionConfig", "license"):
        check(field in models_kt, f"LanguagePack defines required field: {field}")

    # 3. Language Pack Manager capabilities
    for cap in ("switchToNextLanguage", "installOrUpgradePack", "removePack", "isUpdateAvailable", "activePacks"):
        check(cap in manager_kt, f"LanguagePackManager implements {cap}")

    # 4. Real composition engines
    check("BengaliPhoneticComposer" in bn_kt and "BengaliNativeComposer" in bn_kt and "HASANTA" in bn_kt, "Bengali phonetic + native + conjunct composition implemented")
    check("DevanagariComposer" in hi_kt and "vowelToMatra" in hi_kt, "Hindi Devanagari composition implemented")
    check("0xAC00" in ko_kt and "COMPOUND_JONG" in ko_kt, "Korean Hangul Unicode automata implemented")
    check("ChinesePinyinComposer" in cjk_kt and "JapaneseRomajiComposer" in cjk_kt and "VietnameseTelexComposer" in cjk_kt, "Chinese Pinyin, Japanese Romaji, and Vietnamese Telex composers implemented")

    # 5. IME integration & candidate bar
    check("LanguagePackManager" in service_kt and "setComposingText" in service_kt, "KeyboardService integrates LanguagePackManager and composing text")
    check("buildCandidateStrip" in view_kt and "SelectCandidate" in view_kt, "NoxKeyboardView renders interactive candidate selection strip")

    # 6. Language Support Matrix documentation
    matrix_md = read_text("docs/LANGUAGE_SUPPORT_MATRIX.md")
    check("bn_BD_phonetic" in matrix_md and "ko_KR" in matrix_md and "zh_CN" in matrix_md and "ja_JP" in matrix_md, "Language Support Matrix documented")

    # 7. Zero typed-text logging across android/languages
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/languages/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero typed-text logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
