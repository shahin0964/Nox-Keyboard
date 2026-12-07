import 'keyboard_layout.dart';

/// Gboard-style QWERTY.
///  * Row widths: 10 keys, 9 keys indented by half a key on each side, Shift/Backspace 1.5 keys.
///  * Number hints on the top row; long-press gives the symbol first, then accents.
///  * Bottom row: ?123 · , · 🌐 · space · . · enter (comma long-press opens emoji).
class EnglishLayout {
  static KeyboardKey _k(String lower, bool shift, String? hint, List<String> accents) {
    final primary = shift ? lower.toUpperCase() : lower;
    final acc = shift ? accents.map((a) => a.toUpperCase()).toList() : accents;
    return KeyboardKey(
      primary: primary,
      secondary: hint,
      alternateChars: [if (hint != null) hint, ...acc],
    );
  }

  static KeyboardPage getPage({required bool isShifted, required bool isCapsLock, String periodKey = '.'}) {
    final s = isShifted || isCapsLock;

    return KeyboardPage(
      rows: [
        KeyboardRow(keys: [
          _k('q', s, '1', const []),
          _k('w', s, '2', const []),
          _k('e', s, '3', const ['é', 'è', 'ê', 'ë', 'ē']),
          _k('r', s, '4', const []),
          _k('t', s, '5', const ['þ']),
          _k('y', s, '6', const ['ý', 'ÿ']),
          _k('u', s, '7', const ['ú', 'ù', 'û', 'ü', 'ū']),
          _k('i', s, '8', const ['í', 'ì', 'î', 'ï', 'ī']),
          _k('o', s, '9', const ['ó', 'ò', 'ô', 'ö', 'õ', 'ø', 'œ']),
          _k('p', s, '0', const []),
        ]),
        KeyboardRow(insetFlex: 5, keys: [
          _k('a', s, '@', const ['á', 'à', 'â', 'ä', 'ã', 'å', 'æ']),
          _k('s', s, '#', const ['ß', 'š', 'ś']),
          _k('d', s, '\$', const ['ð']),
          _k('f', s, '_', const []),
          _k('g', s, '&', const []),
          _k('h', s, '-', const []),
          _k('j', s, '+', const []),
          _k('k', s, '(', const []),
          _k('l', s, ')', const ['ł']),
        ]),
        KeyboardRow(keys: [
          const KeyboardKey(primary: 'SHIFT', action: KeyAction.shift, flex: 15),
          _k('z', s, '*', const ['ž', 'ź', 'ż']),
          _k('x', s, '"', const []),
          _k('c', s, "'", const ['ç', 'ć', 'č']),
          _k('v', s, ':', const []),
          _k('b', s, ';', const []),
          _k('n', s, '!', const ['ñ', 'ń']),
          _k('m', s, '?', const []),
          const KeyboardKey(primary: 'BACKSPACE', action: KeyAction.backspace, flex: 15),
        ]),
        KeyboardRow(keys: [
          const KeyboardKey(primary: '?123', action: KeyAction.switchSymbols, flex: 15),
          const KeyboardKey(primary: ',', flex: 10),
          const KeyboardKey(primary: '🌐', action: KeyAction.switchLanguage, flex: 10),
          const KeyboardKey(primary: 'SPACE', action: KeyAction.space, flex: 40),
          KeyboardKey(
            primary: periodKey,
            flex: 10,
            alternateChars: [
              if (periodKey != '.') '.',
              '?', '!', ',', "'", '"', ':', ';', '-', '/', '@', '&', '%', '#', '(', ')',
              if (periodKey == '.') '।',
            ],
          ),
          const KeyboardKey(primary: 'ENTER', action: KeyAction.enter, flex: 15),
        ]),
      ],
    );
  }
}
