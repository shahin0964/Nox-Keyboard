import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/companion_routes.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../core/constants/app_identity.dart';
import '../../design_system/nox_colors.dart';
import '../../design_system/nox_icons.dart';
import '../../design_system/nox_spacing.dart';

/// Redesigned minimal premium Home Dashboard (Patch 17).
class HomeDashboardScreen extends StatelessWidget {
  const HomeDashboardScreen({
    super.key,
    required this.controller,
  });

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    final tokens = Theme.of(context).extension<NoxColorTokens>() ??
        NoxColorTokens.light;
    final textTheme = Theme.of(context).textTheme;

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

        final needsSetup = !isConnected ||
            status == null ||
            !status.isEnabledInSystem ||
            !status.isSelectedAsDefault;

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
                // Brand Hero & Live IME Status Card
                Card(
                  margin: const EdgeInsets.only(bottom: NoxSpacing.md),
                  child: Padding(
                    padding: const EdgeInsets.all(NoxSpacing.md),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Container(
                              width: 44,
                              height: 44,
                              decoration: BoxDecoration(
                                color: tokens.accent.withValues(alpha: 0.14),
                                borderRadius:
                                    BorderRadius.circular(NoxRadius.md),
                              ),
                              child: Icon(
                                NoxIcons.keyboard,
                                color: tokens.accent,
                                size: 24,
                              ),
                            ),
                            const SizedBox(width: NoxSpacing.sm),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    AppIdentity.applicationName,
                                    style: textTheme.titleMedium,
                                  ),
                                  Text(
                                    '${AppIdentity.organization} · ${AppIdentity.packageName}',
                                    style: textTheme.bodySmall,
                                  ),
                                ],
                              ),
                            ),
                            NoxStatusPill(
                              label: needsSetup ? 'Setup' : 'Active',
                              color:
                                  needsSetup ? tokens.warning : tokens.success,
                            ),
                          ],
                        ),
                        const SizedBox(height: NoxSpacing.md),
                        const Divider(),
                        const SizedBox(height: NoxSpacing.xs),
                        NoxStatusRow(
                          label: 'System Keyboard Enabled',
                          value: enabledText,
                          isPositive:
                              isConnected ? status?.isEnabledInSystem : null,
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
                        if (needsSetup) ...[
                          const SizedBox(height: NoxSpacing.sm),
                          Row(
                            children: [
                              Expanded(
                                child: FilledButton(
                                  onPressed: () => Navigator.pushNamed(
                                    context,
                                    CompanionRoutes.enableGuide,
                                  ),
                                  child: const Text('Enable'),
                                ),
                              ),
                              const SizedBox(width: NoxSpacing.xs),
                              Expanded(
                                child: OutlinedButton(
                                  onPressed: () => Navigator.pushNamed(
                                    context,
                                    CompanionRoutes.defaultGuide,
                                  ),
                                  child: const Text('Set Default'),
                                ),
                              ),
                            ],
                          ),
                        ],
                      ],
                    ),
                  ),
                ),

                // 2x2 Primary Feature Grid
                Padding(
                  padding: const EdgeInsets.only(bottom: NoxSpacing.md),
                  child: Column(
                    children: [
                      Row(
                        children: [
                          Expanded(
                            child: NoxFeatureTile(
                              icon: NoxIcons.language,
                              title: 'Languages',
                              subtitle: controller.settings.activeLocale,
                              onTap: () => Navigator.pushNamed(
                                context,
                                CompanionRoutes.languages,
                              ),
                            ),
                          ),
                          const SizedBox(width: NoxSpacing.sm),
                          Expanded(
                            child: NoxFeatureTile(
                              icon: NoxIcons.palette,
                              title: 'Theme Studio',
                              subtitle: controller.activeTheme.name,
                              onTap: () => Navigator.pushNamed(
                                context,
                                CompanionRoutes.themeStudio,
                              ),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: NoxSpacing.sm),
                      Row(
                        children: [
                          Expanded(
                            child: NoxFeatureTile(
                              icon: Icons.auto_awesome_outlined,
                              title: 'AI Assistant',
                              subtitle: 'Opt-in gateway',
                              onTap: () => Navigator.pushNamed(
                                context,
                                CompanionRoutes.aiSettings,
                              ),
                            ),
                          ),
                          const SizedBox(width: NoxSpacing.sm),
                          Expanded(
                            child: NoxFeatureTile(
                              icon: NoxIcons.security,
                              title: 'Privacy',
                              subtitle: 'Local-first',
                              onTap: () => Navigator.pushNamed(
                                context,
                                CompanionRoutes.privacySecurity,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),

                // Quick Settings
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

                // Secondary Configuration & App Sections (no duplicate routes)
                NoxSectionCard(
                  title: 'TYPING & TOOLS',
                  children: [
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
                  ],
                ),
                NoxSectionCard(
                  title: 'INSIGHTS, ACCOUNT & INFO',
                  children: [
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
      leading: Icon(icon, size: 20),
      title: Text(title),
      trailing: const Icon(Icons.chevron_right_rounded, size: 20),
      onTap: () => Navigator.pushNamed(context, route),
    );
  }
}
