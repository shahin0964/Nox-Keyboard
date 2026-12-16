# Nox Keyboard — Module Catalog

| Module | Gradle Path | Namespace | Responsibility |
| --- | --- | --- | --- |
| Application Host | `:app` | `com.nox.keyboard` | Application entry point, `AndroidManifest.xml`, DI container, flavor configs (`dev`/`prod`), Platform Channel implementation |
| Core Foundation | `:core` | `com.nox.keyboard.core` | Identity constants, environment config, Room DB foundation, DataStore wrapper, WorkManager scheduler, HTTPS Retrofit/OkHttp client, bridge contracts |
| System IME | `:ime` | `com.nox.keyboard.ime` | `NoxInputMethodService` lifecycle skeleton & native view container |
| Typing Engine | `:engine` | `com.nox.keyboard.engine` | Input events, composing state, and typing engine contracts |
| Languages | `:languages` | `com.nox.keyboard.languages` | Language descriptor models & layout registry contracts |
| Themes | `:themes` | `com.nox.keyboard.themes` | Native Android View Light/Dark palette tokens synchronized with Flutter |
| AI Assistant | `:ai` | `com.nox.keyboard.ai` | Privacy-aware opt-in AI assistance contracts |
| Clipboard | `:clipboard` | `com.nox.keyboard.clipboard` | Local clipboard history records & repository contracts |
| Voice Input | `:voice` | `com.nox.keyboard.voice` | Voice dictation session states & controller contracts |
| Security | `:security` | `com.nox.keyboard.security` | Sensitive field & incognito policy (`InputSecurityPolicy`) + AndroidX Security Crypto foundation |
| Flutter Companion | `flutter_app/` | `com.nox.keyboard.companion` | Companion application, design system tokens, and typed Platform Channel client |
