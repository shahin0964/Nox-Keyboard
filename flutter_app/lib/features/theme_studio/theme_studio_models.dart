import 'dart:convert';
import 'dart:math' as math;

import 'package:flutter/material.dart';

enum NoxThemeSyncMode { system, light, dark, custom }

enum NoxKeyShape {
  sharp(2),
  softSquare(6),
  rounded(10),
  pill(22);

  const NoxKeyShape(this.cornerRadius);
  final double cornerRadius;
}

/// Companion-side mirror of Android's `NoxThemeSpec` with JSON import/export
/// and WCAG 2.1 contrast verification.
@immutable
class NoxThemeModel {
  const NoxThemeModel({
    this.schemaVersion = 1,
    required this.id,
    required this.name,
    required this.isDark,
    this.isBuiltIn = false,
    required this.backgroundColor,
    required this.keyPrimaryColor,
    required this.keySecondaryColor,
    required this.accentColor,
    required this.textPrimaryColor,
    required this.borderColor,
    this.keyShape = NoxKeyShape.rounded,
    this.showKeyBorders = true,
    this.keyOpacity = 1.0,
    this.keyboardHeightScale = 1.0,
    this.keyLabelScale = 1.0,
  });

  final int schemaVersion;
  final String id;
  final String name;
  final bool isDark;
  final bool isBuiltIn;
  final Color backgroundColor;
  final Color keyPrimaryColor;
  final Color keySecondaryColor;
  final Color accentColor;
  final Color textPrimaryColor;
  final Color borderColor;
  final NoxKeyShape keyShape;
  final bool showKeyBorders;
  final double keyOpacity;
  final double keyboardHeightScale;
  final double keyLabelScale;

  double get textKeyContrastRatio {
    final l1 = textPrimaryColor.computeLuminance();
    final l2 = keyPrimaryColor.computeLuminance();
    return (math.max(l1, l2) + 0.05) / (math.min(l1, l2) + 0.05);
  }

  bool get meetsWcagAA => textKeyContrastRatio >= 4.5;

  String toExportJson() => jsonEncode(<String, Object>{
        'schemaVersion': schemaVersion,
        'id': id,
        'name': name,
        'isDark': isDark,
        'backgroundArgb': backgroundColor.toARGB32(),
        'keyPrimaryArgb': keyPrimaryColor.toARGB32(),
        'keySecondaryArgb': keySecondaryColor.toARGB32(),
        'accentArgb': accentColor.toARGB32(),
        'textPrimaryArgb': textPrimaryColor.toARGB32(),
        'borderSubtleArgb': borderColor.toARGB32(),
        'keyShape': keyShape.name,
        'showKeyBorders': showKeyBorders,
        'keyOpacity': keyOpacity.clamp(0.25, 1.0),
        'keyboardHeightScale': keyboardHeightScale.clamp(0.85, 1.25),
        'keyLabelScale': keyLabelScale.clamp(0.85, 1.30),
      });

  static NoxThemeModel? tryImportJson(String raw) {
    try {
      final decoded = jsonDecode(raw) as Map<String, dynamic>;
      if ((decoded['schemaVersion'] as int?) != 1) return null;
      final name = (decoded['name'] as String?)?.trim() ?? '';
      if (name.isEmpty) return null;

      return NoxThemeModel(
        id: (decoded['id'] as String?) ?? 'imported_theme',
        name: name,
        isDark: (decoded['isDark'] as bool?) ?? true,
        backgroundColor: Color((decoded['backgroundArgb'] as int?) ?? 0xFF0B0E14),
        keyPrimaryColor: Color((decoded['keyPrimaryArgb'] as int?) ?? 0xFF1E2636),
        keySecondaryColor:
            Color((decoded['keySecondaryArgb'] as int?) ?? 0xFF151B26),
        accentColor: Color((decoded['accentArgb'] as int?) ?? 0xFF60A5FA),
        textPrimaryColor:
            Color((decoded['textPrimaryArgb'] as int?) ?? 0xFFF8FAFC),
        borderColor: Color((decoded['borderSubtleArgb'] as int?) ?? 0xFF263042),
        showKeyBorders: (decoded['showKeyBorders'] as bool?) ?? true,
        keyOpacity:
            ((decoded['keyOpacity'] as num?)?.toDouble() ?? 1.0).clamp(0.25, 1.0),
        keyboardHeightScale:
            ((decoded['keyboardHeightScale'] as num?)?.toDouble() ?? 1.0)
                .clamp(0.85, 1.25),
        keyLabelScale:
            ((decoded['keyLabelScale'] as num?)?.toDouble() ?? 1.0)
                .clamp(0.85, 1.30),
      );
    } catch (_) {
      return null;
    }
  }
}
