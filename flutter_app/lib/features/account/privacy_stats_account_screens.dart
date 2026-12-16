import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../core/constants/app_identity.dart';
import '../../core/di/service_locator.dart';
import '../../design_system/nox_spacing.dart';

/// Screen 12: Privacy & Security.
class PrivacySecurityScreen extends StatelessWidget {
  const PrivacySecurityScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final s = controller.settings;
        return Scaffold(
          appBar: AppBar(title: const Text('Privacy & Security')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'DATA CONTROLS',
                  children: [
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('On-Device Personalization'),
                      subtitle: const Text(
                        'Learn local word frequency. Always disabled in password & PIN fields.',
                      ),
                      value: s.personalization,
                      onChanged: (v) => controller.updateSetting(
                        'personalization_enabled',
                        v,
                        (c) => c.copyWith(personalization: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Online GIF & Sticker Search'),
                      subtitle: const Text(
                        'Off by default. When enabled, media queries are sent to Tenor.',
                      ),
                      value: s.onlineMediaEnabled,
                      onChanged: (v) => controller.updateSetting(
                        'online_media_enabled',
                        v,
                        (c) => c.copyWith(onlineMediaEnabled: v),
                      ),
                    ),
                    const SizedBox(height: NoxSpacing.sm),
                    OutlinedButton(
                      onPressed: controller.clearLearnedData,
                      child: const Text('Clear All Learned Typing Data'),
                    ),
                  ],
                ),
                const NoxSectionCard(
                  title: 'SECURITY GUARANTEES',
                  children: [
                    NoxStatusRow(
                      label: 'Typed-Text Logging',
                      value: 'Disabled',
                      isPositive: true,
                    ),
                    NoxStatusRow(
                      label: 'Firebase / Ad SDKs',
                      value: 'None',
                      isPositive: true,
                    ),
                    NoxStatusRow(
                      label: 'Password / PIN Protection',
                      value: 'Enforced',
                      isPositive: true,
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

/// Screen 13: Typing Statistics.
class TypingStatisticsScreen extends StatelessWidget {
  const TypingStatisticsScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Typing Statistics')),
      body: const NoxResponsiveBody(
        child: NoxEmptyState(
          icon: Icons.bar_chart_rounded,
          title: 'No local statistics recorded yet',
          description:
              'Aggregate offline typing metrics appear here only after typing with on-device personalization enabled. Sensitive fields are never counted.',
        ),
      ),
    );
  }
}

/// Screen 14: Account and Cloud Settings.
class AccountCloudScreen extends StatelessWidget {
  const AccountCloudScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    final config = ServiceLocator.instance.config;
    return Scaffold(
      appBar: AppBar(title: const Text('Account & Cloud')),
      body: NoxResponsiveBody(
        child: ListView(
          padding: const EdgeInsets.all(NoxSpacing.md),
          children: [
            NoxSectionCard(
              title: 'OFFLINE-FIRST ARCHITECTURE',
              children: [
                const NoxStatusRow(
                  label: 'Account Status',
                  value: 'Local Only (Signed out)',
                ),
                const NoxStatusRow(
                  label: 'Cloud Sync',
                  value: 'Disabled',
                ),
                NoxStatusRow(
                  label: 'API Endpoint',
                  value: config.apiBaseUrl,
                ),
                const SizedBox(height: NoxSpacing.sm),
                const Text(
                  'All core Nox Keyboard features work 100% offline without an account.',
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

/// Screen 15: Subscription Settings.
class SubscriptionSettingsScreen extends StatelessWidget {
  const SubscriptionSettingsScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Subscription Settings')),
      body: NoxResponsiveBody(
        child: ListView(
          padding: const EdgeInsets.all(NoxSpacing.md),
          children: const [
            NoxSectionCard(
              title: 'ACTIVE PLAN',
              children: [
                NoxStatusRow(
                  label: 'Current Tier',
                  value: 'Nox Core (Free)',
                  isPositive: true,
                ),
                SizedBox(height: NoxSpacing.sm),
                Text(
                  'All offline typing, global language packs, swipe typing, '
                  'clipboard manager, emoji/kaomoji, and Theme Studio features '
                  'are included locally.',
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

/// Screen 16: About Nox Keyboard.
class AboutNoxKeyboardScreen extends StatelessWidget {
  const AboutNoxKeyboardScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    final config = ServiceLocator.instance.config;
    return Scaffold(
      appBar: AppBar(title: const Text('About Nox Keyboard')),
      body: NoxResponsiveBody(
        child: ListView(
          padding: const EdgeInsets.all(NoxSpacing.md),
          children: [
            NoxSectionCard(
              title: 'APPLICATION IDENTITY',
              children: [
                const NoxStatusRow(
                  label: 'Application',
                  value: AppIdentity.applicationName,
                ),
                const NoxStatusRow(
                  label: 'Package Name',
                  value: AppIdentity.packageName,
                ),
                const NoxStatusRow(
                  label: 'Organization',
                  value: AppIdentity.organization,
                ),
                NoxStatusRow(
                  label: 'Environment',
                  value: config.environment.id,
                ),
                const NoxStatusRow(
                  label: 'IME Engine',
                  value: 'Native Kotlin Views',
                  isPositive: true,
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
