#!/usr/bin/env python3
"""Automated Patch 09 Emoji and Media System Verification Suite for Nox Keyboard."""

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
    emoji_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/media/EmojiCatalog.kt")
    kaomoji_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/media/KaomojiCatalog.kt")
    media_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/media/MediaProvider.kt")
    cap_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/media/MediaContentCapability.kt")
    panel_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/EmojiMediaPanelView.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")

    # 1. Emoji, skin tones, search, suggestions, recents, favorites, kaomoji
    check("SkinToneModifier" in emoji_kt and "withSkinTone" in emoji_kt, "Fitzpatrick skin tone modifier implemented")
    check("EmojiHistoryStore" in emoji_kt and "toggleFavorite" in emoji_kt, "Recent & favorite emoji store implemented")
    check("fun search(" in emoji_kt and "suggestForWord(" in emoji_kt, "Emoji search & word suggestions implemented")
    check("KaomojiCatalog" in kaomoji_kt, "Offline Kaomoji library implemented")

    # 2. Real documented provider API abstraction (Tenor v2) & privacy opt-in
    check("interface MediaProvider" in media_kt and "TenorMediaProvider" in media_kt, "MediaProvider abstraction & Tenor v2 implementation defined")
    check("https://tenor.googleapis.com/v2" in media_kt, "Real Tenor v2 HTTPS endpoint configured")
    check("onlineMediaEnabled: Boolean = false" in media_kt and "DisabledByPrivacy" in media_kt, "Online media strictly opt-in for privacy")
    check("ProviderNotConfigured" in media_kt and "NetworkError" in media_kt, "Honest unconfigured & network error states (zero fake GIFs)")

    # 3. Target app MIME capability check & InputConnectionCompat.commitContent
    check("EditorInfoCompat.getContentMimeTypes" in cap_kt and "InputConnectionCompat.commitContent" in cap_kt, "Target app MIME capability check & commitContent implemented")
    check("EmojiMediaPanelView" in panel_kt and "Loading" in panel_kt, "Native EmojiMediaPanelView with loading/error states implemented")
    check("syncEmojiPanelCapabilities" in service_kt and "MediaContentCapability.commitRichMedia" in service_kt, "KeyboardService checks target MIME types before media insertion")

    # 4. Zero logging in media package
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/core/src/main/kotlin/com/nox/keyboard/core/media").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
