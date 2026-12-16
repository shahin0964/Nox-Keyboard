import 'package:flutter/material.dart';

import 'nox_colors.dart';
import 'nox_spacing.dart';
import 'nox_typography.dart';

/// Light and Dark Material 3 themes built on [NoxColorTokens].
abstract final class NoxTheme {
  static ThemeData light() => _build(
        brightness: Brightness.light,
        tokens: NoxColorTokens.light,
      );

  static ThemeData dark() => _build(
        brightness: Brightness.dark,
        tokens: NoxColorTokens.dark,
      );

  static ThemeData _build({
    required Brightness brightness,
    required NoxColorTokens tokens,
  }) {
    final colorScheme = ColorScheme(
      brightness: brightness,
      primary: tokens.accent,
      onPrimary: Colors.white,
      secondary: tokens.surfaceElevated,
      onSecondary: tokens.textPrimary,
      error: tokens.danger,
      onError: Colors.white,
      surface: tokens.surface,
      onSurface: tokens.textPrimary,
      outline: tokens.borderSubtle,
    );

    return ThemeData(
      useMaterial3: true,
      brightness: brightness,
      colorScheme: colorScheme,
      scaffoldBackgroundColor: tokens.background,
      textTheme: NoxTypography.buildTextTheme(
        primaryColor: tokens.textPrimary,
        secondaryColor: tokens.textSecondary,
      ),
      cardTheme: CardThemeData(
        color: tokens.surface,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(NoxRadius.lg),
          side: BorderSide(color: tokens.borderSubtle),
        ),
      ),
      extensions: <ThemeExtension<dynamic>>[tokens],
    );
  }
}
