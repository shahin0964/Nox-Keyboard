# Nox Keyboard — Release Notes (v1.0.8)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.8` (`versionCode = 13`)

---

## Fixed
- **Typing Accuracy & Mismatch Fix (`NoxCanvasKeyboardView`, `NoxInputMethodService`):** Added inner-core key hysteresis (`findKeyInCoreAt`) during `ACTION_MOVE` to prevent accidental neighbor-key switches during fast typing, and implemented `onUpdateSelection()` to reset composing buffers whenever the cursor jumps to another position in the editor.
- **Compact Suggestion Pill Width (`TopStripView`):** Fixed single-word / unknown-word suggestions (like `"ait"`) stretching across the entire top bar—suggestion chips now render in sleek, compact centered pills (`56dp–128dp`).
- **Restored Flat Keyboard Top Edge:** Removed the `22dp` rounded top corners from `rootContainer` and `TopStripView` to restore the clean edge-to-edge keyboard shape.

## Added
- **4 Live Animated 3D Keyboard Themes (`NoxThemePalette`, `NoxCanvasKeyboardView`, `ThemeStudioScreen`):** Added `3D Neon Aurora`, `3D Cyber Pulse`, `3D Sunset Glow`, and `3D Emerald Wave` with live flowing radial gradient waves and 3D raised beveled keycaps with neon specular rims.
- **11 Properly Categorized Emoji Tabs (600+ Emojis):** Separated emojis into dedicated categories—Smileys (`😀`), People & Gestures (`👋`), Hearts & Symbols (`❤️`), Animals (`🐶`), Nature & Weather (`🌸`), Food & Drink (`🍔`), Sports (`⚽`), Travel (`✈️`), Objects & Tech (`💡`), **Dedicated Flags (`🇧🇩` — 60+ flags)**, and Kaomoji (`^_^`).

## Updated
- **3D Raised Glossy Keyboard & Companion App UI (`TopStripView`, `ToolsPanelHost`, `NoxUiKit`, `SettingsHomeScreen`):** Upgraded all keyboard toolbar buttons, 3-page menu pills, and companion app pastel cards/badges with tactile 3D bottom bevel depth and glossy top specular rims.
- **Version Metadata:** Incremented version to `1.0.8` (`versionCode = 13`).
