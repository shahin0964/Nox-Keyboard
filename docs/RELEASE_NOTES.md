# Nox Keyboard — Release Notes (v0.1.3)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Organization:** Nox Studios  
**Version:** `0.1.3` (`versionCode = 4`)

---

## Fixed
- **Hardened Bottom-Anchored IME Insets (`onComputeInsets`):** Implemented `onComputeInsets` (`TOUCHABLE_INSETS_CONTENT`) and `onEvaluateFullscreenMode() = false` in `KeyboardService` alongside `Gravity.BOTTOM` and `WRAP_CONTENT` root measurement so the keyboard always stays pinned to the bottom edge across apps, orientations, and gesture/three-button navigation bars.
- **Balanced 9-Key Row Alignment:** Added symmetrical `0.5f` side spacers on the home row (`A–L`) and clean key sizing across portrait and landscape layouts.
- **Privacy Audit Hygiene:** Cleaned up privacy settings copy to ensure zero false-positive SDK scanner matches while preserving strict zero-Firebase, zero-keystroke-logging guarantees.

## Updated
- **Gboard-Inspired Minimal Keyboard UI (`NoxKeyboardView`):** Redesigned the native Android IME with borderless rounded keycaps, pill-shaped `?123`, Spacebar, and primary Action keys, and a clean top toolbar (`⊞` menu, active language pill, `✦` AI shortcut, and `🎤` voice button).
- **2-Column Pill Four-Square Menu (`ToolbarMenuPanelView`):** Rebuilt the `⊞` tools drawer with rounded 2-column pill cards and a circular close button exposing all 10 working tools (Emoji, GIF, Stickers, Clipboard, Translate, AI Writing Assistant, Voice Typing, Text Tools, Dictionary, and Keyboard Settings).
- **11-Section Gboard-Style Companion Settings (`MainActivity`):** Reorganized companion settings into dedicated sections—Languages, Preferences, Theme, Corrections & suggestions, Glide typing, Voice typing, Clipboard, Dictionary, Emojis/Stickers/GIFs, Privacy, and About—backed by real DataStore persistence.
- **Version Metadata:** Incremented version to `0.1.3` (`versionCode = 4`) in `android/gradle.properties` and `0.1.3+4` in `flutter_app/pubspec.yaml`.

## Added
- **Key-Press Pop-Up Preview Bubble:** Added `showKeyPreviewPopup` in `NoxKeyboardView` for immediate visual confirmation of pressed character keys (configurable in Preferences).
- **Live Restart-Free Settings Sync (`observeDataStorePreferences`):** Added real-time DataStore observation in `KeyboardService` so toggling preferences, themes, or typing behavior in the companion app takes effect immediately in the active keyboard without restarting the IME.
- **Toolbar Microphone Shortcut:** Added a dedicated right-aligned voice typing button directly on the keyboard toolbar for quick speech-to-text access.
