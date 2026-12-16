import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nox_keyboard_companion/features/theme_studio/theme_studio_models.dart';

void main() {
  group('NoxThemeModel Theme Studio', () {
    test('verifies WCAG AA contrast and JSON import/export round-trip', () {
      const dark = NoxThemeModel(
        id: 'nox_dark',
        name: 'Nox Dark',
        isDark: true,
        backgroundColor: Color(0xFF0B0E14),
        keyPrimaryColor: Color(0xFF1E2636),
        keySecondaryColor: Color(0xFF151B26),
        accentColor: Color(0xFF60A5FA),
        textPrimaryColor: Color(0xFFF8FAFC),
        borderColor: Color(0xFF263042),
      );

      expect(dark.meetsWcagAA, isTrue);

      final exported = dark.toExportJson();
      final imported = NoxThemeModel.tryImportJson(exported);
      expect(imported, isNotNull);
      expect(imported!.name, 'Nox Dark');
      expect(NoxThemeModel.tryImportJson('{bad json'), isNull);
    });
  });
}
