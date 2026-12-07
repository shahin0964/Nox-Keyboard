import 'dart:convert';
import '../keyboard/layouts/keyboard_layout.dart';
import 'language_model.dart';

class LanguagePackDefinition {
  final LanguageModel model;
  final List<List<Map<String, dynamic>>> letterRows;
  final List<String> words;

  const LanguagePackDefinition({
    required this.model,
    required this.letterRows,
    this.words = const [],
  });
}

/// Scalable JSON-based Universal Language Pack loader inspired by FlorisBoard / AnySoftKeyboard.
class LanguagePackLoader {
  static final LanguagePackLoader _instance = LanguagePackLoader._internal();
  factory LanguagePackLoader() => _instance;
  LanguagePackLoader._internal() {
    _registerBuiltInJsonPacks();
  }

  final Map<String, LanguagePackDefinition> _packs = {};

  void _registerBuiltInJsonPacks() {
    registerFromJsonString(_spanishPackJson);
    registerFromJsonString(_frenchPackJson);
  }

  List<LanguageModel> get registeredModels =>
      _packs.values.map((p) => p.model).toList(growable: false);

  bool hasPack(String code) => _packs.containsKey(code);

  LanguageModel? getModel(String code) => _packs[code]?.model;

  List<String> getWords(String code) => _packs[code]?.words ?? const [];

  void registerFromJsonString(String jsonStr) {
    final map = jsonDecode(jsonStr) as Map<String, dynamic>;
    final code = map['code'] as String? ?? '';
    if (code.isEmpty) return;

    final model = LanguageModel(
      code: code,
      name: map['name'] as String? ?? code,
      nativeName: map['nativeName'] as String? ?? code,
      flag: map['flag'] as String? ?? '🌐',
      isRtl: map['isRtl'] as bool? ?? false,
      hasPhonetic: map['hasPhonetic'] as bool? ?? false,
      script: map['script'] as String? ?? 'Latin',
      supportsAutoCap: map['supportsAutoCap'] as bool? ?? true,
      dictionaryGroup: map['dictionaryGroup'] as String? ?? code,
    );

    final rawRows = (map['rows'] as List<dynamic>? ?? const [])
        .map((r) => (r as List<dynamic>)
            .map((k) => Map<String, dynamic>.from(k as Map))
            .toList())
        .toList();

    final words = (map['words'] as List<dynamic>? ?? const [])
        .map((w) => w.toString())
        .toList();

    _packs[code] = LanguagePackDefinition(
      model: model,
      letterRows: rawRows,
      words: words,
    );
  }

  KeyboardPage? getPage(
    String code, {
    required bool isShifted,
    required bool isCapsLock,
  }) {
    final pack = _packs[code];
    if (pack == null) return null;
    final shift = isShifted || isCapsLock;
    final rows = <KeyboardRow>[];

    for (int rIdx = 0; rIdx < pack.letterRows.length; rIdx++) {
      final rawRow = pack.letterRows[rIdx];
      final keys = <KeyboardKey>[];

      if (rIdx == 2) {
        keys.add(const KeyboardKey(primary: 'SHIFT', action: KeyAction.shift, flex: 15));
      }

      for (final k in rawRow) {
        final p = k['p']?.toString() ?? '';
        final s = k['s']?.toString();
        final alt = (k['a'] as List<dynamic>?)?.map((e) => e.toString()).toList() ?? const [];
        keys.add(KeyboardKey(
          primary: shift ? p.toUpperCase() : p,
          secondary: s,
          alternateChars: alt,
        ));
      }

      if (rIdx == 2) {
        keys.add(const KeyboardKey(primary: 'BACKSPACE', action: KeyAction.backspace, flex: 15));
      }
      final used = keys.fold<int>(0, (sum, k) => sum + k.flex);
      final inset = (rIdx != 2 && used < 100) ? (100 - used) ~/ 2 : 0;
      rows.add(KeyboardRow(keys: keys, insetFlex: inset));
    }

    rows.add(const KeyboardRow(keys: [
      KeyboardKey(primary: '?123', action: KeyAction.switchSymbols, flex: 15),
      KeyboardKey(primary: ',', flex: 10),
      KeyboardKey(primary: '🌐', action: KeyAction.switchLanguage, flex: 10),
      KeyboardKey(primary: 'SPACE', action: KeyAction.space, flex: 40),
      KeyboardKey(primary: '.', flex: 10),
      KeyboardKey(primary: 'ENTER', action: KeyAction.enter, flex: 15),
    ]));

    return KeyboardPage(rows: rows);
  }

  static const String _spanishPackJson = '''
{
  "code": "es",
  "name": "Spanish",
  "nativeName": "Español",
  "flag": "🇪🇸",
  "isRtl": false,
  "supportsAutoCap": true,
  "script": "Latin",
  "dictionaryGroup": "en",
  "rows": [
    [
      {"p":"q","s":"1"},{"p":"w","s":"2"},{"p":"e","s":"3","a":["é","3"]},{"p":"r","s":"4"},{"p":"t","s":"5"},
      {"p":"y","s":"6"},{"p":"u","s":"7","a":["ú","ü","7"]},{"p":"i","s":"8","a":["í","8"]},{"p":"o","s":"9","a":["ó","9"]},{"p":"p","s":"0"}
    ],
    [
      {"p":"a","s":"@","a":["á","@"]},{"p":"s","s":"#"},{"p":"d","s":"\$"},{"p":"f","s":"_"},{"p":"g","s":"&"},
      {"p":"h","s":"-"},{"p":"j","s":"+"},{"p":"k","s":"("},{"p":"l","s":")"},{"p":"ñ","s":";"}
    ],
    [
      {"p":"z","s":"%"},{"p":"x","s":"*"},{"p":"c","s":"\\""},{"p":"v","s":"'"},{"p":"b","s":":"},
      {"p":"n","s":"ñ","a":["ñ"]},{"p":"m","s":"!","a":["¡","!"]}
    ]
  ],
  "words": ["hola","gracias","buenos","dias","noches","como","estas","bien","por","favor"]
}
''';

  static const String _frenchPackJson = '''
{
  "code": "fr",
  "name": "French",
  "nativeName": "Français",
  "flag": "🇫🇷",
  "isRtl": false,
  "supportsAutoCap": true,
  "script": "Latin",
  "dictionaryGroup": "en",
  "rows": [
    [
      {"p":"a","s":"1","a":["à","â","1"]},{"p":"z","s":"2"},{"p":"e","s":"3","a":["é","è","ê","ë","3"]},{"p":"r","s":"4"},{"p":"t","s":"5"},
      {"p":"y","s":"6"},{"p":"u","s":"7","a":["ù","û","ü","7"]},{"p":"i","s":"8","a":["î","ï","8"]},{"p":"o","s":"9","a":["ô","œ","9"]},{"p":"p","s":"0"}
    ],
    [
      {"p":"q","s":"@"},{"p":"s","s":"#"},{"p":"d","s":"\$"},{"p":"f","s":"_"},{"p":"g","s":"&"},
      {"p":"h","s":"-"},{"p":"j","s":"+"},{"p":"k","s":"("},{"p":"l","s":")"},{"p":"m","s":"!"}
    ],
    [
      {"p":"w","s":"%"},{"p":"x","s":"*"},{"p":"c","s":"\\"" ,"a":["ç","\\""]},{"p":"v","s":"'"},{"p":"b","s":":"},
      {"p":"n","s":";"}
    ]
  ],
  "words": ["bonjour","merci","oui","non","comment","allez","vous","bien","salut","bonsoir"]
}
''';
}
