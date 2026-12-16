# Nox Keyboard — Automated Test Infrastructure

## Test Layers

1. **Cross-Layer Foundation Validator (`tests/verify_foundation.py`):**
   Verifies package identity (`com.nox.keyboard`), modular Gradle structure, Platform Channel parity, Light/Dark design token parity, XML/JSON syntax, and strict zero-Firebase compliance.
2. **Android JVM Unit Tests (`android/*/src/test/kotlin/`):**
   Tests identity constants, HTTPS enforcement, `InputSecurityPolicy` password/incognito detection, and `NoxDesignTokens`.
3. **Flutter Unit & Platform Channel Tests (`flutter_app/test/`):**
   Tests `AppIdentity`, `AppConfig`, `NoxPlatformBridge`, and `NoxTheme`.

## Running the Cross-Layer Validator

```bash
python3 tests/verify_foundation.py
```
