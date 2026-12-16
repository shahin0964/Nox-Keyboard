/// Official immutable project identity for Nox Keyboard.
/// Must stay synchronized with `android/core/.../NoxIdentity.kt`.
abstract final class AppIdentity {
  static const String applicationName = 'Nox Keyboard';
  static const String packageName = 'com.nox.keyboard';
  static const String organization = 'Nox Studios';
  static const String imeServiceClass =
      'com.nox.keyboard.ime.KeyboardService';
}
