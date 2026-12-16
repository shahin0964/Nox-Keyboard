# Nox Keyboard — Release v1.0.11 (Build 16)

## Added
- **4 Live Interactive 3D Animated Themes:**
  - **Spider-Verse 3D:** Full-keyboard glowing 3D spider web, 6 swinging spiders hanging on silk threads that drop & climb back up when you tap nearby, and expanding RGB neon light waves on every key press.
  - **Galaxy Matrix 3D:** Falling neon digital matrix rain columns + tap starburst waves.
  - **Sakura Breeze 3D:** Drifting cherry blossom petals across translucent glossy 3D keys.
  - **Lightning Storm 3D:** Electric neon-cyan lightning bolts radiating from every key tap.
- **Gboard-Style Smart Clipboard & 1-Tap Suggestion Bar Pill:** Automatically syncs copied text, URLs, OTP/verification codes, card/bank numbers, and screenshots on Android 7–15 and shows a 1-tap paste pill (`📋` / `🔗` / `🔢` / `🖼️ Screenshot`) right in the top bar.
- **Animated Bangla Stickers + Separate Kaomoji (8 categories) + Live GIPHY GIFs:** 16 looping Animated Bangla Stickers generated natively as GIF89a, 8 dedicated Kaomoji categories, and live GIPHY GIF browsing/sending via `commitContent()`.
- **17 Stylish Unicode Fonts:** Available in both the Companion App **Fonts** screen and the **4-Dot (`⊞`) → Fonts** keyboard panel for live stylish typing.
- **Glide / Swipe Typing with Neon Glow Trail:** Continuous finger-drag English typing with real-time glowing trail + toggle in Sound & Preferences.
- **Auto-Emoji Suggestions & Quick Math Calculator:** Type English/Bengali keywords for instant emoji suggestions, or type math like `250+350=` for instant calculated results in the suggestion bar.
- **5 Custom Key-Sound Packs:** Synthesized zero-asset **Mechanical**, **Water Drop**, **Typewriter**, **Soft Pop**, and **System** sounds with live preview.
- **Gboard-Style Contact Suggestions (`READ_CONTACTS`):** Optional opt-in local contact name suggestions inside Smart Typing.
- **1,300+ Emojis & Recent Tab (`🕒`):** Expanded to 12 categories including 200+ World Flags, Symbols & Zodiac, Recent & Frequent tab, and iOS-style vivid living spring-pop animation.
- **Dedicated Word Memory Screen** inside Smart Typing + **Local JSON Backup & Restore** inside Privacy & Security.

## Updated
- **Pro-Grade Per-Pointer Multi-Touch Engine:** Eliminated dropped keystrokes during fast two-thumb rollover and preserved Shift chording.
- **Emoji Panel Horizontal Swipe:** Smooth finger-tracked swipe navigation across all 12 emoji categories with auto-centering tab bar.
- **Responsive Companion App UI:** Scales cleanly across small, standard, large phones, and tablets (`widthIn(max = 600.dp)` + `imePadding()`).
- **Android 7 (API 24) – Android 15 (API 35) Optimization:** Edge-to-edge navigation bar contrast via `WindowCompat`, safe URI permission granting for image/GIF paste, and automatic 3D animation pause when keyboard hides.

## Fixed
- **Vibration Stopping After Rapid Typing:** Cached `Vibrator` service, added `VibrationAttributes.USAGE_TOUCH` (Android 13–15) and `AudioAttributes.USAGE_ASSISTANCE_SONIFICATION` (Android 8–12) with 14ms anti-throttle guard so haptic feedback never cuts out.
- **4-Dot (`⊞`) Menu Back Navigation:** Closing a tool panel opened from the 4-dot menu now returns to the 4-dot menu first instead of jumping straight back to the keyboard.
- **Clipboard Not Capturing Background Copies / Codes / Screenshots:** Fixed Android 10–15 focus-based clipboard sync (`onWindowShown` + `onStartInputView`) and removed restrictive numeric blocking.
