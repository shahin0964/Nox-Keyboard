# Nox Keyboard — Release Notes (v1.0.1)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.1` (`versionCode = 6`)

---

## Fixed
- **Navigation Bar Overlap Fix (~16dp Clearance Above Nav Bar):** Applied `WindowInsetsCompat.Type.navigationBars()` + display cutout bottom insets (with system `navigation_bar_height` fallback) plus an extra `16dp` breathing margin in `NoxInputMethodService` so the keyboard never enters the gesture or 3-button navigation bar and always rests cleanly above it.
- **Comfortable Full-Size Keyboard Height:** Increased portrait key row height from `52dp` to `62dp` (landscape `40dp` to `46dp`), increased keycap font sizes (`22.5sp` letters, `19.5sp` functional keys, `10.5sp` corner hints), and expanded `TopStripView` to `44dp` so typing feels full-sized and effortless.

## Updated
- **Complete Companion App Home UI Redesign:** Rebuilt `SettingsHomeScreen` in Jetpack Compose to match the vibrant reference aesthetic with **Nox Keyboard** branding—deep indigo-purple curved header, glowing keyboard badge, `Type Smarter / Live Better` hero card with tilted 3D phone & mini-keyboard mockup, `Get Started >` CTA, 2×2 pastel gradient feature cards (`Themes`, `Customize`, `Fonts`, `Sound & Vibration`), glowing diamond `Premium Features` banner, and 4-tab bottom navigation bar (`Home`, `Themes`, `Customize`, `Settings`).
- **Version Metadata:** Bumped version to `1.0.1` (`versionCode = 6`).

## Added
- **Live Keyboard Fonts Selector (`FontsScreen`):** Added 5 real keycap font styles (`Classic Sans`, `Bold Clean`, `Elegant Serif`, `Tech Mono`, `Stylish Italic`) persisted in Jetpack DataStore and applied live to `NoxCanvasKeyboardView`.
