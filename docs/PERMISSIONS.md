# Nox Keyboard — Android Permissions Documentation

Nox Keyboard follows the principle of least privilege and declares only **two** standard Android permissions in `android/app/src/main/AndroidManifest.xml`:

| Permission | When Requested | Purpose | Required for Core Typing? |
| --- | --- | --- | --- |
| `android.permission.INTERNET` | Install-time (normal permission) | Used strictly for optional opt-in features: Tenor GIF/Sticker search, AI Writing Assistant gateway, and optional cloud backup/sync. | **No** — core keyboard works 100% offline. |
| `android.permission.RECORD_AUDIO` | Runtime — **strictly on-demand** via `VoicePermissionActivity` only when the user taps the `🎤` button | Enables Android `SpeechRecognizer` voice-to-text dictation. Never requested at app launch and never active in the background. | **No** — optional voice typing only. |

## Permissions Explicitly NOT Requested

Nox Keyboard does **not** request Contacts, Location, Camera, SMS, Call Logs, Phone State, External Storage, or Accessibility Service permissions.
