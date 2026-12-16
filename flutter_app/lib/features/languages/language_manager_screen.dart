import 'package:flutter/material.dart';

import '../../app/companion_controller.dart';
import '../../app/widgets/nox_ui_components.dart';
import '../../design_system/nox_spacing.dart';

/// Screen 4: Language Manager.
class LanguageManagerScreen extends StatelessWidget {
  const LanguageManagerScreen({super.key, required this.controller});

  final CompanionController controller;

  static const List<(String, String, String)> _packs = <(String, String, String)>[
    ('en_US', 'English', 'Latin · Direct'),
    ('bn_BD_phonetic', 'বাংলা (ফোনেটিক)', 'Bengali · Phonetic'),
    ('bn_BD_native', 'বাংলা (Native)', 'Bengali · Indic'),
    ('hi_IN', 'हिन्दी', 'Devanagari · Indic'),
    ('ar', 'العربية', 'Arabic · RTL'),
    ('ur_PK', 'اردو', 'Urdu · RTL'),
    ('es_ES', 'Español', 'Latin · Direct'),
    ('fr_FR', 'Français', 'Latin · AZERTY'),
    ('de_DE', 'Deutsch', 'Latin · QWERTZ'),
    ('pt_BR', 'Português', 'Latin · Direct'),
    ('ru_RU', 'Русский', 'Cyrillic · Direct'),
    ('tr_TR', 'Türkçe', 'Latin · Direct'),
    ('zh_CN', '中文 (拼音)', 'Han · Pinyin IME'),
    ('ja_JP', '日本語', 'Kana/Kanji · Romaji IME'),
    ('ko_KR', '한국어', 'Hangul · Jamo Automata'),
    ('id_ID', 'Bahasa Indonesia', 'Latin · Direct'),
    ('vi_VN', 'Tiếng Việt', 'Latin · Telex'),
    ('th_TH', 'ไทย', 'Thai · Direct'),
    ('fa_IR', 'فارسی', 'Persian · RTL'),
    ('it_IT', 'Italiano', 'Latin · Direct'),
    ('nl_NL', 'Nederlands', 'Latin · Direct'),
  ];

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        final active = controller.settings.activeLocale;
        return Scaffold(
          appBar: AppBar(title: const Text('Language Manager')),
          body: NoxResponsiveBody(
            child: ListView(
              padding: const EdgeInsets.all(NoxSpacing.md),
              children: [
                NoxSectionCard(
                  title: 'OFFLINE LANGUAGE PACKS (${_packs.length})',
                  children: [
                    for (final pack in _packs)
                      RadioListTile<String>(
                        contentPadding: EdgeInsets.zero,
                        value: pack.$1,
                        groupValue: active,
                        title: Text(pack.$2),
                        subtitle: Text(pack.$3),
                        onChanged: (selected) {
                          if (selected == null) return;
                          controller.updateSetting(
                            'active_locale',
                            selected,
                            (s) => s.copyWith(activeLocale: selected),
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
