# Nox Keyboard — Release Notes (v1.0.5)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.5` (`versionCode = 10`)

---

## Fixed
- **Smooth Horizontal Swipe on 3-Page Keyboard Menu (`ToolsPanelHost`):** Implemented `onInterceptTouchEvent` and `onTouchEvent` horizontal swipe detection so sliding left or right smoothly flips between Page 1, Page 2, and Page 3 (in addition to tapping the `• • •` pagination dots).
- **Working Settings, Themes, Customize & Share Buttons From IME:** Added `android:launchMode="singleTop"` + `onNewIntent()` deep-linking in `MainActivity` and `requestHideSelf(0)` in `NoxInputMethodService` so tapping `⚙`, `Theme ›`, `✎`, or `Share Nox` immediately hides the keyboard and opens the exact target screen even when the Nox Keyboard app is already open.
- **Instant Live Resize, One-Handed & Floating Modes:** Applied in-memory state updates with immediate `requestLayout()` + `invalidate()` so `Resize`, `One-handed`, and `Floating` visually apply on the first tap without delay.
- **Instant Language Switch Feedback (`文A`):** Tapping `文A` closes any open tool panel, switches layout immediately, and displays a crisp status pill (`English`, `বাংলা (অভ্র ফোনেটিক)`, `প্রভাত`, `জাতীয়`).

## Updated
- **Individual Pill-Shaped Toolbar & Panel Controls (`TopStripView`, `ToolsPanelHost`):** Styled every top-bar action and every tool panel option (Menu, Text Editing, Clipboard) as its own distinct pill button with press-state highlight (`StateListDrawable`) and haptic feedback.
- **Version Metadata:** Incremented version to `1.0.5` (`versionCode = 10`).

## Added
- **Status Pill Banner (`TopStripView.showStatusPill`):** Brief visual confirmation pill on the top strip when switching languages, resizing keyboard height, or toggling One-handed / Floating / Undo.
