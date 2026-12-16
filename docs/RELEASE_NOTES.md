# Nox Keyboard — Release Notes (v1.0.9)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.9` (`versionCode = 14`)

---

## Added
- **Gboard-Style Inline Live Translate (`TranslateBarView`, `TranslateEngine`):** Tapping `文A` opens a compact Live Translate bar directly above the active keyboard (`Detect / বাংলা / English / हिन्दी / العربية / اردو / Español / Français / Deutsch / 日本語 / 한국어` + `⇄` Swap). As you type in Bangla (Avro, Probhat, Jatiyo) or English, your text translates in real time and inserts directly into the target app's text field (`✓` or Enter commits cleanly; disabled automatically in password/PIN fields; includes offline fallback for common Bangla ↔ English phrases).

## Updated
- **Butter-Smooth Finger-Tracking Menu Swipe (`ToolsPanelHost`):** Upgraded the 3-page Four-Square menu with live 1:1 finger-tracking `translationX` drag, rubber-band edge resistance, smooth `DecelerateInterpolator` slide-in/out animations, spring-back physics, and pill-expanding pagination dots.
- **Fluid Spacebar Language & Cursor Glide (`NoxCanvasKeyboardView`):** Added live thumb-tracking Spacebar label glide (`spaceSwipeOffsetX`), smooth 200ms glide-to-center `ValueAnimator`, gentle haptic tick, and 160ms key-label cross-fade—eliminating robotic snapping.
- **Version Metadata:** Incremented version to `1.0.9` (`versionCode = 14`).

## Fixed
- **Privacy Disclosure Alignment:** Updated `PrivacyScreen` copy to reflect that internet access is strictly limited to explicit user-triggered Translate requests while all typing remains 100% offline.
