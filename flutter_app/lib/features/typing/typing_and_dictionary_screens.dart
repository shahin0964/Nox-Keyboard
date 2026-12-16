import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../design_system/nox_spacing.dart';

/// Screen 9: Typing Preferences.
class TypingPreferencesScreen extends StatelessWidget {
  const TypingPreferencesScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final s = controller.settings;
        return Scaffold(
          appBar: AppBar(title: const Text('Typing Preferences')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'LAYOUT & FEEDBACK',
                  children: [
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Latin Layout'),
                      trailing: DropdownButton<String>(
                        value: s.alphaLayout,
                        items: const [
                          DropdownMenuItem(value: 'QWERTY', child: Text('QWERTY')),
                          DropdownMenuItem(value: 'AZERTY', child: Text('AZERTY')),
                          DropdownMenuItem(value: 'QWERTZ', child: Text('QWERTZ')),
                          DropdownMenuItem(value: 'ALPHABET', child: Text('ABC')),
                        ],
                        onChanged: (v) {
                          if (v == null) return;
                          controller.updateSetting(
                            'alpha_layout',
                            v,
                            (c) => c.copyWith(alphaLayout: v),
                          );
                        },
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Number Row'),
                      value: s.showNumberRow,
                      onChanged: (v) => controller.updateSetting(
                        'show_number_row',
                        v,
                        (c) => c.copyWith(showNumberRow: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Key Sound'),
                      value: s.soundEnabled,
                      onChanged: (v) => controller.updateSetting(
                        'sound_enabled',
                        v,
                        (c) => c.copyWith(soundEnabled: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Haptic Feedback'),
                      value: s.hapticEnabled,
                      onChanged: (v) => controller.updateSetting(
                        'haptic_enabled',
                        v,
                        (c) => c.copyWith(hapticEnabled: v),
                      ),
                    ),
                  ],
                ),
                NoxSectionCard(
                  title: 'SMART TYPING & GESTURES',
                  children: [
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Suggestions Bar'),
                      value: s.suggestions,
                      onChanged: (v) => controller.updateSetting(
                        'suggestions_enabled',
                        v,
                        (c) => c.copyWith(suggestions: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Autocorrection'),
                      value: s.autocorrect,
                      onChanged: (v) => controller.updateSetting(
                        'autocorrect_enabled',
                        v,
                        (c) => c.copyWith(autocorrect: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Automatic Capitalization'),
                      value: s.autoCapitalization,
                      onChanged: (v) => controller.updateSetting(
                        'auto_capitalization',
                        v,
                        (c) => c.copyWith(autoCapitalization: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Double-Space Auto Punctuation'),
                      value: s.autoPunctuation,
                      onChanged: (v) => controller.updateSetting(
                        'auto_punctuation_enabled',
                        v,
                        (c) => c.copyWith(autoPunctuation: v),
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Swipe Typing'),
                      value: s.swipeTyping,
                      onChanged: (v) => controller.updateSetting(
                        'swipe_typing_enabled',
                        v,
                        (c) => c.copyWith(swipeTyping: v),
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

/// Screen 10: Dictionary Manager.
class DictionaryManagerScreen extends StatefulWidget {
  const DictionaryManagerScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  State<DictionaryManagerScreen> createState() =>
      _DictionaryManagerScreenState();
}

class _DictionaryManagerScreenState extends State<DictionaryManagerScreen> {
  final TextEditingController _wordController = TextEditingController();

  @override
  void dispose() {
    _wordController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final words = widget.controller.personalWords;
        return Scaffold(
          appBar: AppBar(title: const Text('Dictionary Manager')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'ADD PERSONAL WORD',
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: TextField(
                            controller: _wordController,
                            decoration: const InputDecoration(
                              hintText: 'Enter custom word',
                            ),
                          ),
                        ),
                        const SizedBox(width: NoxSpacing.xs),
                        FilledButton(
                          onPressed: () {
                            widget.controller
                                .addPersonalWord(_wordController.text);
                            _wordController.clear();
                          },
                          child: const Text('Add'),
                        ),
                      ],
                    ),
                  ],
                ),
                if (words.isEmpty)
                  const NoxEmptyState(
                    icon: Icons.menu_book_outlined,
                    title: 'No personal words yet',
                    description:
                        'Custom words you add are stored locally and never uploaded.',
                  )
                else
                  NoxSectionCard(
                    title: 'PERSONAL DICTIONARY (${words.length})',
                    children: [
                      for (final w in words)
                        ListTile(
                          contentPadding: EdgeInsets.zero,
                          title: Text(w),
                          trailing: IconButton(
                            tooltip: 'Remove $w',
                            icon: const Icon(Icons.delete_outline_rounded),
                            onPressed: () =>
                                widget.controller.removePersonalWord(w),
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

/// Screen 11: Text Shortcuts.
class TextShortcutsScreen extends StatefulWidget {
  const TextShortcutsScreen({super.key, required this.controller});

  final CompanionController controller;

  @override
  State<TextShortcutsScreen> createState() => _TextShortcutsScreenState();
}

class _TextShortcutsScreenState extends State<TextShortcutsScreen> {
  final TextEditingController _triggerController = TextEditingController();
  final TextEditingController _expansionController = TextEditingController();

  @override
  void dispose() {
    _triggerController.dispose();
    _expansionController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final shortcuts = widget.controller.textShortcuts;
        return Scaffold(
          appBar: AppBar(title: const Text('Text Shortcuts')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'NEW SHORTCUT',
                  children: [
                    TextField(
                      controller: _triggerController,
                      decoration: const InputDecoration(
                        hintText: 'Shortcut trigger (e.g. omw)',
                      ),
                    ),
                    const SizedBox(height: NoxSpacing.xs),
                    TextField(
                      controller: _expansionController,
                      decoration: const InputDecoration(
                        hintText: 'Expanded phrase (e.g. On my way!)',
                      ),
                    ),
                    const SizedBox(height: NoxSpacing.sm),
                    FilledButton(
                      onPressed: () {
                        widget.controller.addShortcut(
                          _triggerController.text,
                          _expansionController.text,
                        );
                        _triggerController.clear();
                        _expansionController.clear();
                      },
                      child: const Text('Save Shortcut'),
                    ),
                  ],
                ),
                if (shortcuts.isEmpty)
                  const NoxEmptyState(
                    icon: Icons.bolt_rounded,
                    title: 'No shortcuts configured',
                    description:
                        'Create triggers that expand into full phrases when you press Space.',
                  )
                else
                  NoxSectionCard(
                    title: 'SAVED SHORTCUTS (${shortcuts.length})',
                    children: [
                      for (final entry in shortcuts.entries)
                        ListTile(
                          contentPadding: EdgeInsets.zero,
                          title: Text(entry.key),
                          subtitle: Text(entry.value),
                          trailing: IconButton(
                            tooltip: 'Delete ${entry.key}',
                            icon: const Icon(Icons.delete_outline_rounded),
                            onPressed: () =>
                                widget.controller.removeShortcut(entry.key),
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
