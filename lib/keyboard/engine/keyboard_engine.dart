import 'dart:async';
import 'package:flutter/material.dart';
import '../../data/preferences_helper.dart';
import '../../languages/language_manager.dart';
import '../../languages/language_pack_loader.dart';
import '../../themes/theme_manager.dart';
import '../../services/ime_platform_bridge.dart';
import '../layouts/keyboard_layout.dart';
import '../layouts/english_layout.dart';
import '../layouts/bangla_layout.dart';
import '../layouts/hindi_layout.dart';
import '../layouts/arabic_layout.dart';
import '../layouts/urdu_layout.dart';
import '../layouts/symbols_layout.dart';
import '../layouts/number_row_layout.dart';
import '../suggestions/dictionary_service.dart';
import '../suggestions/suggestion_engine.dart';
import '../suggestions/autocorrect_service.dart';
import 'haptic_sound_service.dart';
import 'bangla_phonetic_engine.dart';
import 'glide_typing_engine.dart';

enum KeyboardMode { letters, symbols, moreSymbols }
enum KeyboardPanel { none, emoji, clipboard, textEditing, themes, voice, toolsGrid }

class KeyboardEngine extends ChangeNotifier {
  static final KeyboardEngine _instance = KeyboardEngine._internal();
  factory KeyboardEngine() => _instance;
  KeyboardEngine._internal() {
    _init();
  }

  final ImePlatformBridge _bridge = ImePlatformBridge();
  final PreferencesHelper _prefs = PreferencesHelper();
  final LanguageManager _langManager = LanguageManager();
  final SuggestionEngine _suggestionEngine = SuggestionEngine();
  final AutocorrectService _autocorrectService = AutocorrectService();
  final HapticSoundService _hapticSound = HapticSoundService();
  final BanglaPhoneticEngine _banglaPhonetic = BanglaPhoneticEngine();

  // State
  KeyboardMode _mode = KeyboardMode.letters;
  KeyboardMode get mode => _mode;

  KeyboardPanel _activePanel = KeyboardPanel.none;
  KeyboardPanel get activePanel => _activePanel;

  bool _isShifted = false;
  bool get isShifted => _isShifted;

  bool _isCapsLock = false;
  bool get isCapsLock => _isCapsLock;

  DateTime? _lastShiftTapTime;

  String _composingWord = '';
  String get composingWord => _composingWord;

  String _contextBefore = '';
  String get contextBefore => _contextBefore;

  String _lastCommittedWord = '';

  List<SuggestionCandidate> _candidates = [];
  List<SuggestionCandidate> get candidates => _candidates;

  bool _isPassword = false;
  bool get isPassword => _isPassword;

  bool _isSensitive = false;
  bool _isEmailOrUri = false;
  bool _isIncognito = false;
  bool get isIncognito => _isIncognito;

  String? _clipboardChipText;
  String? _clipboardChipLabel;
  String? _lastHandledClipboardText;
  String? get clipboardChipLabel => _clipboardChipLabel;

  bool _isKeyCommandMode = false;
  bool get isKeyCommandMode => _isKeyCommandMode;

  String? _keyCommandFeedback;
  String? get keyCommandFeedback => _keyCommandFeedback;
  int _keyFeedbackToken = 0;

  int _actionId = 0;
  String _actionLabel = 'ENTER';
  String get actionLabel => _actionLabel;

  bool _showNumberRow = false;
  bool get showNumberRow => _showNumberRow;

  String _oneHandedMode = 'none'; // 'none', 'left', 'right'
  String get oneHandedMode => _oneHandedMode;

  bool _isFloating = false;
  bool get isFloating => _isFloating;

  bool _isToolbarExpanded = false;
  bool get isToolbarExpanded => _isToolbarExpanded;

  bool _forceShowToolbar = false;
  bool get forceShowToolbar => _forceShowToolbar;

  int _gridRevision = 0;
  int get gridRevision => _gridRevision;

  static final RegExp _wordCharRegex = RegExp(r'[\p{L}\p{M}]', unicode: true);

  static const Map<String, String> _banglaVowelToKar = {
    'আ': 'া',
    'ই': 'ি',
    'ঈ': 'ী',
    'উ': 'ু',
    'ঊ': 'ূ',
    'ঋ': 'ৃ',
    'এ': 'ে',
    'ঐ': 'ৈ',
    'ও': 'ো',
    'ঔ': 'ৌ',
  };

  static final RegExp _banglaConsonantEndRegex = RegExp(r'[\u0995-\u09B9\u09DC-\u09DF]$');

  List<String> _toolbarOrder = List<String>.from(PreferencesHelper.defaultToolbarOrder);
  List<String> get toolbarOrder => _toolbarOrder;

  void moveToolbarTool(int fromIndex, int toIndex) {
    if (fromIndex < 0 || fromIndex >= _toolbarOrder.length) return;
    if (toIndex < 0 || toIndex >= _toolbarOrder.length) return;
    if (fromIndex == toIndex) return;
    final list = List<String>.from(_toolbarOrder);
    final item = list.removeAt(fromIndex);
    list.insert(toIndex, item);
    _toolbarOrder = list;
    _prefs.setToolbarOrder(list);
    _gridRevision++;
    notifyListeners();
  }

  void toggleForceShowToolbar() {
    _forceShowToolbar = !_forceShowToolbar;
    notifyListeners();
  }

  void toggleIncognito() {
    _isIncognito = !_isIncognito;
    notifyListeners();
  }

  void pasteClipboardChip() {
    final text = _clipboardChipText;
    if (text == null || text.isEmpty) return;
    _lastHandledClipboardText = text;
    _clipboardChipText = null;
    _clipboardChipLabel = null;
    commitExternalText(text);
  }

  void dismissClipboardChip() {
    if (_clipboardChipLabel == null) return;
    _lastHandledClipboardText = _clipboardChipText;
    _clipboardChipText = null;
    _clipboardChipLabel = null;
    notifyListeners();
  }

  void _detectClipboardChip(String clip) {
    final trimmed = clip.trim();
    if (trimmed.isEmpty ||
        trimmed == _lastHandledClipboardText ||
        _isPassword ||
        _isSensitive ||
        _isIncognito) {
      _clipboardChipText = null;
      _clipboardChipLabel = null;
      return;
    }
    if (RegExp(r'^\d{4,8}$').hasMatch(trimmed)) {
      _clipboardChipText = trimmed;
      _clipboardChipLabel = 'Paste $trimmed';
      return;
    }
    if (RegExp(r'^(https?:\/\/|www\.)\S+$', caseSensitive: false).hasMatch(trimmed)) {
      _clipboardChipText = trimmed;
      _clipboardChipLabel = 'Paste Link';
      return;
    }
    _clipboardChipText = null;
    _clipboardChipLabel = null;
  }

  DateTime? _lastSpaceTapTime;

  // ---- Editor sync state ----
  int _editSeq = 0; // increments on every local edit; stale editor reads are dropped
  int _capsFlags = 0x4000; // TYPE_TEXT_FLAG_CAP_SENTENCES by default (mock / preview)
  bool _noSuggestionsFlag = false;
  bool _isNumberField = false;
  bool _isEmailField = false;
  bool _shiftIsAuto = false;
  bool _shiftHeld = false;
  bool _shiftChordUsed = false;
  bool _autoSpaceInserted = false; // space added by a suggestion/glide pick (Gboard "phantom" space)
  Map<String, String>? _lastAvroCommit; // {roman, bangla, suffix}
  Map<String, String>? _lastGlide; // {word, suffix}
  Timer? _resyncTimer;

  static const int _capCharacters = 0x1000;
  static const int _capWords = 0x2000;
  static const int _capSentences = 0x4000;

  void _init() {
    _prefs.init().then((_) {
      _showNumberRow = _prefs.showNumberRow;
      _oneHandedMode = _prefs.oneHandedMode;
      _isFloating = _prefs.isFloatingMode;
      _toolbarOrder = _prefs.toolbarOrder;
      _banglaPhonetic.loadLearnedChoices(_prefs.learnedAvroChoices);
      DictionaryService().ensureLoaded(_langManager.currentLanguage.code);
      DictionaryService().ensureLoaded('en_US');
      _gridRevision++;
      notifyListeners();
    });

    _langManager.addListener(() {
      if (_composingWord.isNotEmpty) {
        _finishComposingAsIs();
      }
      DictionaryService().evictUnusedLanguages(_langManager.currentLanguage.code);
      DictionaryService().ensureLoaded(_langManager.currentLanguage.code).then((_) {
        _updateSuggestions();
        notifyListeners();
      });
      _gridRevision++;
      _refreshAutoShift();
      _updateSuggestions();
      notifyListeners();
    });

    _bridge.onTrimMemoryCallback = (_) {
      DictionaryService().evictUnusedLanguages(_langManager.currentLanguage.code);
    };

    _bridge.onSelectionUpdateCallback = _onSelectionUpdate;

    _bridge.onStartInputCallback = (data) async {
      // Reset typing state synchronously first so a fast first key press is never lost.
      _composingWord = '';
      _composingShown = '';
      _autocorrectService.clearLastAutocorrect();
      _lastAvroCommit = null;
      _lastGlide = null;
      _autoSpaceInserted = false;
      _contextBefore = data['textBeforeCursor'] as String? ?? '';
      _editSeq++;

      _isPassword = data['isPassword'] as bool? ?? false;
      _isNumberField = data['isNumber'] as bool? ?? false;
      _isSensitive = _isPassword || (data['isSensitive'] as bool? ?? false) || _isNumberField;
      _isEmailField = data['isEmail'] as bool? ?? false;
      _isEmailOrUri = _isEmailField || (data['isUri'] as bool? ?? false) || (data['isUriLike'] as bool? ?? false);
      _capsFlags = data['capsFlags'] as int? ?? 0;
      _noSuggestionsFlag = data['noSuggestionsFlag'] as bool? ?? false;

      final enterAction = data['enterAction'] as int?;
      _actionId = enterAction ?? (data['actionId'] as int? ?? 0);
      final label = data['actionLabel'] as String? ?? '';
      _actionLabel = label.isNotEmpty ? label : _resolveActionLabel(_actionId);

      _mode = _isNumberField ? KeyboardMode.symbols : KeyboardMode.letters;
      _isCapsLock = false;
      _isShifted = false;
      _shiftIsAuto = false;
      _forceShowToolbar = false;
      _activePanel = KeyboardPanel.none;
      _refreshAutoShift();
      _gridRevision++;
      _updateSuggestions();
      notifyListeners();

      await _prefs.reload();
      await ThemeManager().init();
      await _langManager.init();
      _banglaPhonetic.loadLearnedChoices(_prefs.learnedAvroChoices);
      DictionaryService().ensureLoaded(_langManager.currentLanguage.code);
      _showNumberRow = _prefs.showNumberRow;
      _oneHandedMode = _prefs.oneHandedMode;
      _isFloating = _prefs.isFloatingMode;
      _toolbarOrder = _prefs.toolbarOrder;

      if (_isPassword || _isSensitive || _isIncognito) {
        _isKeyCommandMode = false;
        _clipboardChipText = null;
        _clipboardChipLabel = null;
      } else {
        final clip = data['clipboardText'] as String? ?? '';
        if (clip.trim().isNotEmpty) {
          await _prefs.addClipboardItem(clip.trim());
          _detectClipboardChip(clip);
        } else {
          _clipboardChipText = null;
          _clipboardChipLabel = null;
        }
        final imgPath = data['clipboardImagePath'] as String? ?? '';
        if (imgPath.trim().isNotEmpty) {
          await _prefs.addImageClip(imgPath.trim());
        }
      }
      _refreshAutoShift();
      _gridRevision++;
      _updateSuggestions();
      notifyListeners();
    };

    _bridge.onFinishInputCallback = () {
      _composingWord = '';
      _composingShown = '';
      _candidates = [];
      _activePanel = KeyboardPanel.none;
      _forceShowToolbar = false;
      _isKeyCommandMode = false;
      _shiftHeld = false;
      _autocorrectService.clearLastAutocorrect();
      _lastAvroCommit = null;
      _lastGlide = null;
      _gridRevision++;
      notifyListeners();
    };
  }

  // ---------------------------------------------------------------------------
  // Editor synchronisation
  // ---------------------------------------------------------------------------

  /// Called by the native side for every cursor / selection change.
  /// `external` = the user tapped somewhere else, selected text, or the app changed the text.
  void _onSelectionUpdate(Map<String, dynamic> data) {
    final external = data['external'] as bool? ?? false;
    if (!external) return;
    final selStart = data['selStart'] as int? ?? -1;
    final selEnd = data['selEnd'] as int? ?? -1;

    final hadComposing = _composingWord.isNotEmpty;
    _composingWord = '';
    _composingShown = '';
    _autocorrectService.clearLastAutocorrect();
    _lastAvroCommit = null;
    _lastGlide = null;
    _autoSpaceInserted = false;
    _lastSpaceTapTime = null;
    _editSeq++;
    if (hadComposing) {
      _bridge.finishComposingText();
    }
    _resyncFromEditor(tryResumeComposing: selStart == selEnd && selStart >= 0);
  }

  /// Re-reads the text before the cursor from the editor (source of truth).
  Future<void> _resyncFromEditor({bool tryResumeComposing = false}) async {
    final seq = _editSeq;
    final before = await _bridge.getTextBeforeCursor(64);
    if (seq != _editSeq || _composingWord.isNotEmpty) return;
    if (_bridge.isMockMode) return;
    _contextBefore = before;

    if (tryResumeComposing && _canComposeLatinOrScript) {
      final after = await _bridge.getTextAfterCursor(1);
      if (seq != _editSeq) return;
      final m = RegExp(r"[\p{L}\p{M}']+$", unicode: true).firstMatch(before);
      final nextIsLetter = after.isNotEmpty && RegExp(r'[\p{L}\p{M}]', unicode: true).hasMatch(after[0]);
      if (m != null && !nextIsLetter) {
        final word = m.group(0)!;
        if (word.isNotEmpty && word.length <= 32 && !word.startsWith("'")) {
          _resumeComposing(word);
        }
      }
    }
    _refreshAutoShift();
    _updateSuggestions();
    _gridRevision++;
    notifyListeners();
  }

  /// Re-attaches the underline to [word] (the text right before the cursor).
  /// Dart state is updated first; the native side verifies the text atomically and the
  /// channel keeps the order, so keys typed right after continue the same word.
  void _resumeComposing(String word) {
    if (word.isEmpty || !_contextBefore.endsWith(word)) return;
    _editSeq++;
    _composingWord = word;
    _composingShown = word;
    _contextBefore = _contextBefore.substring(0, _contextBefore.length - word.length);
    final seq = _editSeq;
    _bridge.setComposingRegionBeforeCursor(word.length, expected: word).then((ok) {
      if (!ok && seq == _editSeq && _composingWord == word) {
        // Editor text differed: drop the composing state and re-read the field.
        _composingWord = '';
        _composingShown = '';
        _contextBefore += word;
        _resyncFromEditor();
      }
    });
  }

  void _scheduleResync() {
    _resyncTimer?.cancel();
    _resyncTimer = Timer(const Duration(milliseconds: 160), () {
      if (_composingWord.isEmpty) _resyncFromEditor();
    });
  }

  /// Languages where the current word is kept as an (underlined) composing region.
  bool get _canComposeLatinOrScript => !_isPassword && !_isAvroActive && _mode == KeyboardMode.letters;

  bool get _autocorrectAllowed =>
      _prefs.autoCorrection &&
      !_isPassword &&
      !_isSensitive &&
      !_isEmailOrUri &&
      !_noSuggestionsFlag &&
      _langManager.currentLanguage.code.startsWith('en');

  // ---------------------------------------------------------------------------
  // Auto-capitalisation (follows the editor's caps flags like Gboard)
  // ---------------------------------------------------------------------------

  bool _shouldAutoCap() {
    if (!_prefs.autoCapitalization ||
        _isPassword ||
        _isEmailOrUri ||
        _isAvroActive || // Avro uses upper-case letters for different Bangla letters (T=ট, O=ও …)
        _isKeyCommandMode ||
        !_langManager.currentLanguage.supportsAutoCap ||
        _mode != KeyboardMode.letters) {
      return false;
    }
    final flags = _bridge.isMockMode ? _capSentences : _capsFlags;
    final text = _contextBefore + _composingShown;
    if ((flags & _capCharacters) != 0) return true;
    if ((flags & _capWords) != 0) {
      return text.isEmpty || RegExp(r'\s$').hasMatch(text);
    }
    if ((flags & _capSentences) != 0) {
      return text.trim().isEmpty || RegExp(r'(?:[.!?]\s+|\n\s*)$').hasMatch(text);
    }
    return false;
  }

  void _refreshAutoShift() {
    if (_isCapsLock || _shiftHeld) return;
    if (_isShifted && !_shiftIsAuto) return; // user pressed shift manually
    final cap = _shouldAutoCap();
    if (cap != _isShifted) {
      _isShifted = cap;
      _gridRevision++;
    }
    _shiftIsAuto = cap;
  }


  String _resolveActionLabel(int actionId) {
    switch (actionId) {
      case 2: // IME_ACTION_GO
        return 'GO';
      case 3: // IME_ACTION_SEARCH
        return 'SEARCH';
      case 4: // IME_ACTION_SEND
        return 'SEND';
      case 5: // IME_ACTION_NEXT
        return 'NEXT';
      case 6: // IME_ACTION_DONE
        return 'DONE';
      default:
        return 'ENTER';
    }
  }

  bool get _isAvroActive {
    return _langManager.currentLanguage.code == 'bn_avro';
  }

  KeyboardPage get activePage {
    final page = _basePage;
    if (_mode != KeyboardMode.letters || !_isEmailOrUri || page.rows.isEmpty) return page;
    // Gboard shows '@' (e-mail) or '/' (URL) next to the space bar in those fields.
    final last = page.rows.last;
    final replaced = last.keys
        .map((k) => (k.action == KeyAction.character && k.primary == ',')
            ? k.copyWith(primary: _isEmailField ? '@' : '/', alternateChars: const [',', '@', '/', '-', '_'])
            : k)
        .toList();
    return KeyboardPage(rows: [...page.rows.take(page.rows.length - 1), KeyboardRow(keys: replaced)]);
  }

  KeyboardPage get _basePage {
    if (_isKeyCommandMode && _mode == KeyboardMode.letters) {
      return EnglishLayout.getPage(isShifted: false, isCapsLock: false);
    }
    switch (_mode) {
      case KeyboardMode.symbols:
        return SymbolsLayout.getPage1(languageCode: _langManager.currentLanguage.code);
      case KeyboardMode.moreSymbols:
        return SymbolsLayout.getPage2();
      case KeyboardMode.letters:
        final lang = _langManager.currentLanguage;
        switch (lang.code) {
          case 'bn_avro':
            return BanglaLayout.getPage(
              isPhonetic: true,
              isShifted: _isShifted,
              isCapsLock: _isCapsLock,
            );
          case 'bn_BD':
            return BanglaLayout.getPage(
              isPhonetic: false,
              isShifted: _isShifted,
              isCapsLock: _isCapsLock,
            );
          case 'hi':
            return HindiLayout.getPage(isShifted: _isShifted, isCapsLock: _isCapsLock);
          case 'ar':
            return ArabicLayout.getPage(isShifted: _isShifted, isCapsLock: _isCapsLock);
          case 'ur':
            return UrduLayout.getPage(isShifted: _isShifted, isCapsLock: _isCapsLock);
          case 'en_US':
          case 'en_UK':
            return EnglishLayout.getPage(isShifted: _isShifted, isCapsLock: _isCapsLock);
          default:
            return LanguagePackLoader().getPage(
                  lang.code,
                  isShifted: _isShifted,
                  isCapsLock: _isCapsLock,
                ) ??
                EnglishLayout.getPage(isShifted: _isShifted, isCapsLock: _isCapsLock);
        }
    }
  }

  KeyboardRow? get numberRow {
    if (_showNumberRow &&
        _mode == KeyboardMode.letters &&
        _langManager.currentLanguage.code != 'bn_BD') {
      return NumberRowLayout.getRow(languageCode: _langManager.currentLanguage.code);
    }
    return null;
  }

  void toggleNumberRow() {
    _showNumberRow = !_showNumberRow;
    _prefs.setShowNumberRow(_showNumberRow);
    _gridRevision++;
    notifyListeners();
  }

  void toggleToolbarExpanded() {
    _isToolbarExpanded = !_isToolbarExpanded;
    notifyListeners();
  }

  void setOneHandedMode(String mode) {
    _oneHandedMode = mode;
    _prefs.setOneHandedMode(mode);
    _gridRevision++;
    notifyListeners();
  }

  void toggleFloatingMode() {
    _isFloating = !_isFloating;
    _prefs.setIsFloatingMode(_isFloating);
    _gridRevision++;
    notifyListeners();
  }

  void openPanel(KeyboardPanel panel) {
    if (panel != KeyboardPanel.none && _activePanel != panel) {
      _finishComposingAsIs();
      _updateSuggestions();
    }
    _activePanel = (_activePanel == panel) ? KeyboardPanel.none : panel;
    _gridRevision++;
    notifyListeners();
  }

  void closePanel() {
    _activePanel = KeyboardPanel.none;
    _gridRevision++;
    notifyListeners();
  }

  void toggleKeyCommandMode() {
    _finishComposingAsIs();
    _isKeyCommandMode = !_isKeyCommandMode;
    _activePanel = KeyboardPanel.none;
    if (_isKeyCommandMode) {
      _mode = KeyboardMode.letters;
    }
    _gridRevision++;
    notifyListeners();
  }

  static const Map<String, String> _actionShortLabels = {
    'action:copy': 'Copy',
    'action:paste': 'Paste',
    'action:cut': 'Cut',
    'action:selectAll': 'All',
    'action:undo': 'Undo',
    'action:redo': 'Redo',
    'action:deleteForward': 'Del →',
    'action:deleteWord': 'Del W',
    'action:clearAll': 'Clear',
    'action:copyAll': 'CpAll',
    'action:home': 'Home',
    'action:end': 'End',
    'action:tab': 'Tab',
    'action:escape': 'Esc',
    'action:left': '←',
    'action:right': '→',
    'action:up': '↑',
    'action:down': '↓',
    'action:selectLeft': 'Sel←',
    'action:selectRight': 'Sel→',
  };

  String? getCommandLabelForKey(String rawKey) {
    if (!_prefs.holdShortcutsEnabled) return null;
    final clean = rawKey.trim().toLowerCase();
    if (clean.length != 1) return null;
    final mapping = _prefs.keyCommandsMap[clean];
    if (mapping == null || mapping.isEmpty) return null;
    if (_actionShortLabels.containsKey(mapping)) {
      return _actionShortLabels[mapping];
    }
    if (mapping.startsWith('text:')) {
      final t = mapping.substring(5).trim();
      return t.length > 5 ? '${t.substring(0, 4)}…' : t;
    }
    return null;
  }

  Future<void> triggerHoldCommand(String char) async {
    _finishComposingAsIs();
    await _handleKeyCommand(char);
    _scheduleResync();
  }

  void _setKeyFeedback(String msg) {
    final token = ++_keyFeedbackToken;
    _keyCommandFeedback = msg;
    notifyListeners();
    Future.delayed(const Duration(milliseconds: 1400), () {
      if (token == _keyFeedbackToken && _keyCommandFeedback != null) {
        _keyCommandFeedback = null;
        notifyListeners();
      }
    });
  }

  Future<void> _handleKeyCommand(String char) async {
    final clean = char.trim().toLowerCase();
    final mapping = _prefs.keyCommandsMap[clean];
    if (mapping == null || mapping.isEmpty) {
      return;
    }
    if (mapping.startsWith('action:')) {
      final cmd = mapping.substring(7);
      final ok = await _bridge.executeKeyCommand(cmd);
      if (cmd == 'copy' || cmd == 'cut' || cmd == 'copyAll') {
        if (ok) {
          final clip = await _bridge.getClipboardText();
          if (clip.trim().isNotEmpty) {
            await _prefs.addClipboardItem(clip.trim());
          }
          _setKeyFeedback(cmd == 'cut' ? '✓ Cut to clipboard' : '✓ Copied to clipboard');
        } else {
          _setKeyFeedback('Select text first to $cmd');
        }
      } else if (cmd == 'paste') {
        _setKeyFeedback(ok ? '✓ Pasted' : 'Clipboard empty');
      } else if (cmd == 'selectAll') {
        _setKeyFeedback(ok ? '✓ Selected all' : 'No text to select');
      } else {
        final label = _actionShortLabels[mapping] ?? cmd;
        _setKeyFeedback(ok ? '✓ $label' : '$label unavailable');
      }
    } else if (mapping.startsWith('text:')) {
      final txt = mapping.substring(5);
      if (txt.isNotEmpty) {
        await _bridge.commitText(txt);
        _setKeyFeedback('✓ Inserted snippet');
      }
    }
    if (!_prefs.keyModeStayActive) {
      _isKeyCommandMode = false;
      _keyCommandFeedback = null;
      _gridRevision++;
      notifyListeners();
    }
  }

  void _learnCommittedWord(String word) {
    if (_isPassword || _isSensitive || _isIncognito) return;
    final clean = word.trim();
    if (clean.length < 2) return;
    _prefs.recordLearnedWord(clean);
    if (_lastCommittedWord.isNotEmpty) {
      _prefs.recordLearnedBigram(_lastCommittedWord, clean);
    }
    _lastCommittedWord = clean;
  }

  void onKeyPress(
    KeyboardKey key, {
    bool skipFeedback = false,
    bool bypassAutoKar = false,
  }) {
    if (!skipFeedback) {
      _hapticSound.onKeyFeedback(
        key.action == KeyAction.space || key.action == KeyAction.backspace || key.action == KeyAction.enter ? 1 : 0,
      );
    }

    switch (key.action) {
      case KeyAction.character:
        _handleCharacter(key.primary, bypassAutoKar: bypassAutoKar);
        break;
      case KeyAction.shift:
        _handleShift();
        break;
      case KeyAction.backspace:
        _handleBackspace();
        break;
      case KeyAction.space:
        _handleSpace();
        break;
      case KeyAction.enter:
        _handleEnter();
        break;
      case KeyAction.switchSymbols:
        _finishComposingAsIs();
        _mode = KeyboardMode.symbols;
        _gridRevision++;
        _updateSuggestions();
        notifyListeners();
        break;
      case KeyAction.switchMoreSymbols:
        _mode = KeyboardMode.moreSymbols;
        _gridRevision++;
        notifyListeners();
        break;
      case KeyAction.switchLetters:
        _mode = KeyboardMode.letters;
        _refreshAutoShift();
        _gridRevision++;
        notifyListeners();
        break;
      case KeyAction.switchLanguage:
        _finishComposingAsIs();
        _langManager.cycleNextLanguage();
        break;
      case KeyAction.emoji:
        openPanel(KeyboardPanel.emoji);
        break;
    }
  }

  // ---------------------------------------------------------------------------
  // Shift (tap, double-tap caps lock, hold-and-type chord)
  // ---------------------------------------------------------------------------

  void setShiftHeld(bool held) {
    if (held) {
      _shiftHeld = true;
      _shiftChordUsed = false;
      return;
    }
    _shiftHeld = false;
    if (_shiftChordUsed && !_isCapsLock) {
      _isShifted = false;
      _shiftIsAuto = false;
      _gridRevision++;
      notifyListeners();
    }
    _shiftChordUsed = false;
  }

  void _handleShift() {
    final now = DateTime.now();
    if (_lastShiftTapTime != null && now.difference(_lastShiftTapTime!).inMilliseconds < 320) {
      // Double tap -> Caps Lock
      _isCapsLock = !_isCapsLock;
      _isShifted = _isCapsLock;
      _lastShiftTapTime = null;
    } else if (_isCapsLock) {
      _isCapsLock = false;
      _isShifted = false;
      _lastShiftTapTime = now;
    } else {
      _isShifted = !_isShifted;
      _lastShiftTapTime = now;
    }
    _shiftIsAuto = false;
    _gridRevision++;
    notifyListeners();
  }

  void _afterCharShiftUpdate() {
    if (_shiftHeld) {
      _shiftChordUsed = true;
      return;
    }
    if (_isShifted && !_isCapsLock) {
      _isShifted = false;
      _shiftIsAuto = false;
      _gridRevision++;
    }
  }

  // ---------------------------------------------------------------------------
  // Composing helpers
  // ---------------------------------------------------------------------------

  /// What is currently underlined in the editor.
  String _composingShown = '';

  String _avroTop() {
    if (_candidates.isNotEmpty && _isAvroActive) {
      final first = _candidates.first.text;
      if (first.isNotEmpty) return first;
    }
    return _banglaPhonetic.getTopCandidate(_composingWord);
  }

  void _showComposing() {
    if (_composingWord.isEmpty) {
      if (_composingShown.isNotEmpty) {
        _bridge.setComposingText('');
        _bridge.finishComposingText();
      }
      _composingShown = '';
      return;
    }
    final shown = _isAvroActive ? _avroTop() : _composingWord;
    _composingShown = shown;
    _bridge.setComposingText(shown);
  }

  /// Commits the composing region as it is currently displayed (no correction).
  void _finishComposingAsIs() {
    if (_composingWord.isEmpty) return;
    final text = _composingShown.isNotEmpty ? _composingShown : _composingWord;
    _bridge.commitText(text);
    _contextBefore += text;
    _learnCommittedWord(text);
    if (_isAvroActive) {
      _lastAvroCommit = {'roman': _composingWord, 'bangla': text, 'suffix': ''};
    }
    _composingWord = '';
    _composingShown = '';
    _editSeq++;
  }

  /// Commits the current word followed by [separator], applying autocorrect when allowed.
  /// Returns the text that was committed for the word.
  String _commitWordWithSeparator(String separator, {required bool allowAutocorrect}) {
    _editSeq++;
    if (_composingWord.isEmpty) {
      if (separator.isNotEmpty) {
        _bridge.commitText(separator);
        _contextBefore += separator;
      }
      return '';
    }

    String word;
    if (_isAvroActive) {
      word = _avroTop();
      _lastAvroCommit = {'roman': _composingWord, 'bangla': word, 'suffix': separator};
      _autocorrectService.clearLastAutocorrect();
    } else {
      word = _composingWord;
      _autocorrectService.clearLastAutocorrect();
      if (allowAutocorrect && _autocorrectAllowed && _candidates.isNotEmpty) {
        final auto = _candidates.where((c) => c.isAutocorrect).toList();
        if (auto.isNotEmpty && auto.first.text != _composingWord) {
          word = auto.first.text;
          _autocorrectService.recordAutocorrect(_composingWord, word);
        }
      }
    }

    _bridge.commitText('$word$separator');
    _contextBefore += '$word$separator';
    _learnCommittedWord(word);
    _composingWord = '';
    _composingShown = '';
    return word;
  }

  // ---------------------------------------------------------------------------
  // Characters
  // ---------------------------------------------------------------------------

  static final RegExp _sentencePunct = RegExp(r'^[.,!?;:।)]$');

  void _handleCharacter(String char, {bool bypassAutoKar = false}) {
    _forceShowToolbar = false;
    _lastGlide = null;
    if (_clipboardChipLabel != null) {
      _lastHandledClipboardText = _clipboardChipText;
      _clipboardChipText = null;
      _clipboardChipLabel = null;
    }

    if (_isKeyCommandMode && _mode == KeyboardMode.letters) {
      _handleKeyCommand(char);
      return;
    }

    final langCode = _langManager.currentLanguage.code;

    // Standard Bangla (alphabetical): vowel right after a consonant becomes its kar sign.
    if (!bypassAutoKar && _mode == KeyboardMode.letters && langCode == 'bn_BD') {
      final mappedKar = _banglaVowelToKar[char];
      if (mappedKar != null && _banglaConsonantEndRegex.hasMatch(_contextBefore + _composingShown)) {
        char = mappedKar;
      }
    }

    final isLatinContext = _isEmailOrUri ||
        _composingWord.contains('@') ||
        _composingWord.toLowerCase().startsWith('http') ||
        _composingWord.toLowerCase().startsWith('www.');

    // ---------------- Avro phonetic ----------------
    if (_isAvroActive && _mode == KeyboardMode.letters && !isLatinContext) {
      final isRomanLetter = RegExp(r'[a-zA-Z]').hasMatch(char);
      // Avro uses ` (hasanta) and some punctuation inside words: k`… ; keep them composing too
      final continuesWord = isRomanLetter || (char == '`' && _composingWord.isNotEmpty);
      if (continuesWord) {
        _lastAvroCommit = null;
        _autocorrectService.clearLastAutocorrect();
        _autoSpaceInserted = false;
        _composingWord += char;
        _editSeq++;
        _updateSuggestions();
        _showComposing();
        _afterCharShiftUpdate();
        notifyListeners();
        return;
      }
      // Separator: commit the shown Bangla word, then the character.
      _commitPunctuation(char);
      return;
    }

    // ---------------- All other languages ----------------
    final isWordChar = _wordCharRegex.hasMatch(char) ||
        (char == "'" && _composingWord.isNotEmpty && langCode.startsWith('en')) ||
        RegExp(r'[ঁ-ঃ়-ৗৢৣऀ-ःऺ-ॏ॑-ॗً-ٰٟ]')
            .hasMatch(char); // vowel signs / combining marks continue the word

    if (isWordChar && _mode == KeyboardMode.letters && !_isPassword && !isLatinContext) {
      _autocorrectService.clearLastAutocorrect();
      _lastAvroCommit = null;
      _autoSpaceInserted = false;
      _composingWord += char;
      _editSeq++;
      _composingShown = _composingWord;
      _bridge.setComposingText(_composingWord);
      _updateSuggestions();
      _afterCharShiftUpdate();
      notifyListeners();
      return;
    }

    {
      if (_composingWord.isNotEmpty &&
          isLatinContext &&
          !_isPassword &&
          (char == '.' || char == '@' || char == '/' || char == '-' || char == '_')) {
        // keep e-mail / URL as one composing chunk
        _composingWord += char;
        _composingShown = _composingWord;
        _bridge.setComposingText(_composingWord);
        _editSeq++;
        _updateSuggestions();
        notifyListeners();
        return;
      }
      if (_sentencePunct.hasMatch(char) && !_isPassword && !isLatinContext) {
        _commitPunctuation(char);
        return;
      }
      // Plain character (digits, symbols, password / e-mail text): finish the word as typed, then insert.
      if (_composingWord.isNotEmpty) {
        _finishComposingAsIs();
      }
      _autocorrectService.clearLastAutocorrect();
      _lastAvroCommit = null;
      _autoSpaceInserted = false;
      _editSeq++;
      _bridge.commitText(char);
      _contextBefore += char;
      _updateSuggestions();
      _afterCharShiftUpdate();
      _refreshAutoShift();
      notifyListeners();
    }
  }

  /// Sentence punctuation: finishes the word (autocorrect applies like Gboard), swaps a
  /// suggestion's auto-space ("word ," -> "word, "), optional auto-space after punctuation.
  void _commitPunctuation(String char) {
    final hadWord = _composingWord.isNotEmpty;
    if (hadWord) {
      _commitWordWithSeparator('', allowAutocorrect: true);
    } else if (_autoSpaceInserted && _contextBefore.endsWith(' ') && _sentencePunct.hasMatch(char)) {
      _autoSpaceInserted = false;
      _editSeq++;
      _bridge.replaceTextBeforeCursor(' ', '$char ');
      _contextBefore = '${_contextBefore.substring(0, _contextBefore.length - 1)}$char ';
      _afterPunctuation(char);
      return;
    }
    _autoSpaceInserted = false;
    _editSeq++;
    final addSpace = _prefs.autoSpacePunctuation &&
        !_isEmailOrUri &&
        !_isPassword &&
        _mode == KeyboardMode.letters &&
        (char == ',' || char == '.' || char == '।' || char == '?' || char == '!') &&
        !(char == '.' && RegExp(r'\d$').hasMatch(_contextBefore));
    final out = addSpace ? '$char ' : char;
    _bridge.commitText(out);
    _contextBefore += out;
    _afterPunctuation(char);
  }

  void _afterPunctuation(String char) {
    _lastSpaceTapTime = null;
    if (_isShifted && !_isCapsLock && !_shiftHeld) {
      _isShifted = false;
      _shiftIsAuto = false;
      _gridRevision++;
    }
    _refreshAutoShift();
    _updateSuggestions();
    notifyListeners();
  }

  // ---------------------------------------------------------------------------
  // Backspace
  // ---------------------------------------------------------------------------

  void _handleBackspace() {
    _lastGlide = null;
    _lastSpaceTapTime = null;

    // 1. Undo autocorrect right after it happened: "the " -> "teh" (Gboard)
    final lastAuto = _autocorrectService.lastAutocorrection;
    if (lastAuto != null && _composingWord.isEmpty) {
      final original = lastAuto['original']!;
      final corrected = lastAuto['corrected']!;
      _autocorrectService.clearLastAutocorrect();
      String? expected;
      if (_contextBefore.endsWith('$corrected ')) {
        expected = '$corrected ';
      } else if (_contextBefore.endsWith(corrected)) {
        expected = corrected;
      } else {
        final m = RegExp(r'[.,!?;:]$').firstMatch(_contextBefore);
        if (m != null && _contextBefore.endsWith('$corrected${m.group(0)}')) {
          expected = '$corrected${m.group(0)}';
        }
      }
      if (expected != null) {
        _editSeq++;
        _bridge.replaceTextBeforeCursor(expected, original, compose: true);
        _contextBefore = _contextBefore.substring(0, _contextBefore.length - expected.length);
        _composingWord = original;
        _composingShown = original;
        // The user rejected the correction: remember the word so it is not corrected again.
        _prefs.recordLearnedWord(original);
        _prefs.recordLearnedWord(original);
        _updateSuggestions();
        _refreshAutoShift();
        notifyListeners();
        return;
      }
    }

    // 2. Avro: backspace right after a committed word re-opens it for editing
    final lastAvro = _lastAvroCommit;
    _lastAvroCommit = null;
    if (lastAvro != null && _composingWord.isEmpty && _isAvroActive) {
      final expected = '${lastAvro['bangla']}${lastAvro['suffix']}';
      if (expected.isNotEmpty && _contextBefore.endsWith(expected)) {
        _editSeq++;
        _composingWord = lastAvro['roman']!;
        _contextBefore = _contextBefore.substring(0, _contextBefore.length - expected.length);
        _updateSuggestions();
        final shown = _avroTop();
        _composingShown = shown;
        _bridge.replaceTextBeforeCursor(expected, shown, compose: true);
        notifyListeners();
        return;
      }
    }

    // 3. Editing the composing word
    if (_composingWord.isNotEmpty) {
      _editSeq++;
      _composingWord = _deleteLastChar(_composingWord);
      _updateSuggestions();
      _showComposing();
      _refreshAutoShift();
      notifyListeners();
      return;
    }

    // 4. Plain delete
    _editSeq++;
    _autoSpaceInserted = false;
    _bridge.deleteBackward();
    if (_contextBefore.isNotEmpty) {
      _contextBefore = _deleteLastChar(_contextBefore);
    }
    // Deleting the space after a word re-attaches that word for suggestions (Gboard)
    if (_canComposeLatinOrScript && !_bridge.isMockMode) {
      final m = RegExp(r"[\p{L}\p{M}']+$", unicode: true).firstMatch(_contextBefore);
      if (m != null && m.group(0)!.length <= 32 && !m.group(0)!.startsWith("'")) {
        _resumeComposing(m.group(0)!);
      }
    }
    _refreshAutoShift();
    _updateSuggestions();
    _scheduleResync();
    notifyListeners();
  }

  static String _deleteLastChar(String s) {
    if (s.isEmpty) return s;
    final runes = s.runes.toList();
    runes.removeLast();
    return String.fromCharCodes(runes);
  }

  /// One word per call (used by the backspace swipe-left gesture).
  void handleSwipeDelete() {
    _editSeq++;
    _autocorrectService.clearLastAutocorrect();
    _lastAvroCommit = null;
    if (_composingWord.isNotEmpty) {
      _composingWord = '';
      _composingShown = '';
      _bridge.setComposingText('');
      _bridge.finishComposingText();
    } else {
      _bridge.deleteWordBackward();
      final trimmed = _contextBefore.trimRight();
      final idx = trimmed.lastIndexOf(RegExp(r'[\s.,!?]'));
      _contextBefore = idx == -1 ? '' : trimmed.substring(0, idx + 1);
      _scheduleResync();
    }
    _refreshAutoShift();
    _updateSuggestions();
    notifyListeners();
  }

  // ---------------------------------------------------------------------------
  // Space / Enter
  // ---------------------------------------------------------------------------

  void _handleSpace() {
    _lastGlide = null;
    final now = DateTime.now();

    if (_composingWord.isNotEmpty) {
      _commitWordWithSeparator(' ', allowAutocorrect: true);
      _autoSpaceInserted = false;
      _lastSpaceTapTime = now;
      _refreshAutoShift();
      _updateSuggestions();
      notifyListeners();
      return;
    }

    // Double-space -> ". " (or "। " in Bangla), only right after a word
    if (_prefs.doubleSpacePeriod &&
        !_isEmailOrUri &&
        !_isPassword &&
        _lastSpaceTapTime != null &&
        now.difference(_lastSpaceTapTime!).inMilliseconds < 700 &&
        RegExp(r'[\p{L}\p{M}\p{N})"]\s$', unicode: true).hasMatch(_contextBefore) &&
        !_contextBefore.endsWith('  ')) {
      final sentenceEnd = _langManager.currentLanguage.code.startsWith('bn') ? '। ' : '. ';
      _editSeq++;
      _bridge.replaceTextBeforeCursor(' ', sentenceEnd);
      _contextBefore = _contextBefore.substring(0, _contextBefore.length - 1) + sentenceEnd;
      _lastSpaceTapTime = null;
      _autocorrectService.clearLastAutocorrect();
      _lastAvroCommit = null;
      _autoSpaceInserted = false;
      _refreshAutoShift();
      _updateSuggestions();
      notifyListeners();
      return;
    }

    _lastSpaceTapTime = now;
    _autocorrectService.clearLastAutocorrect();
    _lastAvroCommit = null;
    _autoSpaceInserted = false;
    _editSeq++;
    _bridge.commitText(' ');
    _contextBefore += ' ';
    _refreshAutoShift();
    _updateSuggestions();
    notifyListeners();
  }

  void _handleEnter() {
    _lastGlide = null;
    _lastSpaceTapTime = null;
    _autocorrectService.clearLastAutocorrect();
    if (_composingWord.isNotEmpty) {
      // Avro commits the displayed Bangla word; other languages keep the word exactly as typed.
      _commitWordWithSeparator('', allowAutocorrect: false);
    }
    _lastAvroCommit = null;
    _autoSpaceInserted = false;
    _editSeq++;
    _candidates = [];
    _bridge.performEditorAction(_actionId);
    if (_actionId == 0 || _actionId == 1) {
      _contextBefore += '\n';
    }
    _refreshAutoShift();
    // The app may clear / change the field (chat "send"): re-read it shortly.
    _scheduleResync();
    notifyListeners();
  }

  // ---------------------------------------------------------------------------
  // Suggestions
  // ---------------------------------------------------------------------------

  void selectSuggestion(SuggestionCandidate candidate) {
    _hapticSound.onKeyFeedback();
    _editSeq++;
    _autocorrectService.clearLastAutocorrect();
    final text = candidate.text;
    final isMath = RegExp(r'=\s*$').hasMatch(_contextBefore) && _composingWord.isEmpty;

    if (_composingWord.isNotEmpty) {
      if (_isAvroActive) {
        if (!candidate.isLiteral) {
          _banglaPhonetic.learnChoice(_composingWord, text);
          _prefs.setLearnedAvroChoice(_composingWord, text);
        }
        _lastAvroCommit = {'roman': _composingWord, 'bangla': text, 'suffix': ' '};
      } else if (candidate.isLiteral) {
        // User explicitly kept what they typed -> treat as a valid word from now on.
        _prefs.recordLearnedWord(text);
      }
      _bridge.commitText('$text ');
      _contextBefore += '$text ';
      _learnCommittedWord(text);
      _composingWord = '';
      _composingShown = '';
    } else if (_lastGlide != null &&
        _contextBefore.endsWith('${_lastGlide!['word']}${_lastGlide!['suffix']}')) {
      // Swap the glided word for the chosen alternative
      final old = '${_lastGlide!['word']}${_lastGlide!['suffix']}';
      _bridge.replaceTextBeforeCursor(old, '$text ');
      _contextBefore = '${_contextBefore.substring(0, _contextBefore.length - old.length)}$text ';
      _learnCommittedWord(text);
    } else {
      final needsLeadingSpace = !isMath &&
          _contextBefore.isNotEmpty &&
          !RegExp(r'\s$').hasMatch(_contextBefore) &&
          !RegExp(r'[\p{So}\p{Sk}]', unicode: true).hasMatch(text);
      final out = '${needsLeadingSpace ? ' ' : ''}$text${isMath ? '' : ' '}';
      _bridge.commitText(out);
      _contextBefore += out;
      _learnCommittedWord(text);
    }
    _lastGlide = null;
    _autoSpaceInserted = !isMath;
    if (_isShifted && !_isCapsLock && !_shiftHeld) {
      _isShifted = false;
      _shiftIsAuto = false;
      _gridRevision++;
    }
    _refreshAutoShift();
    _updateSuggestions();
    notifyListeners();
  }

  /// Long-press on a suggestion: forget a learned word / Avro choice.
  void forgetSuggestion(SuggestionCandidate candidate) {
    _prefs.forgetLearnedWord(candidate.text);
    if (_isAvroActive && _composingWord.isNotEmpty) {
      if (_banglaPhonetic.learnedChoice(_composingWord) == candidate.text) {
        _banglaPhonetic.forgetChoice(_composingWord);
        _prefs.setLearnedAvroChoice(_composingWord, null);
      }
    }
    _updateSuggestions();
    if (_composingWord.isNotEmpty) _showComposing();
    _setKeyFeedback('Removed "${candidate.text}" from suggestions');
  }

  void _updateSuggestions() {
    if (_isPassword || (_isSensitive && !_isAvroActive)) {
      _candidates = [];
      return;
    }
    if (!_prefs.showSuggestionsBar && !_isAvroActive) {
      _candidates = [];
      return;
    }
    _candidates = _suggestionEngine.getSuggestions(
      composingWord: _composingWord,
      contextBefore: _contextBefore,
      languageCode: _langManager.currentLanguage.code,
      isBanglaPhonetic: _isAvroActive,
      autocorrectEnabled: _autocorrectAllowed || (_prefs.autoCorrection && !_langManager.currentLanguage.code.startsWith('en')),
      nextWordEnabled: _prefs.nextWordPrediction && !_isSensitive,
    );
  }

  // ---------------------------------------------------------------------------
  // Spacebar cursor control
  // ---------------------------------------------------------------------------

  double _dragAccumulator = 0;
  bool _cursorDragActive = false;

  void beginCursorDrag() {
    if (_cursorDragActive) return;
    _cursorDragActive = true;
    _finishComposingAsIs();
    _autocorrectService.clearLastAutocorrect();
    _lastAvroCommit = null;
    _dragAccumulator = 0;
  }

  void onSpaceDragUpdate(DragUpdateDetails details) {
    beginCursorDrag();
    final threshold = _prefs.glideSensitivity;
    _dragAccumulator += details.delta.dx;
    while (_dragAccumulator.abs() >= threshold) {
      final dir = _dragAccumulator > 0 ? 1 : -1;
      _bridge.moveCursor(dir);
      _dragAccumulator -= dir * threshold;
      _hapticSound.performHaptic();
    }
  }

  void onSpaceDragEnd(DragEndDetails details) {
    _dragAccumulator = 0;
    if (_cursorDragActive) {
      _cursorDragActive = false;
      _editSeq++;
      _resyncFromEditor(tryResumeComposing: true);
    }
  }

  // ---------------------------------------------------------------------------
  // Glide typing
  // ---------------------------------------------------------------------------

  void handleGlideSwipe(List<Offset> normalizedPoints) {
    if (!_prefs.glideTypingEnabled || _mode != KeyboardMode.letters) return;
    final matches = GlideTypingEngine().decodePath(
      normalizedPoints: normalizedPoints,
      page: activePage,
      languageCode: _langManager.currentLanguage.code,
      limit: 3,
    );
    if (matches.isEmpty) return;

    if (_composingWord.isNotEmpty) {
      _commitWordWithSeparator(' ', allowAutocorrect: true);
    }
    _editSeq++;
    final needsSpace = _contextBefore.isNotEmpty && !RegExp(r'\s$').hasMatch(_contextBefore);
    if (needsSpace) {
      _bridge.commitText(' ');
      _contextBefore += ' ';
    }
    String fix(String w) => (_isShifted || _isCapsLock) && w.isNotEmpty
        ? (_isCapsLock ? w.toUpperCase() : w[0].toUpperCase() + w.substring(1))
        : w;
    final topWord = fix(matches.first);
    _bridge.commitText('$topWord ');
    _learnCommittedWord(topWord);
    _contextBefore += '$topWord ';
    _lastGlide = {'word': topWord, 'suffix': ' '};
    _autoSpaceInserted = true;
    if (_isShifted && !_isCapsLock && !_shiftHeld) {
      _isShifted = false;
      _shiftIsAuto = false;
      _gridRevision++;
    }
    _refreshAutoShift();
    _candidates = [
      for (final m in matches) SuggestionCandidate(text: fix(m), isAutocorrect: m == matches.first),
    ];
    notifyListeners();
  }

  /// Text committed by panels (emoji, clipboard, voice): finish the current word first.
  void commitExternalText(String text) {
    _finishComposingAsIs();
    _editSeq++;
    _autocorrectService.clearLastAutocorrect();
    _lastAvroCommit = null;
    _autoSpaceInserted = false;
    _bridge.commitText(text);
    _contextBefore += text;
    _refreshAutoShift();
    _updateSuggestions();
    notifyListeners();
  }
}
