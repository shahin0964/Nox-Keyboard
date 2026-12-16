# Nox Keyboard — Release v1.0.12 (Build 17)

## Added
- **Private Vercel Admin Panel (`admin-panel/`):** Complete serverless web dashboard + secure API (`/api/admin/login`, `/api/admin/themes`, `/api/admin/codes`, `/api/admin/notice`, `/api/public/config`, `/api/public/redeem`) with Vercel KV / Upstash Redis persistence and server-side `ADMIN_PASSWORD` protection.
- **Live Cloud Themes Receiver (`CloudThemeRepository.kt`):** Automatically syncs over-the-air Cloud Themes published from your Admin Panel and caches them locally for offline use without needing an app update.
- **Pro Membership Redeem Code Dialog:** Unlock Pro Cloud Themes inside Theme Studio using `NOX-PRO-XXXX` voucher codes generated from the Admin Panel.
- **4 Live Interactive 3D Themes Visible in Theme Studio:** Added **Spider-Verse 3D**, **Galaxy Matrix 3D**, **Sakura Breeze 3D**, and **Lightning Storm 3D** cards directly at the top of Theme Studio.

## Updated
- **CI Build Configuration:** Added optional `CLOUD_API_URL` secret injection into `BuildConfig.CLOUD_API_URL` for connecting your deployed Vercel Admin Panel URL securely.
- **Theme Resolver:** `NoxThemeCatalog.resolve()` now resolves `cloud_*` themes seamlessly from local offline cache.

## Fixed
- **Theme Studio Grid Alignment:** Added symmetrical layout spacing when an odd number of 3D/Cloud themes appear in the 2-column grid.
