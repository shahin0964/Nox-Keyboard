import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/companion_routes.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../core/constants/app_identity.dart';
import '../../design_system/nox_icons.dart';
import '../../design_system/nox_spacing.dart';

/// Screen 1: Home Dashboard.
/// Displays real native IME registration status, active language, active theme,
/// quick settings, honest AI availability, and non-duplicated navigation shortcuts.
class HomeDashboardScreen extends StatelessWidget {
  const HomeDashboardScreen({
    super.key,
    required this.controller,
  });

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final status = controller.imeStatus;
        final isConnected =
            controller.connectionState == BridgeConnectionState.connected;
        final isLoading =
            controller.connectionState == BridgeConnectionState.loading;

        final enabledText = isLoading
            ? 'Checking…'
            : (isConnected && status != null)
                ? (status.isEnabledInSystem ? 'Enabled' : 'Not enabled')
                : 'Native host required';

        final defaultText = isLoading
            ? 'Checking…'
            : (isConnected && status != null)
                ? (status.isSelectedAsDefault ? 'Selected' : 'Not selected')
                : 'Native host required';

        return Scaffold(
          appBar: AppBar(
            title: const Text(AppIdentity.applicationName),
            actions: [
              IconButton(
                tooltip: 'Refresh status',
                icon: const Icon(Icons.refresh_rounded),
                onPressed: controller.refreshFromNative,
              ),
            ],
          ),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'KEYBOARD STATUS',
                  children: [
                    NoxStatusRow(
                      label: 'System Keyboard Enabled',
                      value: enabledText,
                      isPositive: isConnected ? status?.isEnabledInSystem : null,
                    ),
                    NoxStatusRow(
                      label: 'Default Input Method',
                      value: defaultText,
                      isPositive:
                          isConnected ? status?.isSelectedAsDefault : null,
                    ),
                    NoxStatusRow(
                      label: 'Current Language',
                      value: controller.settings.activeLocale,
                    ),
                    NoxStatusRow(
                      label: 'Active Theme',
                      value: controller.activeTheme.name,
                    ),
                    const NoxStatusRow(
                      label: 'AI Assistant',
                      value: 'Not configured',
                    ),
                    const SizedBox(height: NoxSpacing.sm),
                    Wrap(
                      spacing: NoxSpacing.xs,
                      runSpacing: NoxSpacing.xs,
                      children: [
                        FilledButton.tonal(
                          onPressed: () => Navigator.pushNamed(
                            context,
                            CompanionRoutes.enableGuide,
                          ),
                          child: const Text('Enable Guide'),
                        ),
                        FilledButton.tonal(
                          onPressed: () => Navigator.pushNamed(
                            context,
                            CompanionRoutes.defaultGuide,
                          ),
                          child: const Text('Set Default Guide'),
                        ),
                      ],
                    ),
                  ],
                ),
                NoxSectionCard(
                  title: 'QUICK SETTINGS',
                  children: [
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Autocorrection'),
                      value: controller.settings.autocorrect,
                      onChanged: (v) => controller.updateSetting(
                        'autocorrect_enabled',
                        v,
                        (s) => s.copyWith(autocorrect: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Swipe Typing'),
                      value: controller.settings.swipeTyping,
                      onChanged: (v) => controller.updateSetting(
                        'swipe_typing_enabled',
                        v,
                        (s) => s.copyWith(swipeTyping: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Number Row'),
                      value: controller.settings.showNumberRow,
                      onChanged: (v) => controller.updateSetting(
                        'show_number_row',
                        v,
                        (s) => s.copyWith(showNumberRow: v),
                      ),
                    ),
                  ],
                ),
                NoxSectionCard(
                  title: 'KEYBOARD MANAGEMENT',
                  children: [
                    _navTile(context, NoxIcons.language, 'Language Manager',
                        CompanionRoutes.languages),
                    _navTile(context, NoxIcons.palette, 'Theme Studio',
                        CompanionRoutes.themeStudio),
                    _navTile(context, NoxIcons.settings, 'Typing Preferences',
                        CompanionRoutes.typingPreferences),
                    _navTile(context, Icons.menu_book_outlined,
                        'Dictionary Manager', CompanionRoutes.dictionary),
                    _navTile(context, Icons.bolt_rounded, 'Text Shortcuts',
                        CompanionRoutes.shortcuts),
                    _navTile(context, NoxIcons.clipboard, 'Clipboard Settings',
                        CompanionRoutes.clipboard),
                    _navTile(context, NoxIcons.voice, 'Voice Typing Settings',
                        CompanionRoutes.voice),
                    _navTile(context, Icons.auto_awesome_outlined,
                        'AI Assistant Settings', CompanionRoutes.aiSettings),
                  ],
                ),
                NoxSectionCard(
                  title: 'PRIVACY, INSIGHTS & APP',
                  children: [
                    _navTile(context, NoxIcons.security, 'Privacy & Security',
                        CompanionRoutes.privacySecurity),
                    _navTile(context, Icons.bar_chart_rounded,
                        'Typing Statistics', CompanionRoutes.statistics),
                    _navTile(context, Icons.cloud_outlined, 'Account & Cloud',
                        CompanionRoutes.accountCloud),
                    _navTile(context, Icons.workspace_premium_outlined,
                        'Subscription Settings', CompanionRoutes.subscription),
                    _navTile(context, Icons.info_outline_rounded,
                        'About Nox Keyboard', CompanionRoutes.about),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    );
  }

  Widget _navTile(
    BuildContext context,
    IconData icon,
    String title,
    String route,
  ) {
    return ListTile(
      contentPadding: EdgeInsets.zero,
      leading: Icon(icon),
      title: Text(title),
      trailing: const Icon(Icons.chevron_right_rounded),
      onTap: () => Navigator.pushNamed(context, route),
    );
  }
}
