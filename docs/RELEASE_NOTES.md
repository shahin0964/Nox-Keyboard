# Nox Keyboard — Release v1.0.13 (Build 18)

## Added
- **Live Cloud Admin Connection (`CLOUD_API_URL` Baked In):** Connected Nox Keyboard production `.aab` directly to your live Vercel Admin Panel (`https://nox-keyboard-admin.vercel.app`) via secure GitHub Actions Secret so Cloud Themes and Pro Redeem Codes sync automatically.
- **Theme File Upload (`.json` / `.noxtheme`) in Admin Panel:** Upload single theme JSON files or multi-theme packs directly from your phone to publish them live to all Nox Keyboard users with zero app updates, plus 1-click `.json` export for any theme.

## Updated
- **Admin Themes API (`/api/admin/themes`):** Upgraded to support both single-theme and batch multi-theme JSON uploads with automatic `cloud_` ID normalization.

## Fixed
- **Cloud Theme ID Consistency:** Ensured uploaded theme files always carry the `cloud_` prefix so Nox Keyboard resolves and caches them cleanly offline.
