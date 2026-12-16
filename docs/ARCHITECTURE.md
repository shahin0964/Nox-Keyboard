# Nox Keyboard — Architecture Overview

## Official Identity

| Property | Value |
| --- | --- |
| Application Name | Nox Keyboard |
| Package Name | `com.nox.keyboard` |
| Organization | Nox Studios |
| Platform | Android (minSdk 24, targetSdk 35, compileSdk 35) |
| Native Stack | Kotlin, Android `InputMethodService`, Native Views, Room, DataStore, WorkManager, Retrofit/OkHttp |
| Companion Stack | Flutter & Dart (Material 3 + Nox Design System Tokens) |
| Architecture | Modular Hybrid Architecture |

## Layered Hybrid Topology

```text
+-------------------------------------------------------------------+
|                  Flutter Companion App (flutter_app/)             |
|   Design System Tokens · Companion Shell · Typed Platform Bridge  |
+---------------------------------+---------------------------------+
                                  | MethodChannel: com.nox.keyboard/bridge
                                  | EventChannel:  com.nox.keyboard/events
+---------------------------------v---------------------------------+
|                    Android Host App (android/app/)                |
|        MainActivity · NoxApplication · NoxServiceContainer        |
+---------------------------------+---------------------------------+
                                  |
     +----------------------------+----------------------------+
     |                                                         |
+----v------------------------+   +----------------------------v----+
|  Native IME & Feature Mods  |   |     Shared Core (android/core)  |
|  :ime · :engine · :themes   |   |  Room · DataStore · WorkManager |
|  :languages · :ai · :voice  |   |  HTTPS REST Client · Config     |
|  :clipboard · :security     |   |  Platform Bridge Contracts      |
+-----------------------------+   +---------------------------------+
```

## Key Architectural Decisions

1. **Native Android Views for IME Rendering:** The `InputMethodService` runs in a strict memory/latency budget and must never boot a Flutter engine just to display keys.
2. **Flutter for Companion Experience:** Settings, onboarding, theme management, and diagnostics live in `flutter_app/` and talk to native Android exclusively through `com.nox.keyboard/bridge`.
3. **Zero Firebase:** All local state uses Room + DataStore, background work uses WorkManager, and future cloud features use a dedicated HTTPS REST API (`backend/openapi/nox-api-v1.yaml`).
4. **Security-First Input Boundary:** `:security` classifies password, PIN, and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields centrally so `:ime`, `:engine`, `:clipboard`, and `:ai` can enforce incognito rules consistently.
