# Nox Keyboard — Release Notes (v1.0.6)

**Application:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Version:** `1.0.6` (`versionCode = 11`)

---

## Added
- **18 Modern Material Rounded Vector Icons (`res/drawable/ic_tb_*.xml`):** Created crisp, theme-tinted Android Vector Drawables for every single keyboard toolbar and 3-page menu option (`ic_tb_menu`, `ic_tb_close`, `ic_tb_settings`, `ic_tb_translate`, `ic_tb_clipboard`, `ic_tb_mic`, `ic_tb_emoji`, `ic_tb_onehand`, `ic_tb_text_edit`, `ic_tb_share`, `ic_tb_resize`, `ic_tb_floating`, `ic_tb_undo`, `ic_tb_globe`, `ic_tb_sticker`, `ic_tb_symbols`, `ic_tb_theme`, `ic_tb_edit`).

## Updated
- **Modern Top Toolbar & 3-Page Pill Menu Icons (`TopStripView`, `ToolsPanelHost`):** Replaced all legacy Unicode symbols and flat system emojis (`⊞`, `⚙`, `📋`, `🎤`, etc.) with sharp, scalable Material Rounded `ImageView` vector icons tinted cleanly to match every active keyboard theme.
- **Version Metadata:** Incremented version to `1.0.6` (`versionCode = 11`).

## Fixed
- **Crisp Four-Square & Gear Rendering Across All Android Fonts:** Eliminated font-dependent Unicode glyphs (like `⊞` rendering as `田`) by using native Android Vector Drawables.
