# Nox Keyboard — Release Notes (v0.1.1)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Organization:** Nox Studios  
**Version:** `0.1.1` (`versionCode = 2`)

---

## Fixed
- **Keyboard Top-of-Screen Positioning Bug:** Removed the `MATCH_PARENT`-height `SwipeTrailOverlayView` child from `NoxKeyboardView` (now drawn directly in `dispatchDraw`), enforced `WRAP_CONTENT` height, anchored `keyboardBody` to `Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL`, disabled fullscreen IME mode, and explicitly pinned the IME window gravity to `Gravity.BOTTOM`.
- **Cross-Module Kotlin Smart Casts:** Fixed cross-module property smart-cast issues in `VoiceTypingPanelView`, `EmojiMediaPanelView`, and `AiAssistantPanelView`.
- **9-Key Middle Row Alignment:** Replaced fixed pixel side margins with symmetrical `0.5f` weight spacers for consistent alignment across all screen sizes and densities.

## Updated
- **Compact Keyboard Toolbar:** Replaced the cluttered multi-button toolbar with a clean 3-control bar (`⊞` Four-Square Menu button, active language pill, and optional `✦` AI shortcut).
- **Companion App UI/UX Redesign:** Upgraded both the Flutter Companion App (`NoxTheme`, `NoxFeatureTile`, `NoxStatusPill`, 2×2 dashboard grid) and native Android `MainActivity` with a minimal premium card layout, live status badges, and styled typing playground.
- **Automated Release Notes Workflow:** Updated `.github/workflows/build_aab.yml` to tag releases cleanly by version (`v<version>`) and automatically publish `docs/RELEASE_NOTES.md` as the GitHub Release body.

## Added
- **Four-Square Tools Menu (`ToolbarMenuPanelView`):** Dedicated bottom-anchored 10-tool grid (`Emoji`, `GIF`, `Stickers`, `Clipboard`, `Translate`, `AI Assist`, `Voice`, `Text Tools`, `Dictionary`, `Settings`) that opens cleanly without shifting the keyboard.
