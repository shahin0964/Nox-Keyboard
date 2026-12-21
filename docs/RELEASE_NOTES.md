# Nox Keyboard — Release v1.1.0 (Build 22)

## Added
- **Built-in Crash Reports** (`diag/NoxCrashReporter.kt`): crashes of the app or keyboard — and errors our safety nets catch — are saved on the phone. Settings → Crash Reports shows them with Copy / Share / Clear. No Firebase setup needed.
- **Bangla spelling fixer** (`BanglaSpellFixer.kt`): 120+ common mistakes (পরিক্ষা → পরীক্ষা, গ্যান → জ্ঞান, সরকারী → সরকারি…). The correct spelling appears first in the suggestion bar.
- **Banglish learning** (`BanglishLearner.kt`): pick a different Bangla word for a Banglish spelling once and Avro remembers it. Cleared with "Clear Dictionary".
- **Emoji search**: 🔍 in the emoji panel — type in English, Banglish or Bangla ("love", "hasi", "হাসি", "cake"); Enter sends the top result.
- **Sticker Maker**: turn any photo into a sticker (circle / rounded / heart, white border, Bangla caption). Your stickers appear in Keyboard → Stickers → আমার and go to WhatsApp as real stickers.
- **Theme Maker**: own background, gradient, key color, accent, live effect (stars, snow, bubbles, hearts, fireflies, aurora, synthwave, glow) and glossy 3D keys.
- **Pro themes**: Glossy 3D collection + 6 Live themes can be previewed by everyone; applying them needs a Nox Pro redeem code — only when the cloud backend (CLOUD_API_URL) is configured. Without a backend everything stays free.
- **Play Store kit** in `docs/play-store/`: listing text (English + বাংলা), data-safety answers, privacy policy page, 1024×500 feature graphic.

## Updated
- **Bangla voice typing**: words appear in the text box live while you speak, clearer error messages, bn-IN fallback on phones without bn-BD, longer pause before stopping.
- Home: new Sticker Maker and Bangla & Banglish cards.

## Fixed
- **Cloud themes & Pro codes never worked in release builds**: the server URL was read by reflection, which R8 minification breaks. Now read directly.

---

# Nox Keyboard — Release v1.0.16 (Build 21)

## Updated
- **Butter-smooth swiping in Menu & Emoji panels:** the page follows your finger from the first pixel (no jump), quick flicks change page, the old page slides out in the swipe direction, rubber-band bounce at the first/last page, GPU layers while animating, emoji pages are cached + pre-built in idle time (no rebuilding hundreds of emoji on every swipe), and the emoji category bar no longer jumps back to the start.

---

# Nox Keyboard — Release v1.0.15 (Build 20)

## Fixed
- **Clipboard crash on some phones:** Opening the Clipboard panel could close the keyboard on phones that had an older build installed ("no such column" / "Can't downgrade database") or when the app and keyboard wrote at the same time ("database is locked"). The clipboard database is now shared, self-repairing (`ClipboardStore.kt`) and every clipboard action is crash-safe.
- **Keyboard crash on Android 7–10 while typing:** Learning a word used SQLite UPSERT (`ON CONFLICT … DO UPDATE`), which old Android SQLite does not support. Replaced with a compatible UPDATE + INSERT (`UserDictionaryStore.kt`).
- **Copied text never showed in the suggestion bar (Android 8+):** The clip timestamp (time since boot) was compared with the wall clock, so every copy looked "old". Fixed — copy anything and a Gboard-style 1-tap paste chip appears in the suggestion bar.
- Big screenshots in the clipboard no longer risk running out of memory (bounded thumbnail decoding).
- Background tasks in the keyboard can no longer crash the whole keyboard (`CoroutineExceptionHandler`).

## Added
- **English → Bangla pronunciation engine (`EnglishBanglaLexicon.kt`):** In Banglish/Avro, correctly spelled English words become their real Bangla spelling — `computer → কম্পিউটার`, `university → ইউনিভার্সিটি`, with Banglish endings: `facebooke → ফেসবুকে`, `mobiler → মোবাইলের`, `phoneta → ফোনটা`. The plain phonetic version stays in the suggestion bar.
- **60 Premium keyboard themes** in 5 collections — Luxe, Live (animated: Galaxy stars, Neon Synthwave, Northern Lights, Bubbles, Snow, Hearts, Fireflies), Glossy 3D, Bangladesh (লাল-সবুজ, শাপলা, সুন্দরবন, পদ্মা, কৃষ্ণচূড়া …) and Pastel.
- **Real Bangla stickers:** 44 die-cut stickers (transparent, white outline) in 5 categories. Sent as real WhatsApp stickers (`image/webp.wasticker`) where supported, otherwise as a PNG image.
- Sensitive clips (passwords/OTPs marked sensitive by Android 13+) are never saved or suggested.

## Updated
- **Premium "Midnight Luxe" app design:** dark glass cards, glowing icon badges, gold premium accents, press-to-scale animations, new bottom bar, premium themes showcase on Home, consistent dark dialogs.
- Redesigned keyboard Clipboard panel (type badges, time, pin, sync/clear chips).
