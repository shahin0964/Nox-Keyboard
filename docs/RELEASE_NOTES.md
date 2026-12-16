# Nox Keyboard — Release Notes (v1.0.10)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.10` (`versionCode = 15`)

---

## Added
- **4 Pure 3D Floating Glossy Themes (`3D Crystal Glass`, `3D Liquid Gold`, `3D Ruby Gloss`, `3D Pearl Frost`):** Real 3D extruded keycap walls, floating ambient drop shadow + subtle neon underglow, convex vertical 3D gradient faces, top 46% curved glass mirror reflections, specular rims, and tactile 3D press-down depression physics (`pressDy = 2.2dp`).
- **Gboard-Style Interactive One-Handed, Floating & Resize Modes (`NoxInputMethodService`):**
  - **One-Handed Mode:** Docks keyboard to left or right with an opposite side dock (`◀/▶` Flip Side, `⤢` Expand to Full Width, `⇕` Interactive Resize).
  - **Floating Mode:** Sleek rounded floating card (`88%` width) with a bottom drag handle (`━━━━━━`) to reposition freely across X/Y plus a 1-tap `Dock` button.
  - **Interactive Resize Mode:** Accent frame with live vertical drag handle (`══ Drag ↕ 80%–135% ══`), `Reset` (100%), and `✓ Done` buttons.

## Updated
- **Gboard-Style Four-Square Menu Panels (`ToolsPanelHost`, `NoxInputMethodService`):**
  - **Emoji Panel:** Added bottom `ABC` and `⌫` Backspace bar so you can delete emojis without leaving the picker.
  - **Clipboard Panel:** Upgraded to Gboard-style 2-column 3D pill cards with inline `Pin / 📌 Pinned` and `✕` delete controls.
  - **Text Editing Panel:** Reorganized with 4-way D-Pad (`▲ ◀ Select ▶ ▼`), `⇤ Home`, `End ⇥`, `Select All`, `Copy`, `Cut`, `Paste`, and `⌫`.
  - **Smart Undo:** Deletes the last committed word directly in any app (with `Ctrl+Z` fallback).
- **Version Metadata:** Incremented version to `1.0.10` (`versionCode = 15`).

## Fixed
- **Zero Missed Spacebar & `.` Taps (`NoxCanvasKeyboardView`, `BengaliLayouts`):** Committed `SPACE` immediately on multi-touch rollover so fast two-thumb typing never drops Spacebar taps, switched `findKeyAt()` fallback from center-distance to **nearest-edge distance**, added Spacebar tap-slop (`14dp–22dp`), and widened `.` (`0.9f → 1.1f`) and `,` (`0.9f → 1.0f`) keys.
