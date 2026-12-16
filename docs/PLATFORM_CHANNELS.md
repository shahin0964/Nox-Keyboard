# Nox Keyboard — Platform Channel Protocol

Communication between the Flutter companion app (`flutter_app/`) and native Android (`android/`) uses two dedicated channels:

- **MethodChannel:** `com.nox.keyboard/bridge`
- **EventChannel:** `com.nox.keyboard/events`

## Patch 01 Methods

| Method | Direction | Arguments | Return Type | Implementation |
| --- | --- | --- | --- | --- |
| `getAppIdentity` | Flutter → Native | none | `Map<String, Object>` | Returns `NoxIdentity` constants |
| `getEnvironmentConfig` | Flutter → Native | none | `Map<String, Object>` | Returns active `BuildConfig` environment metadata |
| `getImeRegistrationStatus` | Flutter → Native | none | `Map<String, Object>` | Queries Android `InputMethodManager` & `Settings.Secure` |
| `openSystemImeSettings` | Flutter → Native | none | `Boolean` | Launches `Settings.ACTION_INPUT_METHOD_SETTINGS` |
| `openInputMethodPicker` | Flutter → Native | none | `Boolean` | Invokes `InputMethodManager.showInputMethodPicker()` |

## Synchronization Rule

Any addition or change to channel or method names must be updated simultaneously in:
1. `android/core/src/main/kotlin/com/nox/keyboard/core/bridge/NoxBridgeContract.kt`
2. `flutter_app/lib/core/bridge/nox_platform_channel.dart`
