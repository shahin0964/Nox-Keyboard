import 'package:flutter/material.dart';

/// Minimal premium color token palette for Nox Keyboard.
/// Synchronized 1:1 with `android/themes/.../NoxThemeTokens.kt`.
@immutable
class NoxColorTokens extends ThemeExtension<NoxColorTokens> {
  const NoxColorTokens({
    required this.background,
    required this.surface,
    required this.surfaceElevated,
    required this.keyPrimary,
    required this.keySecondary,
    required this.accent,
    required this.textPrimary,
    required this.textSecondary,
    required this.borderSubtle,
    required this.success,
    required this.warning,
    required this.danger,
  });

  final Color background;
  final Color surface;
  final Color surfaceElevated;
  final Color keyPrimary;
  final Color keySecondary;
  final Color accent;
  final Color textPrimary;
  final Color textSecondary;
  final Color borderSubtle;
  final Color success;
  final Color warning;
  final Color danger;

  static const NoxColorTokens light = NoxColorTokens(
    background: Color(0xFFF5F6F8),
    surface: Color(0xFFFFFFFF),
    surfaceElevated: Color(0xFFECEEF2),
    keyPrimary: Color(0xFFFFFFFF),
    keySecondary: Color(0xFFE3E7EE),
    accent: Color(0xFF2563EB),
    textPrimary: Color(0xFF0F172A),
    textSecondary: Color(0xFF475569),
    borderSubtle: Color(0xFFDCE1EB),
    success: Color(0xFF16A34A),
    warning: Color(0xFFD97706),
    danger: Color(0xFFDC2626),
  );

  static const NoxColorTokens dark = NoxColorTokens(
    background: Color(0xFF0B0E14),
    surface: Color(0xFF131822),
    surfaceElevated: Color(0xFF1C2331),
    keyPrimary: Color(0xFF1E2636),
    keySecondary: Color(0xFF151B26),
    accent: Color(0xFF60A5FA),
    textPrimary: Color(0xFFF8FAFC),
    textSecondary: Color(0xFF94A3B8),
    borderSubtle: Color(0xFF263042),
    success: Color(0xFF22C55E),
    warning: Color(0xFFF59E0B),
    danger: Color(0xFFEF4444),
  );

  @override
  NoxColorTokens copyWith({
    Color? background,
    Color? surface,
    Color? surfaceElevated,
    Color? keyPrimary,
    Color? keySecondary,
    Color? accent,
    Color? textPrimary,
    Color? textSecondary,
    Color? borderSubtle,
    Color? success,
    Color? warning,
    Color? danger,
  }) {
    return NoxColorTokens(
      background: background ?? this.background,
      surface: surface ?? this.surface,
      surfaceElevated: surfaceElevated ?? this.surfaceElevated,
      keyPrimary: keyPrimary ?? this.keyPrimary,
      keySecondary: keySecondary ?? this.keySecondary,
      accent: accent ?? this.accent,
      textPrimary: textPrimary ?? this.textPrimary,
      textSecondary: textSecondary ?? this.textSecondary,
      borderSubtle: borderSubtle ?? this.borderSubtle,
      success: success ?? this.success,
      warning: warning ?? this.warning,
      danger: danger ?? this.danger,
    );
  }

  @override
  NoxColorTokens lerp(ThemeExtension<NoxColorTokens>? other, double t) {
    if (other is! NoxColorTokens) return this;
    return NoxColorTokens(
      background: Color.lerp(background, other.background, t) ?? background,
      surface: Color.lerp(surface, other.surface, t) ?? surface,
      surfaceElevated:
          Color.lerp(surfaceElevated, other.surfaceElevated, t) ??
              surfaceElevated,
      keyPrimary: Color.lerp(keyPrimary, other.keyPrimary, t) ?? keyPrimary,
      keySecondary:
          Color.lerp(keySecondary, other.keySecondary, t) ?? keySecondary,
      accent: Color.lerp(accent, other.accent, t) ?? accent,
      textPrimary: Color.lerp(textPrimary, other.textPrimary, t) ?? textPrimary,
      textSecondary:
          Color.lerp(textSecondary, other.textSecondary, t) ?? textSecondary,
      borderSubtle:
          Color.lerp(borderSubtle, other.borderSubtle, t) ?? borderSubtle,
      success: Color.lerp(success, other.success, t) ?? success,
      warning: Color.lerp(warning, other.warning, t) ?? warning,
      danger: Color.lerp(danger, other.danger, t) ?? danger,
    );
  }
}
