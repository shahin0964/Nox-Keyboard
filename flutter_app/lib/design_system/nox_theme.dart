import 'package:flutter/material.dart';

import 'nox_colors.dart';
import 'nox_spacing.dart';
import 'nox_typography.dart';

/// Polished Light and Dark Material 3 themes built on [NoxColorTokens] (Patch 17).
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

    final textTheme = NoxTypography.buildTextTheme(
      primaryColor: tokens.textPrimary,
      secondaryColor: tokens.textSecondary,
    );

    return ThemeData(
      useMaterial3: true,
      brightness: brightness,
      colorScheme: colorScheme,
      scaffoldBackgroundColor: tokens.background,
      textTheme: textTheme,
      appBarTheme: AppBarTheme(
        backgroundColor: tokens.background,
        foregroundColor: tokens.textPrimary,
        elevation: 0,
        scrolledUnderElevation: 0,
        centerTitle: false,
        titleTextStyle: textTheme.headlineSmall?.copyWith(fontSize: 20),
      ),
      cardTheme: CardThemeData(
        color: tokens.surface,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(NoxRadius.lg),
          side: BorderSide(color: tokens.borderSubtle, width: 1),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          backgroundColor: tokens.accent,
          foregroundColor: Colors.white,
          minimumSize: const Size(0, 46),
          padding: const EdgeInsets.symmetric(
            horizontal: NoxSpacing.md,
            vertical: NoxSpacing.sm,
          ),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(NoxRadius.md),
          ),
          textStyle: const TextStyle(fontSize: 14, fontWeight: FontWeight.w600),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          foregroundColor: tokens.textPrimary,
          minimumSize: const Size(0, 46),
          side: BorderSide(color: tokens.borderSubtle),
          padding: const EdgeInsets.symmetric(
            horizontal: NoxSpacing.md,
            vertical: NoxSpacing.sm,
          ),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(NoxRadius.md),
          ),
          textStyle: const TextStyle(fontSize: 14, fontWeight: FontWeight.w600),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: tokens.surfaceElevated,
        contentPadding: const EdgeInsets.symmetric(
          horizontal: NoxSpacing.md,
          vertical: NoxSpacing.sm,
        ),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(NoxRadius.md),
          borderSide: BorderSide(color: tokens.borderSubtle),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(NoxRadius.md),
          borderSide: BorderSide(color: tokens.borderSubtle),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(NoxRadius.md),
          borderSide: BorderSide(color: tokens.accent, width: 1.5),
        ),
      ),
      dividerTheme: DividerThemeData(
        color: tokens.borderSubtle,
        thickness: 1,
        space: 1,
      ),
      listTileTheme: ListTileThemeData(
        iconColor: tokens.accent,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(NoxRadius.md),
        ),
      ),
      extensions: <ThemeExtension<dynamic>>[tokens],
    );
  }
}
