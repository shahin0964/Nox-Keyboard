# Nox Keyboard — Release Notes (v0.1.0)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Organization:** Nox Studios  
**Version:** `0.1.0` (versionCode `1`)

## Highlights

- **Native Android IME Engine:** Low-latency Kotlin `InputMethodService` rendered with native Android Views (never launches a Flutter engine during typing).
- **Layouts & Interactions:** QWERTY, AZERTY, QWERTZ, Alphabet (ABC), optional Number Row, Primary/Secondary Symbols, Numeric/PIN, Phone, long-press alternatives, cursor controls, one-handed mode, draggable floating mode, responsive tablet/landscape scaling, sound & haptic feedback.
- **Global Language Engine:** 21 offline language packs across 20 priority languages including Bengali (Phonetic & Native), Hindi Devanagari, Arabic/Urdu/Persian RTL, Korean Hangul Jamo automata, Japanese Romaji, Chinese Pinyin, Vietnamese Telex, and European scripts.
- **Smart Typing & Swipe Engine:** Offline Damerau-Levenshtein spell correction, autocorrection with instant Undo, next-word prediction, shortcuts, personal dictionary, and SHARK2-style geometric swipe typing for 10 verified direct-layout languages.
- **Voice Typing:** Android `SpeechRecognizer` with on-device offline preference (API 31+), on-demand microphone permission, and clear local vs external processing disclosure.
- **Clipboard & Text Tools:** Opt-in local Room-backed clipboard history, sensitive-content filtering (Android 13+ `EXTRA_IS_SENSITIVE`, Luhn cards, JWTs, PEM keys, OTPs), pin/unpin, categories, snippets, and select/copy/cut/paste tools.
- **Emoji & Media:** Offline Unicode emoji picker with Fitzpatrick skin tones, recents, favorites, Kaomoji library, and opt-in Tenor v2 GIF/Sticker provider respecting target-app MIME capabilities.
- **Theme Studio & Flutter Companion App:** WCAG AA validated Light/Dark/AMOLED/Slate themes, custom shapes/borders/opacity/fonts/backgrounds, JSON import/export, and 16-screen Flutter companion app.
- **AI Writing Assistant & Modular Backend:** Provider-independent server-side AI gateway (16 writing actions, explicit confirmation), optional account/sync/backup/billing backend with zero Firebase dependencies.
