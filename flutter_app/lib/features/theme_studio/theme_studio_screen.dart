import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../design_system/nox_spacing.dart';
import 'theme_preview_card.dart';
import 'theme_studio_models.dart';

/// Screen 5: Theme Studio.
class ThemeStudioScreen extends StatelessWidget {
  const ThemeStudioScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final active = controller.activeTheme;
        return Scaffold(
          appBar: AppBar(title: const Text('Theme Studio')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'LIVE PREVIEW',
                  children: [
                    NoxThemePreviewCard(theme: active),
                    const SizedBox(height: NoxSpacing.sm),
                    NoxStatusRow(
                      label: 'WCAG AA Readability',
                      value: active.meetsWcagAA
                          ? 'Pass (${active.textKeyContrastRatio.toStringAsFixed(1)}:1)'
                          : 'Low contrast',
                      isPositive: active.meetsWcagAA,
                    ),
                  ],
                ),
                NoxSectionCard(
                  title: 'THEME SYNC & PRESETS',
                  children: [
                    SegmentedButton<NoxThemeSyncMode>(
                      segments: const [
                        ButtonSegment(
                            value: NoxThemeSyncMode.system,
                            label: Text('System')),
                        ButtonSegment(
                            value: NoxThemeSyncMode.light,
                            label: Text('Light')),
                        ButtonSegment(
                            value: NoxThemeSyncMode.dark, label: Text('Dark')),
                        ButtonSegment(
                            value: NoxThemeSyncMode.custom,
                            label: Text('Custom')),
                      ],
                      selected: <NoxThemeSyncMode>{
                        controller.settings.themeSyncMode,
                      },
                      onSelectionChanged: (set) {
                        final mode = set.first;
                        controller.updateSetting(
                          'theme_sync_mode',
                          mode.name.toUpperCase(),
                          (s) => s.copyWith(themeSyncMode: mode),
                        );
                      },
                    ),
                    const SizedBox(height: NoxSpacing.md),
                    for (final theme in controller.themes)
                      RadioListTile<String>(
                        contentPadding: EdgeInsets.zero,
                        value: theme.id,
                        groupValue: controller.settings.activeThemeId,
                        title: Text(theme.name),
                        subtitle: Text(theme.isDark ? 'Dark' : 'Light'),
                        onChanged: (id) {
                          if (id == null) return;
                          controller.updateSetting(
                            'active_theme_id',
                            id,
                            (s) => s.copyWith(
                              activeThemeId: id,
                              themeSyncMode: NoxThemeSyncMode.custom,
                            ),
                          );
                        },
                      ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    );
  }
}
