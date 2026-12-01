import 'package:intl/intl.dart';
import '../../data/preferences_helper.dart';
import '../engine/bangla_phonetic_engine.dart';
import 'dictionary_service.dart';
import 'ngram_predictor.dart';
import 'autocorrect_service.dart';

class SuggestionCandidate {
  final String text;
  final bool isAutocorrect;
  final bool isUserWord;

  const SuggestionCandidate({
    required this.text,
    this.isAutocorrect = false,
    this.isUserWord = false,
  });
}

class SuggestionEngine {
  static final SuggestionEngine _instance = SuggestionEngine._internal();
  factory SuggestionEngine() => _instance;
  SuggestionEngine._internal();

  final DictionaryService _dictionaryService = DictionaryService();
  final NgramPredictor _ngramPredictor = NgramPredictor();
  final AutocorrectService _autocorrectService = AutocorrectService();
  final BanglaPhoneticEngine _banglaPhonetic = BanglaPhoneticEngine();

  List<SuggestionCandidate> getSuggestions({
    required String composingWord,
    required String contextBefore,
    required String languageCode,
    required bool isBanglaPhonetic,
    required bool autocorrectEnabled,
    required bool nextWordEnabled,
  }) {
    final List<SuggestionCandidate> candidates = [];

    // 0. Inline Math Calculator (e.g. "250+175=")
    final mathResult = _evaluateInlineMath(contextBefore + composingWord);
    if (mathResult != null) {
      candidates.add(SuggestionCandidate(text: mathResult, isAutocorrect: true));
      return candidates;
    }

    // 1. If currently typing a word
    if (composingWord.isNotEmpty) {
      final cleanLower = composingWord.toLowerCase();

      // Quick Date / Time chips
      if (cleanLower == 'today' || cleanLower == 'date' || cleanLower == 'আজ') {
        final formatted = DateFormat('dd MMM yyyy').format(DateTime.now());
        candidates.add(SuggestionCandidate(text: formatted, isAutocorrect: false));
      } else if (cleanLower == 'time' || cleanLower == 'সময়') {
        final formatted = DateFormat('hh:mm a').format(DateTime.now());
        candidates.add(SuggestionCandidate(text: formatted, isAutocorrect: false));
      }

      final prefs = PreferencesHelper();
      final shortcuts = prefs.customShortcuts;
      if (shortcuts.containsKey(cleanLower)) {
        candidates.add(SuggestionCandidate(text: composingWord));
        candidates.add(SuggestionCandidate(text: shortcuts[cleanLower]!, isAutocorrect: true, isUserWord: true));
      }

      // Prioritize user's personally learned words only after 2+ characters (never hijack 1st letter)
      if (languageCode != 'bn_avro' && composingWord.length >= 2) {
        final learnedMatches = prefs.searchLearnedPrefix(composingWord, limit: 2);
        for (final lw in learnedMatches) {
          if (!candidates.any((c) => c.text == lw)) {
            candidates.add(SuggestionCandidate(text: lw, isUserWord: true));
          }
        }
      }

      if (languageCode == 'bn_avro') {
        // Bangla Avro Phonetic Suggestions + Bangla spelling correction + Bilingual English fallback
        final phoneticMatches = _banglaPhonetic.getPhoneticSuggestions(composingWord, limit: 3);
        for (int i = 0; i < phoneticMatches.length; i++) {
          final text = phoneticMatches[i];
          if (!candidates.any((c) => c.text == text)) {
            candidates.add(
              SuggestionCandidate(
                text: text,
                isAutocorrect: candidates.isEmpty && i == 0,
              ),
            );
          }
        }
        if (phoneticMatches.isNotEmpty) {
          final parsedTop = phoneticMatches.first;
          final spellFix = _autocorrectService.findCorrection(parsedTop, 'bn_BD');
          if (spellFix != null && !candidates.any((c) => c.text == spellFix)) {
            candidates.add(SuggestionCandidate(text: spellFix, isAutocorrect: false));
          }
        }
        // Bilingual support: if user typed a valid English word in Avro mode, offer it as fallback
        if (cleanLower.length >= 3 &&
            _dictionaryService.containsExact(cleanLower, 'en_US') &&
            !candidates.any((c) => c.text.toLowerCase() == cleanLower)) {
          if (candidates.length >= 3) {
            candidates[2] = SuggestionCandidate(text: composingWord);
          } else {
            candidates.add(SuggestionCandidate(text: composingWord));
          }
        }
        final emoji = _contextualEmoji(composingWord, phoneticMatches.isNotEmpty ? phoneticMatches.first : null);
        if (emoji != null && candidates.length < 3) {
          candidates.add(SuggestionCandidate(text: emoji));
        }
      } else {
        // Direct language prefix + spell correction suggestions across ALL scripts
        final prefixMatches = _dictionaryService.searchPrefix(composingWord, languageCode, limit: 3);
        String? correction;
        if (candidates.isEmpty) {
          correction = _autocorrectService.findCorrection(composingWord, languageCode);
        }

        // Center candidate is autocorrect or exact top prefix match
        if (candidates.isEmpty && correction != null && correction.toLowerCase() != cleanLower) {
          candidates.add(SuggestionCandidate(text: composingWord)); // Raw literal typed on left
          candidates.add(SuggestionCandidate(text: correction, isAutocorrect: true)); // Corrected word highlighted
          for (final pm in prefixMatches) {
            if (pm != correction && !candidates.any((c) => c.text == pm)) {
              candidates.add(SuggestionCandidate(text: pm));
              break;
            }
          }
        } else if (prefixMatches.isNotEmpty) {
          if (candidates.isEmpty && prefixMatches.length >= 3) {
            candidates.add(SuggestionCandidate(text: prefixMatches[1]));
            candidates.add(SuggestionCandidate(text: prefixMatches[0], isAutocorrect: true));
            candidates.add(SuggestionCandidate(text: prefixMatches[2]));
          } else {
            if (candidates.isEmpty) {
              candidates.add(SuggestionCandidate(text: composingWord));
            }
            for (final m in prefixMatches) {
              if (!candidates.any((c) => c.text == m)) {
                candidates.add(SuggestionCandidate(text: m, isAutocorrect: candidates.length == 1));
              }
            }
          }
        } else if (candidates.isEmpty) {
          // No dictionary matches: present what user typed
          candidates.add(SuggestionCandidate(text: composingWord, isAutocorrect: false));
        }
      }
    } else if (nextWordEnabled && contextBefore.isNotEmpty) {
      // 2. Composing word is empty: prioritize user's learned follow-up words, then n-grams
      final tokens = contextBefore.trim().split(RegExp(r'\s+'));
      if (tokens.isNotEmpty) {
        final learnedNext = PreferencesHelper().getLearnedNextWords(tokens.last, limit: 2);
        for (final ln in learnedNext) {
          candidates.add(SuggestionCandidate(text: ln, isUserWord: true));
        }
      }
      final nextWords = _ngramPredictor.predictNextWords(contextBefore, languageCode, limit: 3);
      for (final nw in nextWords) {
        if (!candidates.any((c) => c.text == nw)) {
          candidates.add(SuggestionCandidate(text: nw));
        }
      }
      // Smart sentence starters right after '.', '।', '?', '!'
      if (candidates.isEmpty && RegExp(r'[.।?!]\s*$').hasMatch(contextBefore)) {
        final starters = (languageCode == 'bn_avro' || languageCode == 'bn_BD')
            ? const ['আমি', 'কেমন', 'ভালো']
            : const ['I', 'Thank', 'How'];
        for (final s in starters) {
          candidates.add(SuggestionCandidate(text: s));
        }
      }
      if (tokens.isNotEmpty) {
        final twoWords = tokens.length >= 2
            ? '${tokens[tokens.length - 2]} ${tokens.last}'
            : null;
        final emoji = (twoWords != null ? _contextualEmoji(twoWords, null) : null) ??
            _contextualEmoji(tokens.last, null);
        if (emoji != null && !candidates.any((c) => c.text == emoji)) {
          if (candidates.length >= 3) {
            candidates[2] = SuggestionCandidate(text: emoji);
          } else {
            candidates.add(SuggestionCandidate(text: emoji));
          }
        }
      }
    }

    return candidates.take(3).toList();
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
