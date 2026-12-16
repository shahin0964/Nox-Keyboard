import 'package:flutter/material.dart';

import '../../design_system/nox_spacing.dart';
import 'theme_studio_models.dart';

/// Live keyboard theme preview widget rendering actual key shapes, borders,
/// opacity, typography scaling, and colors from [NoxThemeModel].
class NoxThemePreviewCard extends StatelessWidget {
  const NoxThemePreviewCard({
    super.key,
    required this.theme,
  });

  final NoxThemeModel theme;

  static const List<List<String>> _previewRows = <List<String>>[
    <String>['Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P'],
    <String>['A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L'],
    <String>['⇧', 'Z', 'X', 'C', 'V', 'B', 'N', 'M', '⌫'],
  ];

  @override
  Widget build(BuildContext context) {
    final keyHeight = 36 * theme.keyboardHeightScale;

    return Container(
      padding: const EdgeInsets.all(NoxSpacing.sm),
      decoration: BoxDecoration(
        color: theme.backgroundColor,
        borderRadius: BorderRadius.circular(NoxRadius.lg),
        border: Border.all(color: theme.borderColor),
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          for (final row in _previewRows)
            Padding(
              padding: const EdgeInsets.only(bottom: NoxSpacing.xxs),
              child: Row(
                children: [
                  for (final label in row)
                    Expanded(
                      child: Container(
                        height: keyHeight,
                        margin: const EdgeInsets.symmetric(horizontal: 2),
                        alignment: Alignment.center,
                        decoration: BoxDecoration(
                          color: (label == '⇧' || label == '⌫'
                                  ? theme.keySecondaryColor
                                  : theme.keyPrimaryColor)
                              .withValues(alpha: theme.keyOpacity),
                          borderRadius:
                              BorderRadius.circular(theme.keyShape.cornerRadius),
                          border: theme.showKeyBorders
                              ? Border.all(color: theme.borderColor)
                              : null,
                        ),
                        child: Text(
                          label,
                          style: TextStyle(
                            color: theme.textPrimaryColor,
                            fontSize: 14 * theme.keyLabelScale,
                            fontWeight: FontWeight.w500,
                          ),
                        ),
                      ),
                    ),
                ],
              ),
            ),
          const SizedBox(height: NoxSpacing.xxs),
          Row(
            children: [
              Expanded(
                flex: 4,
                child: Container(
                  height: keyHeight,
                  alignment: Alignment.center,
                  decoration: BoxDecoration(
                    color: theme.keyPrimaryColor
                        .withValues(alpha: theme.keyOpacity),
                    borderRadius:
                        BorderRadius.circular(theme.keyShape.cornerRadius),
                    border: theme.showKeyBorders
                        ? Border.all(color: theme.borderColor)
                        : null,
                  ),
                  child: Text(
                    theme.name,
                    style: TextStyle(
                      color: theme.textPrimaryColor,
                      fontSize: 12 * theme.keyLabelScale,
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 4),
              Expanded(
                flex: 2,
                child: Container(
                  height: keyHeight,
                  alignment: Alignment.center,
                  decoration: BoxDecoration(
                    color: theme.accentColor,
                    borderRadius:
                        BorderRadius.circular(theme.keyShape.cornerRadius),
                  ),
                  child: Text(
                    'Done',
                    style: TextStyle(
                      color: Colors.white,
                      fontSize: 12 * theme.keyLabelScale,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
