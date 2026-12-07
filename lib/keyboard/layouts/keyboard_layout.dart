enum KeyAction {
  character,
  shift,
  backspace,
  enter,
  space,
  switchSymbols,
  switchMoreSymbols,
  switchLetters,
  switchLanguage,
  emoji,
}

class KeyboardKey {
  final String primary;
  final String? secondary;
  final List<String> alternateChars;
  final KeyAction action;
  final int flex;

  const KeyboardKey({
    required this.primary,
    this.secondary,
    this.alternateChars = const [],
    this.action = KeyAction.character,
    this.flex = 10,
  });

  KeyboardKey copyWith({
    String? primary,
    String? secondary,
    List<String>? alternateChars,
    KeyAction? action,
    int? flex,
  }) {
    return KeyboardKey(
      primary: primary ?? this.primary,
      secondary: secondary ?? this.secondary,
      alternateChars: alternateChars ?? this.alternateChars,
      action: action ?? this.action,
      flex: flex ?? this.flex,
    );
  }
}

class KeyboardRow {
  final List<KeyboardKey> keys;

  /// Empty space (in flex units) on BOTH sides of the row — Gboard indents the
  /// middle letter row by half a key. Touches inside the indent go to the nearest key.
  final int insetFlex;
  const KeyboardRow({required this.keys, this.insetFlex = 0});

  int get totalFlex => keys.fold<int>(0, (sum, k) => sum + k.flex) + insetFlex * 2;
}

class KeyboardPage {
  final List<KeyboardRow> rows;
  const KeyboardPage({required this.rows});
}
