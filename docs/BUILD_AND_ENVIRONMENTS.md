# Nox Keyboard — Build & Environment Configuration

## Prerequisites

- **JDK:** 17
- **Gradle:** 8.11.1 (configured via `android/gradle/wrapper/gradle-wrapper.properties`)
- **Android SDK:** API 35 (`compileSdk=35`, `targetSdk=35`, `minSdk=24`)
- **Flutter SDK:** `>=3.24.0` (Dart `>=3.5.0`)

## Environments (`dev` vs `prod`)

The package name (`com.nox.keyboard`) remains identical across all variants.

| Variant | Environment | API Base URL | Verbose Logging |
| --- | --- | --- | --- |
| `devDebug` / `devRelease` | `dev` | `https://dev-api.noxstudios.io/v1/` | Enabled |
| `prodDebug` / `prodRelease` | `prod` | `https://api.noxstudios.io/v1/` | Disabled |

## Common Commands

```bash
# Flutter companion verification
cd flutter_app
flutter pub get
flutter analyze
flutter test

# Android verification (from android/)
./gradlew :core:testDebugUnitTest :security:testDebugUnitTest :themes:testDebugUnitTest
./gradlew assembleDevDebug
./gradlew assembleProdRelease

# Cross-layer foundation verification (runs anywhere with Python 3)
python3 tests/verify_foundation.py
```

## Release Signing

Place `android/key.properties` locally (ignored by Git) with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`. Release builds automatically bind to the `release` signing config when `key.properties` is present.
