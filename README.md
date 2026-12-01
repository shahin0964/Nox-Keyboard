# Nox Keyboard (`com.Nox.Keyboard`)

[![Android Build & Release](https://github.com/shahin0964/Nox-Keyboard/actions/workflows/build_apk.yml/badge.svg)](https://github.com/shahin0964/Nox-Keyboard/actions/workflows/build_apk.yml)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

A fast, offline-first Android System Keyboard with smart Bangla Avro Phonetic typing, Gboard-grade touch precision, animated RGB & Material 3 themes, and 100% local privacy.

---

## ✨ Features

### ⌨️ Multilingual & Bangla Avro Phonetic Engine
- **Multilingual Layouts**: Bangla (Avro Phonetic & Standard Alphabetical with auto-kar), English (US & UK), Hindi (Devanagari), Arabic (RTL), and Urdu (RTL).
- **Smart Avro Phonetic**: Dictionary-backed phonetic matching across 18,000+ Bangla words, Banglish shorthand (`kmn` → `কেমন`, `vlo` → `ভালো`), conjunct composition, and bilingual English fallback (`office`, `mobile`, `thanks` without switching keyboards).
- **Gboard-Style Touch Precision**: Multi-touch pointer tracking, tighter character key hitboxes, and drag-off cancellation to prevent accidental neighbor key presses.
- **Smart Context Punctuation**: Double-space automatically inserts `। ` in Bangla mode or `. ` in English mode; Email/URL fields automatically stay in Latin script.
- **Gesture Controls**: Spacebar horizontal cursor glide, swipe-left on Backspace to delete whole words, and customizable hold-key shortcuts (Copy, Paste, Cut, Select All, Undo) with a toggle in settings.

### 🧠 Offline Smart Suggestions & Utilities
- **Spatial Autocorrect**: Keyboard-proximity weighted edit distance + frequency-ranked dictionary correction (`gppd` → `good`, `thsnks` → `thanks`).
- **Context-Aware Emoji & Next-Word Prediction**: Natural English & Bangla bigram predictions plus automatic contextual emoji suggestions (`love` → ❤️, `thanks` → 🙏, `ভালোবাসা` → ❤️).
- **One-Tap OTP & Link Paste Chip**: Automatically offers a 1-tap `Paste OTP` or `Paste Link` chip right in the toolbar when an OTP or URL is copied.
- **Inline Calculator & Quick Date/Time**: Type `250+175=` for an instant `425` suggestion, or `today` / `time` for quick date and time insertion.

### 🎨 Themes, Toolbar & Customization
- **Animated RGB & Material 3 Themes**: Heart RGB, Spider Web RGB, Black Spider Ripple, RGB Gaming Wave, Cyberpunk Neon, Neon Wireframe, Nox Dark, AMOLED Black, and more.
- **Custom Theme Studio**: Live visual editor for background colors, key surfaces, corner radii, borders, and animations.
- **Expandable Toolbar**: Emoji Palette, Clipboard Manager (pinned text & temporary image/screenshot clips), Text Editing Pad, Voice Typing, One-Handed Mode, Number Row, and **Incognito Mode**.

### 🛡️ 100% Offline Privacy
- **Zero Telemetry & Zero API Keys**: All dictionaries, phonetic rules, autocorrect, and themes run 100% locally on-device.
- **Password & Sensitive Field Protection**: Automatically disables learning, suggestions, and clipboard capture in password, OTP, and card fields.
- **Incognito Mode**: One-tap incognito toggle pauses all word learning and clipboard capture.

---

## 📸 Screenshots

| Splash Screen | Setup Wizard | Dashboard | Live Playground |
|:---:|:---:|:---:|:---:|
| <img src="screenshots/01_splash.jpg" width="200" /> | <img src="screenshots/02_onboarding.jpg" width="200" /> | <img src="screenshots/03_dashboard.jpg" width="200" /> | <img src="screenshots/04_playground.jpg" width="200" /> |

| Themes & RGB Studio | Typing & Smart Settings | Shortcuts | Key • Shortcut Keys |
|:---:|:---:|:---:|:---:|
| <img src="screenshots/05_themes.jpg" width="200" /> | <img src="screenshots/06_typing_settings.jpg" width="200" /> | <img src="screenshots/07_shortcuts.jpg" width="200" /> | <img src="screenshots/08_key_mode.jpg" width="200" /> |

| Clipboard Manager | Privacy & Security |
|:---:|:---:|
| <img src="screenshots/09_clipboard.jpg" width="200" /> | <img src="screenshots/10_privacy.jpg" width="200" /> |
