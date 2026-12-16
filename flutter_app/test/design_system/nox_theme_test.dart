import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nox_keyboard_companion/design_system/nox_colors.dart';
import 'package:nox_keyboard_companion/design_system/nox_theme.dart';

void main() {
  group('NoxTheme design system foundation', () {
    test('provides distinct light and dark themes with NoxColorTokens', () {
      final light = NoxTheme.light();
      final dark = NoxTheme.dark();

      expect(light.brightness, Brightness.light);
      expect(dark.brightness, Brightness.dark);

      final lightTokens = light.extension<NoxColorTokens>();
      final darkTokens = dark.extension<NoxColorTokens>();

      expect(lightTokens, isNotNull);
      expect(darkTokens, isNotNull);
      expect(lightTokens!.background, isNot(darkTokens!.background));
    });
  });
}
