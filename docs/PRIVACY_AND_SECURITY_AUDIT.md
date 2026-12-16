# Nox Keyboard — Privacy & Security Audit Report (Patch 14)

**Application:** Nox Keyboard (`com.nox.keyboard`)  
**Organization:** Nox Studios  
**Scope:** Native Android IME (`android/`), Flutter Companion (`flutter_app/`), Modular Backend (`backend/`).

---

## 1. Audited Protections (Verified)

| Area | Control Implemented | Status |
| --- | --- | --- |
| Sensitive Input Fields | `InputSecurityPolicy.isSensitiveInputType` blocks predictions, learning, swipe, voice, clipboard capture, and AI in Password/PIN/`IME_FLAG_NO_PERSONALIZED_LEARNING` fields | Verified |
| Typed-Text Logging | Automated regex scan across all Kotlin IME/Engine/Languages/Clipboard/Voice/AI/Themes modules confirms zero `Log.*` / `println` calls | Verified |
| Local Secrets Storage | `SecurePreferenceStore` uses AndroidX `EncryptedSharedPreferences` + Keystore `MasterKey` (AES256-GCM) | Verified |
| Backup Hardening | `android:allowBackup="false"`, `backup_rules.xml`, and `data_extraction_rules.xml` exclude all Room DBs, SharedPreferences, and DataStore | Verified |
| Network Security | `network_security_config.xml` (`cleartextTrafficPermitted="false"`), OkHttp `ConnectionSpec.MODERN_TLS`, `Authorization` & `Cookie` headers redacted in debug logging | Verified |
| Exported Components | Only `MainActivity` (LAUNCHER) and `KeyboardService` (`BIND_INPUT_METHOD`) are exported; `VoicePermissionActivity` is `exported="false"` | Verified |
| Permissions Audit | Only `INTERNET` and on-demand `RECORD_AUDIO` (never requested at startup); zero contacts, location, SMS, camera, or storage permissions | Verified |
| Third-Party SDKs | Zero Firebase, zero Ad SDKs, zero analytics/crash trackers | Verified |
| Resource Validation | `ResourceIntegrityValidator` enforces size caps, rejects path traversal (`..`, `file://`, `/data/`) on imported themes & background images, and validates language pack metadata | Verified |
| Clipboard Privacy | Opt-in only (`historyEnabled = false` by default), Android 13+ `EXTRA_IS_SENSITIVE` check, Luhn card/JWT/PEM/OTP filtering, configurable retention | Verified |
| AI Privacy | Explicit user action only, `X-Nox-No-Retain: true`, server-side API keys only, explicit Replace/Insert/Copy confirmation | Verified |
| Cloud Data Deletion | `DELETE /v1/account` cascades across `users`, `refresh_tokens`, `password_reset_tokens`, `devices`, `backups`, `sync_state`, `entitlements` | Verified |

---

## 2. Unresolved Risks & Recommendations (Honest Disclosure)

1. **AndroidX Security Crypto Alpha Deprecation:** `androidx.security:security-crypto:1.1.0-alpha06` is currently used for `EncryptedSharedPreferences`. Before Google Play production release, evaluate migrating to direct Android Keystore + Tink AEAD (`com.google.crypto.tink`) so no alpha artifact ships in production.
2. **SQLite Database Encryption at Rest:** `nox_clipboard.db` and `nox_keyboard.db` rely on Android's File-Based Encryption (FBE) and `allowBackup="false"`. For elevated threat models on rooted devices, consider SQLCipher or per-record Keystore encryption for clipboard text in a future hardening pass.
3. **Automated Dependency CVE Scanning (SCA):** Local Termux environment lacks Gradle/Flutter SDKs, so live OWASP Dependency-Check / `flutter pub outdated` / GitHub Dependabot scans must be executed in CI before release.
4. **Backend Transport & Deployment Hardening:** Patch 13 implements the modular backend logic and unit/integration tests; production deployment requires a TLS-terminating reverse proxy (HTTPS/TLS 1.3), PostgreSQL migration with least-privilege DB roles, persistent Redis-backed rate limiting, and external penetration testing.
