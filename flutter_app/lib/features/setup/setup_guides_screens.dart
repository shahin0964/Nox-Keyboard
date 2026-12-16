import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../design_system/nox_spacing.dart';

/// Screen 2: Enable Keyboard Guide.
class EnableKeyboardGuideScreen extends StatelessWidget {
  const EnableKeyboardGuideScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final enabled = controller.imeStatus?.isEnabledInSystem;
        return Scaffold(
          appBar: AppBar(title: const Text('Enable Nox Keyboard')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'STEP 1 · SYSTEM SETTINGS',
                  children: [
                    NoxStatusRow(
                      label: 'Current Status',
                      value: enabled == null
                          ? 'Native host required'
                          : (enabled ? 'Enabled' : 'Not enabled'),
                      isPositive: enabled,
                    ),
                    const SizedBox(height: NoxSpacing.sm),
                    const Text(
                      '1. Tap "Open Android Keyboard Settings" below.\n'
                      '2. Toggle ON "Nox Keyboard".\n'
                      '3. Return here and tap Refresh to verify.',
                    ),
                    const SizedBox(height: NoxSpacing.md),
                    FilledButton(
                      onPressed: controller.openSystemImeSettings,
                      child: const Text('Open Android Keyboard Settings'),
                    ),
                    const SizedBox(height: NoxSpacing.xs),
                    OutlinedButton(
                      onPressed: controller.refreshFromNative,
                      child: const Text('Refresh Status'),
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

/// Screen 3: Set Default Keyboard Guide.
class SetDefaultKeyboardGuideScreen extends StatelessWidget {
  const SetDefaultKeyboardGuideScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final selected = controller.imeStatus?.isSelectedAsDefault;
        return Scaffold(
          appBar: AppBar(title: const Text('Set Default Keyboard')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'STEP 2 · SELECT INPUT METHOD',
                  children: [
                    NoxStatusRow(
                      label: 'Default Keyboard',
                      value: selected == null
                          ? 'Native host required'
                          : (selected ? 'Nox Keyboard' : 'Other keyboard'),
                      isPositive: selected,
                    ),
                    const SizedBox(height: NoxSpacing.sm),
                    const Text(
                      '1. Tap "Open Input Method Picker" below.\n'
                      '2. Choose "Nox Keyboard" from the system dialog.\n'
                      '3. Nox Keyboard will now appear in all apps.',
                    ),
                    const SizedBox(height: NoxSpacing.md),
                    FilledButton(
                      onPressed: controller.openInputMethodPicker,
                      child: const Text('Open Input Method Picker'),
                    ),
                    const SizedBox(height: NoxSpacing.xs),
                    OutlinedButton(
                      onPressed: controller.refreshFromNative,
                      child: const Text('Refresh Status'),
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
