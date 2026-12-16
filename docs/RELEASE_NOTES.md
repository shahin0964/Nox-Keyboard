# Nox Keyboard — Release Notes (v1.0.7)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.7` (`versionCode = 12`)

---

## Fixed
- **Eliminated Black Corner Shadows Behind Spacebar & Action Keys (`NoxCanvasKeyboardView`):** Matched keycap shadow corner radii (`0.45 * height` on pill keys, `8dp` on character keys) and removed dark-theme drop shadows so zero dark corner artifacts ever appear behind Spacebar, `Done`, or letter keys.
- **Crash-Safe Clipboard & Voice Typing (`NoxInputMethodService`):** Wrapped clipboard sync and `SpeechRecognizer` creation in safe `runCatching` blocks and added on-demand system clipboard syncing whenever the Clipboard panel opens so tapping Clipboard or Voice never closes the keyboard or app.

## Added
- **Functional Language & Quick Phrases Panel (`ToolPanelType.TRANSLATE`):** Tapping `文A` now opens a full inline panel with 2×2 pill language switchers (`English`, `অভ্র`, `প্রভাত`, `জাতীয়`) plus 1-tap Bengali quick phrases (`আসসালামু আলাইকুম`, `কেমন আছেন?`, `ভালো আছি`, `ধন্যবাদ`, `ইনশাআল্লাহ`, `ঠিক আছে`).
- **3D Animated Voice Mic Orb (`AnimatedVoiceMicView`):** Added a custom `Canvas`-animated 3D glowing cyan-indigo-magenta Voice Orb with pulsing neon wave rings and live sound equalizer bars inside the Voice Typing panel.
- **Long-Press `, 😀` Key to Open Full Emoji Panel:** Holding the bottom-row `, 😀` key now opens the complete Emoji Picker directly (quick tap still inserts `,`).
- **Expanded to 9 Rich Emoji & Kaomoji Categories (400+ Emojis):** Added horizontally scrollable pill category tabs covering Smileys, People & Gestures, Hearts & Symbols, Animals & Nature, Food & Drink, Sports & Activities, Travel & Places, Objects & Flags (including 🇧🇩), and Kaomoji.

## Updated
- **Rounded Keyboard Top Corners (`22dp`):** Added smooth `22dp` rounded top-left and top-right corners to the keyboard frame (`rootContainer` & `TopStripView`).
- **Version Metadata:** Incremented version to `1.0.7` (`versionCode = 12`).
