# Nox Keyboard — Release v1.2.0 (Build 23)

## Added
- **Redeem Promo Code in Settings**: Settings → Redeem Promo Code (shows the active plan).
- **25 new PRO themes**: *Neon Glow* collection (16 themes with glowing key outlines & frame — Crimson Web, Violet Storm, Red Gold Tech, Navy Star, Emerald Gold, Golden Neon, Thunder Blue, Red/Blue/Green Neon, Royal Gold, Lavender Blossom, RGB Gamer (colour-cycling), Ice Crystal, Marble Gold, Galaxy Purple) + 9 *Gel 3D* themes (Ocean, Carbon, Pure White, Purple, Green, Red, Caramel Cream, Graphite Stone, Cosmic Blue).
- **Free PRO theme of the day** (apply it and keep it) and a one-time **3-day Pro trial**.
- **20 new stylish fonts** (37 total): Clean Sans, Bold Italic Sans, Dark Bubble, Outline Squared, Parenthesized, Superscript, Strikethrough, Underline, Double Underline, Slashed, Overline, Wavy, Sparkle, Hearts, Stars, Lenticular, Asian Style, Currency, Greek Look, Mirror.
- **Kaomoji**: 18 categories, 250+ kaomoji (Excited, Shy, Surprised, Sleepy, Dance, Hug, Hello, Food, Fight, Music …).
- **Gboard-style "1234" number pad**: on the ?123 page, next to the comma — big digits under the thumb.
- **Senior Mode (on/off)**: bigger keys, bigger letters, optional high-contrast colours. Settings, Pro Tools or keyboard menu.
- **Incognito mode**: learns nothing, saves no clipboard, no stats (🕶 on the space bar). Turns on by itself in private browser tabs.
- **Emoji suggestions** for English, Banglish & Bangla words ("love" → "love ❤️").
- **Emoji skin tones**: long-press a hand/person emoji.
- **English spelling & grammar**: dont → don't, teh → the, i → I, "a apple" → "an apple"; Backspace undoes the fix.
- **Bangla converter**: 21 → ২১, ২১ → 21, December → ডিসেম্বর, "date"/"tarikh" → today's date, "time"/"somoy" → time.
- **Avro**: the English word you typed is always one tap away in the suggestion bar.
- **Quick phrases** panel + manager; **Calculator & currency converter** panel (live rates, works offline from cache).
- **Typing stats**: WPM, best speed, daily streak, words today/this week.
- **Key press effects**: ripple, sparks, fire, hearts, stars.
- **Arrow-key row** and **Split keyboard** (auto on tablets/landscape, or always).
- **Read aloud** (Bangla & English text-to-speech).
- **GIF & sticker search in Bangla / Banglish** ("হাসি", "jonmodin", "ঈদ").
- **Pro Tools** screen with every switch in one place.

## Updated
- **Emoji panel swipe rebuilt (Gboard style)**: pages follow the finger 1:1 with the next category sliding in, speed-matched flicks, rubber-band edges; swiping on the category bar only scrolls the bar.
- Keyboard menu has a 4th page (Incognito, Senior mode, Read aloud, Typing stats, Pro tools) and Quick phrases / Calculator on page 3.

## Fixed
- Android's own "switch keyboard" (⠿) button in the navigation bar: Nox now declares one input subtype instead of four (it switches English / Avro / Probhat / Jatiyo itself), so the button no longer appears when Nox is the only keyboard.

---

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
