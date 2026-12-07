import 'dart:math';
import 'package:intl/intl.dart';
import '../../data/preferences_helper.dart';
import '../engine/bangla_phonetic_engine.dart';
import 'dictionary_service.dart';
import 'ngram_predictor.dart';
import 'autocorrect_service.dart';

class SuggestionCandidate {
  final String text;

  /// Center / best candidate. For English this is applied automatically on space
  /// (only ever set when the typed word is NOT a valid word).
  final bool isAutocorrect;
  final bool isUserWord;

  /// The exact text the user typed (shown so it can be kept as-is).
  final bool isLiteral;

  const SuggestionCandidate({
    required this.text,
    this.isAutocorrect = false,
    this.isUserWord = false,
    this.isLiteral = false,
  });
}

/// Produces the 3 suggestion-strip candidates.
///
/// The returned list is in PRIORITY order: index 0 is the best candidate and is
/// displayed in the middle of the strip (Gboard style), index 1 on the left,
/// index 2 on the right.
class SuggestionEngine {
  static final SuggestionEngine _instance = SuggestionEngine._internal();
  factory SuggestionEngine() => _instance;
  SuggestionEngine._internal();

  final DictionaryService _dictionaryService = DictionaryService();
  final NgramPredictor _ngramPredictor = NgramPredictor();
  final AutocorrectService _autocorrectService = AutocorrectService();
  final BanglaPhoneticEngine _banglaPhonetic = BanglaPhoneticEngine();

  /// A learned word counts as "valid" (never autocorrected) after it was typed twice.
  static const int learnedValidThreshold = 2;

  bool isWordValid(String word, String languageCode) {
    if (word.isEmpty) return false;
    if (_autocorrectService.isValidWord(word, languageCode)) return true;
    final freq = PreferencesHelper().learnedWordFreq;
    return (freq[word] ?? freq[word.toLowerCase()] ?? 0) >= learnedValidThreshold;
  }

  List<SuggestionCandidate> getSuggestions({
    required String composingWord,
    required String contextBefore,
    required String languageCode,
    required bool isBanglaPhonetic,
    required bool autocorrectEnabled,
    required bool nextWordEnabled,
  }) {
    final List<SuggestionCandidate> out = [];
    bool has(String t) => out.any((c) => c.text == t);
    void add(SuggestionCandidate c) {
      if (c.text.isEmpty || has(c.text)) return;
      out.add(c);
    }

    // 0. Inline Math Calculator (e.g. "250+175=")
    final mathResult = _evaluateInlineMath(contextBefore + composingWord);
    if (mathResult != null) {
      return [SuggestionCandidate(text: mathResult)];
    }

    final prefs = PreferencesHelper();

    if (composingWord.isNotEmpty) {
      final lower = composingWord.toLowerCase();

      if (isBanglaPhonetic || languageCode == 'bn_avro') {
        // ---------------- Avro phonetic (Gboard Bangla transliteration) ----------------
        final phonetic = _banglaPhonetic.getPhoneticSuggestions(composingWord, limit: 4);
        for (int i = 0; i < phonetic.length; i++) {
          add(SuggestionCandidate(text: phonetic[i], isAutocorrect: i == 0));
        }
        if (phonetic.isNotEmpty) {
          final spellFix = _autocorrectService.findCorrection(phonetic.first, 'bn_BD');
          if (spellFix != null && out.length < 3) add(SuggestionCandidate(text: spellFix));
        }
        // Bilingual: a real English word typed in Avro mode can be kept as English.
        if (lower.length >= 3 && _dictionaryService.containsExact(lower, 'en_US') && !has(composingWord)) {
          final lit = SuggestionCandidate(text: composingWord, isLiteral: true);
          if (out.length >= 3) {
            out[2] = lit;
          } else {
            out.add(lit);
          }
        }
        final emoji = _contextualEmoji(composingWord, phonetic.isNotEmpty ? phonetic.first : null);
        if (emoji != null && out.length < 3) add(SuggestionCandidate(text: emoji));
        return out.take(3).toList();
      }

      final isEnglish = languageCode.startsWith('en');
      final valid = isWordValid(composingWord, languageCode);
      final correction = autocorrectEnabled ? _autocorrectService.findCorrection(composingWord, languageCode) : null;
      final hasCorrection = correction != null && correction != composingWord;
      final completions = _rankedCompletions(composingWord, languageCode, limit: 4);

      final shortcuts = prefs.customShortcuts;
      final shortcut = shortcuts[lower];

      if (hasCorrection) {
        // [correction (center, auto-applied on space for English)] [typed word] [alternative]
        add(SuggestionCandidate(text: correction, isAutocorrect: isEnglish));
        add(SuggestionCandidate(text: composingWord, isLiteral: true));
        for (final c in completions) {
          if (c.toLowerCase() != correction.toLowerCase()) {
            add(SuggestionCandidate(text: c));
            break;
          }
        }
        if (out.length < 3) {
          for (final a in _autocorrectService.alternatives(composingWord, languageCode)) {
            add(SuggestionCandidate(text: a));
            if (out.length >= 3) break;
          }
        }
      } else if (valid) {
        // Typed word is fine: keep it in the middle, completions on the sides.
        add(SuggestionCandidate(text: composingWord, isLiteral: true));
        for (final c in completions) {
          if (c.toLowerCase() == lower) continue;
          add(SuggestionCandidate(text: c, isUserWord: _isLearned(c)));
          if (out.length >= 3) break;
        }
      } else {
        // Unknown word, no confident correction: best completion in the middle
        // (NOT auto-applied), what the user typed on the left.
        if (completions.isNotEmpty) {
          add(SuggestionCandidate(text: completions.first, isUserWord: _isLearned(completions.first)));
        }
        add(SuggestionCandidate(text: composingWord, isLiteral: true));
        for (final c in completions.skip(1)) {
          add(SuggestionCandidate(text: c, isUserWord: _isLearned(c)));
          if (out.length >= 3) break;
        }
        if (out.length < 3) {
          for (final a in _autocorrectService.alternatives(composingWord, languageCode)) {
            add(SuggestionCandidate(text: a));
            if (out.length >= 3) break;
          }
        }
      }

      // Personal shortcut expansion (never auto-applied, always visible)
      if (shortcut != null && !has(shortcut)) {
        final sc = SuggestionCandidate(text: shortcut, isUserWord: true);
        if (out.length >= 3) {
          out[2] = sc;
        } else {
          out.add(sc);
        }
      }

      // Quick date / time chips
      String? chip;
      if (lower == 'today' || lower == 'date' || composingWord == 'আজ') {
        chip = DateFormat('dd MMM yyyy').format(DateTime.now());
      } else if (lower == 'time' || composingWord == 'সময়') {
        chip = DateFormat('hh:mm a').format(DateTime.now());
      }
      if (chip != null && !has(chip)) {
        final c = SuggestionCandidate(text: chip);
        if (out.length >= 3) {
          out[2] = c;
        } else {
          out.add(c);
        }
      }

      final emoji = _contextualEmoji(composingWord, null);
      if (emoji != null && out.length < 3) add(SuggestionCandidate(text: emoji));

      return _applyCase(out.take(3).toList(), composingWord);
    }

    // ---------------- Next-word prediction ----------------
    if (!nextWordEnabled || contextBefore.trim().isEmpty) return out;
    final tokens = contextBefore.trim().split(RegExp(r'\s+'));
    final atSentenceStart = RegExp(r'[.।?!]\s*$').hasMatch(contextBefore);
    if (!atSentenceStart && tokens.isNotEmpty) {
      final last = tokens.last.replaceAll(RegExp(r'[^\wঀ-৿ऀ-ॿ؀-ۿ]'), '');
      for (final ln in prefs.getLearnedNextWords(last, limit: 2)) {
        add(SuggestionCandidate(text: ln, isUserWord: true));
      }
      for (final nw in _ngramPredictor.predictNextWords(contextBefore, languageCode, limit: 3)) {
        add(SuggestionCandidate(text: nw));
      }
    }
    if (out.isEmpty && atSentenceStart) {
      final starters = (languageCode == 'bn_avro' || languageCode == 'bn_BD')
          ? const ['আমি', 'আপনি', 'ধন্যবাদ']
          : (languageCode.startsWith('en') ? const ['I', 'Thank', 'The'] : const <String>[]);
      for (final st in starters) {
        add(SuggestionCandidate(text: st));
      }
    }
    if (tokens.isNotEmpty) {
      final twoWords = tokens.length >= 2 ? '${tokens[tokens.length - 2]} ${tokens.last}' : null;
      final emoji = (twoWords != null ? _contextualEmoji(twoWords, null) : null) ?? _contextualEmoji(tokens.last, null);
      if (emoji != null && !has(emoji)) {
        final c = SuggestionCandidate(text: emoji);
        if (out.length >= 3) {
          out[2] = c;
        } else {
          out.add(c);
        }
      }
    }
    return out.take(3).toList();
  }

  bool _isLearned(String w) => (PreferencesHelper().learnedWordFreq[w] ?? 0) > 0;

  /// Prefix completions ranked by dictionary frequency, boosted by personal usage.
  List<String> _rankedCompletions(String prefix, String languageCode, {int limit = 4}) {
    final lower = prefix.toLowerCase();
    final Map<String, double> score = {};
    final dictHits = _dictionaryService.searchPrefix(prefix, languageCode, limit: 12);
    for (final w in dictHits) {
      final rank = _dictionaryService.getWordRank(w, languageCode);
      score[w] = rank >= 999999 ? 9.0 : log(rank + 2);
    }
    if (prefix.length >= 2) {
      final learned = PreferencesHelper().learnedWordFreq;
      learned.forEach((w, f) {
        if (w.length > lower.length && w.toLowerCase().startsWith(lower)) {
          // Only trust a learned word when it's a real word or was used repeatedly
          if (f < learnedValidThreshold && !_dictionaryService.containsExact(w, languageCode)) return;
          final base = score[w] ?? 8.5;
          score[w] = base - 1.6 * log(1 + f);
        }
      });
    }
    final entries = score.entries.toList()..sort((a, b) => a.value.compareTo(b.value));
    return entries.map((e) => e.key).take(limit).toList();
  }

  /// Gboard keeps the capitalisation the user started with: "Hel" → "Hello", "HEL" → "HELLO".
  List<SuggestionCandidate> _applyCase(List<SuggestionCandidate> list, String typed) {
    if (typed.isEmpty) return list;
    final first = typed[0];
    final startsUpper = first != first.toLowerCase();
    final allUpper = typed.length > 1 && typed == typed.toUpperCase() && typed != typed.toLowerCase();
    if (!startsUpper) return list;
    return list.map((c) {
      if (c.isLiteral || c.text.isEmpty) return c;
      final t = c.text;
      if (t[0] == t[0].toUpperCase() && t[0] == t[0].toLowerCase()) return c; // emoji / digits
      final text = allUpper ? t.toUpperCase() : t[0].toUpperCase() + t.substring(1);
      return SuggestionCandidate(
        text: text,
        isAutocorrect: c.isAutocorrect,
        isUserWord: c.isUserWord,
        isLiteral: c.isLiteral,
      );
    }).toList();
  }

  static const Map<String, String> _emojiTriggers = {
    'love': '❤️',
    'heart': '❤️',
    'miss': '🥺',
    'happy': '😊',
    'smile': '😊',
    'lol': '😂',
    'haha': '😂',
    'laugh': '😂',
    'sad': '😔',
    'sorry': '🙏',
    'thanks': '🙏',
    'thank': '🙏',
    'thank you': '🙏',
    'please': '🙏',
    'ok': '👍',
    'okay': '👍',
    'good': '👍',
    'great': '🔥',
    'awesome': '🔥',
    'fire': '🔥',
    'birthday': '🎂',
    'cake': '🎂',
    'party': '🎉',
    'congrats': '🎉',
    'coffee': '☕',
    'tea': '☕',
    'rain': '🌧️',
    'sun': '☀️',
    'moon': '🌙',
    'eid': '🌙',
    'sleep': '😴',
    'night': '🌙',
    'morning': '☀️',
    'food': '🍽️',
    'music': '🎵',
    'phone': '📱',
    'money': '💸',
    'ভালোবাসা': '❤️',
    'ভালোবাসি': '❤️',
    'খুশি': '😊',
    'হাসি': '😂',
    'কষ্ট': '😔',
    'দুঃখ': '😔',
    'ধন্যবাদ': '🙏',
    'মাফ': '🙏',
    'শুভ': '✨',
    'জন্মদিন': '🎂',
    'চা': '☕',
    'বৃষ্টি': '🌧️',
    'ঈদ': '🌙',
    'ঘুম': '😴',
    'রাত': '🌙',
    'সকাল': '☀️',
    'ভালো': '👍',
    'সুন্দর': '✨',
    'আলহামদুলিল্লাহ': '🤲',
    'ইনশাআল্লাহ': '🤲',
    'দোয়া': '🤲',
  };

  String? _contextualEmoji(String word, String? altBangla) {
    final low = word.trim().toLowerCase();
    if (_emojiTriggers.containsKey(low)) return _emojiTriggers[low];
    if (altBangla != null && _emojiTriggers.containsKey(altBangla)) {
      return _emojiTriggers[altBangla];
    }
    return null;
  }

  String? _evaluateInlineMath(String text) {
    final trimmed = text.trimRight();
    if (!trimmed.endsWith('=')) return null;
    final match = RegExp(r'(\d+(?:\.\d+)?)\s*([+\-*/])\s*(\d+(?:\.\d+)?)=$').firstMatch(trimmed);
    if (match == null) return null;

    final a = double.tryParse(match.group(1)!);
    final op = match.group(2)!;
    final b = double.tryParse(match.group(3)!);
    if (a == null || b == null) return null;

    double res;
    switch (op) {
      case '+':
        res = a + b;
        break;
      case '-':
        res = a - b;
        break;
      case '*':
        res = a * b;
        break;
      case '/':
        if (b == 0) return null;
        res = a / b;
        break;
      default:
        return null;
    }

    if (res == res.roundToDouble()) {
      return res.toInt().toString();
    }
    return res.toStringAsFixed(2).replaceFirst(RegExp(r'\.?0+$'), '');
  }
}
