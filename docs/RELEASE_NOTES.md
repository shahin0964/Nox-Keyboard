# Nox Keyboard — Release v1.0.14 (Build 19)

## Added
- **Save Recent Screenshots in Clipboard (`ScreenshotHelper.kt` & `ClipboardSettingsScreen`):** Added optional `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` support and a **Save Recent Screenshots** toggle in **Settings → Clipboard** so recent system screenshots (`Power + Volume Down`) appear in the top suggestion bar pill and Clipboard panel with live image thumbnail previews.
- **Manual `↻ Sync` Action in Clipboard Panel:** Added an instant sync button directly in the Clipboard header for OEM devices that throttle background clipboard reads.

## Updated
- **Multi-Stage Android 7–15 Clipboard Sync (`NoxInputMethodService.kt`):** Added `onStartInput()`, `OnWindowFocusChangeListener`, `post` queue dispatch, and staggered focus-settlement retries (`0ms / 140ms / 420ms / 950ms`) with safe HTML/text/URI extraction and listener re-attachment.
- **Gboard-Style Top Suggestion Bar Pill (`TopStripView.kt`):** Extended un-dismissed clipboard suggestion pill visibility window to 15 minutes and gave the 1-tap paste pill priority whenever the input field is idle.
- **2-Column Clipboard Cards Layout (`ToolsPanelHost.kt`):** Replaced `GridLayout` with 2-column `LinearLayout` rows (`weight = 1f`) so single and multiple clipboard cards measure cleanly across all screen sizes.

## Fixed
- **Clipboard Pill Blocked by Stale Next-Word Suggestions:** Reset `lastCommittedWord` when starting a new input session so old next-word bigrams no longer overwrite or hide the Gboard-style clipboard paste pill in an empty field.
- **Copied Text / URLs / Codes Not Appearing in Clipboard or Suggestion Bar:** Fixed premature window-focus clipboard nulls and prevented background capture timestamps from silencing valid un-pasted clips.
