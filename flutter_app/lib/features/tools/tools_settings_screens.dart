import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../design_system/nox_spacing.dart';

/// Screen 6: AI Assistant Settings.
class AiAssistantSettingsScreen extends StatelessWidget {
  const AiAssistantSettingsScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('AI Assistant Settings')),
      body: NoxResponsiveBody(
        child: ListView(
          padding: const EdgeInsets.all(NoxSpacing.md),
          children: const [
            NoxSectionCard(
              title: 'STATUS & PRIVACY BOUNDARY',
              children: [
                NoxStatusRow(
                  label: 'AI Provider',
                  value: 'Not configured',
                ),
                NoxStatusRow(
                  label: 'Sensitive Field Protection',
                  value: 'Always blocked',
                  isPositive: true,
                ),
                SizedBox(height: NoxSpacing.sm),
                Text(
                  'AI writing tools are strictly opt-in and never active inside '
                  'password, PIN, or incognito fields. Configure a supported '
                  'backend provider once AI features are enabled.',
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

/// Screen 7: Clipboard Settings.
class ClipboardSettingsScreen extends StatelessWidget {
  const ClipboardSettingsScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final s = controller.settings;
        return Scaffold(
          appBar: AppBar(title: const Text('Clipboard Settings')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'PRIVACY & RETENTION',
                  children: [
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Enable Local Clipboard History'),
                      subtitle: const Text(
                        'Off by default. Sensitive clips, OTPs, tokens, and cards are excluded.',
                      ),
                      value: s.clipboardHistoryEnabled,
                      onChanged: (v) => controller.updateSetting(
                        'clipboard_history_enabled',
                        v,
                        (c) => c.copyWith(clipboardHistoryEnabled: v),
                      ),
                    ),
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Retention Period'),
                      subtitle: Text('${s.clipboardRetentionHours} hours (unpinned)'),
                      trailing: DropdownButton<int>(
                        value: s.clipboardRetentionHours,
                        items: const [
                          DropdownMenuItem(value: 1, child: Text('1h')),
                          DropdownMenuItem(value: 24, child: Text('24h')),
                          DropdownMenuItem(value: 168, child: Text('7d')),
                        ],
                        onChanged: (hours) {
                          if (hours == null) return;
                          controller.updateSetting(
                            'clipboard_retention_hours',
                            hours,
                            (c) => c.copyWith(clipboardRetentionHours: hours),
                          );
                        },
                      ),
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

/// Screen 8: Voice Typing Settings.
class VoiceTypingSettingsScreen extends StatelessWidget {
  const VoiceTypingSettingsScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final s = controller.settings;
        return Scaffold(
          appBar: AppBar(title: const Text('Voice Typing Settings')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'SPEECH RECOGNITION',
                  children: [
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Prefer On-Device Offline Recognition'),
                      subtitle: const Text(
                        'Uses Android on-device SpeechRecognizer when installed; falls back transparently otherwise.',
                      ),
                      value: s.voicePreferOffline,
                      onChanged: (v) => controller.updateSetting(
                        'voice_prefer_offline',
                        v,
                        (c) => c.copyWith(voicePreferOffline: v),
                      ),
                    ),
                    const NoxStatusRow(
                      label: 'Microphone Access',
                      value: 'On-demand only',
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
