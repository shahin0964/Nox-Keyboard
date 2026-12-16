# Nox Keyboard — Release Notes (v1.0.0)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.0` (`versionCode = 5`)

---

## Added
- **Phase 1 — Ultra-Fast Custom `Canvas` Native IME:** Brand-new 100% Native Kotlin keyboard engine (`NoxCanvasKeyboardView`) with multi-touch rollover, corner hint labels, key-press pop-up preview bubbles, long-press sub-key pickers, Shift/Caps Lock, `?123` / `=\<` symbol pages, dedicated Numpad, and strict bottom-anchored IME insets (`onComputeInsets`, `onEvaluateFullscreenMode() = false`, `Gravity.BOTTOM`).
- **Phase 2 — Ridmik-Style Bengali Engine:** Built-in **Avro Phonetic** (`AvroPhoneticEngine` with composing text, conjuncts, ref, j-fola, r-fola, and multi-candidate ranking), **Probhat** layout, and **Jatiyo (National)** layout with smart pre-kar (`ি`, `ে`, `ৈ`) reordering, plus instant **Spacebar Swipe** language switching (`English ↔ অভ্র ↔ প্রভাত ↔ জাতীয়`).
- **Phase 3 — Offline Suggestions & Personal Dictionary:** In-memory English & Bengali Trie (`OfflineDictionary`), next-word bigram predictions, local SQLite `UserDictionaryStore` for auto-learning & custom text shortcuts, auto-capitalization, and double-space period (`.` / `।`).
- **Phase 4 — Same-Height Inline Tools:** Compact 40dp `TopStripView` and zero-jump `ToolsPanelHost` featuring categorized Emoji & Kaomoji picker, local Clipboard Manager (pin, delete, auto-expiry, sensitive OTP/card filtering), Cursor & Select/Copy/Cut/Paste pad, Four-Square Menu, and Android `SpeechRecognizer` Voice Typing.
- **Phase 5 — Ridmik-Inspired Jetpack Compose Companion App:** 2-step Onboarding + live test box, categorized Material 3 Settings Home, Languages & Avro Quick Guide, **Theme Studio** with live mini Canvas keyboard preview (Classic Light, Ridmik Dark, AMOLED, Nox Teal, Ocean Blue, Material You, Key Borders toggle, Custom Colors & Gallery Photo background), Preferences sliders, Smart Typing & Dictionary manager, and 100% offline Privacy controls.

## Updated
- Rebuilt architecture from scratch as a pure Native Kotlin + Jetpack Compose Android project (`com.nox.keyboard`) for minimal app size, zero typing lag, and fast signed `.aab` CI builds.

## Fixed
- Eliminated top-of-screen keyboard displacement and panel height jumps by rendering keys on a deterministic `Canvas` view anchored to `Gravity.BOTTOM` with matching inline tool panel heights.
