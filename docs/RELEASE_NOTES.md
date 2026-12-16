# Nox Keyboard — Release Notes (v1.0.4)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.4` (`versionCode = 9`)

---

## Added
- **Dedicated `CustomizeKeyboardScreen` (`Customize` Tab):** Live interactive keyboard preview with direct controls for Keyboard Height, Key Borders, Number Row, Corner Hint Labels, Key Popup, Spacebar Swipe Action, Custom Accent Colors, and Gallery Photo Background.
- **Modular Settings Hub (`SettingsHubScreen`):** Split `Settings` into 6 separate clickable pastel pill rows (`Languages & Layouts`, `Smart Typing & Dictionary`, `Clipboard`, `Sound & Vibration`, `Privacy & Security`, `About Nox Keyboard`), each opening its own dedicated inner settings page.
- **3-Page Pill-Shaped Four-Square (`⊞`) Keyboard Menu:** Full-pill 2-column cards with bottom pagination dots (`• • •`) and edit (`✎`) button:
  - Page 1: `Emoji ›`, `One-handed`, `Text editing ›`, `Share Nox`, `Resize`, `Floating`
  - Page 2: `Undo`, `Next language`, `Clipboard ›`, `Sticker ›`, `Symbols ›`, `Voice ›`
  - Page 3: `Theme ›` (deep-links directly to Theme Studio)

## Updated
- **Clean 5-Icon Keyboard Top Toolbar (`TopStripView`):** Refined top strip to `⊞` (turns into tinted circular `✕` when a panel is open), `⚙` Settings, `文A` Language Switch, `📋` Clipboard, and circular `🎤` Microphone.
- **Version Metadata:** Incremented version to `1.0.4` (`versionCode = 9`).

## Fixed
- **Removed Shadow Board Behind Bottom Navigation Bar:** Removed elevation `.shadow(...)` from `NoxBottomBar` so the floating 5-tab glowing glass dock sits cleanly without a dark shadow box behind it.
