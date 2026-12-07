import 'dart:collection';
import 'dart:isolate';
import 'package:flutter/services.dart' show rootBundle;
import '../../data/preferences_helper.dart';
import '../../languages/dictionaries/en_us_dictionary.dart';
import '../../languages/dictionaries/bn_bd_dictionary.dart';
import '../../languages/dictionaries/hi_dictionary.dart';
import '../../languages/dictionaries/ar_dictionary.dart';
import '../../languages/dictionaries/ur_dictionary.dart';

class DictionaryService {
  static final DictionaryService _instance = DictionaryService._internal();
  factory DictionaryService() => _instance;
  DictionaryService._internal();

  final Map<String, List<String>> _assetWords = {};
  final Map<String, HashSet<String>> _wordSets = {};
  final Map<String, Map<String, int>> _wordRanks = {};
  final Map<String, Map<String, List<String>>> _prefixBuckets = {};
  final Map<String, Map<int, List<String>>> _lengthBuckets = {};
  final Map<String, Map<String, String>> _deleteIndex = {};
  final Map<String, List<String>> _bnPhoneticIndex = {};
  final Map<String, Future<void>> _loadingFutures = {};

  static String _groupFor(String languageCode) {
    switch (languageCode) {
      case 'bn_avro':
      case 'bn_BD':
        return 'bn';
      case 'hi':
        return 'hi';
      case 'ar':
        return 'ar';
      case 'ur':
        return 'ur';
      case 'en_US':
      case 'en_UK':
      default:
        return 'en';
    }
  }

  static String _assetForGroup(String group) {
    switch (group) {
      case 'bn':
        return 'assets/dictionaries/bn_bd.txt';
      case 'hi':
        return 'assets/dictionaries/hi.txt';
      case 'ar':
        return 'assets/dictionaries/ar.txt';
      case 'ur':
        return 'assets/dictionaries/ur.txt';
      case 'en':
      default:
        return 'assets/dictionaries/en_us.txt';
    }
  }

  static List<String> _fallbackWordsForGroup(String group) {
    switch (group) {
      case 'bn':
        return BnBdDictionary.words;
      case 'hi':
        return HiDictionary.words;
      case 'ar':
        return ArDictionary.words;
      case 'ur':
        return UrDictionary.words;
      case 'en':
      default:
        return EnUsDictionary.words;
    }
  }

  /// Preloads full offline frequency wordlists cleanly on first use without blocking UI.
  Future<void> ensureLoaded(String languageCode) {
    final group = _groupFor(languageCode);
    if (_assetWords.containsKey(group)) return Future.value();
    return _loadingFutures[group] ??= _loadGroup(group);
  }

  /// Frees RAM for inactive language packs while retaining active language (+ 'en' for bilingual Avro).
  void evictUnusedLanguages(String activeLanguageCode) {
    final activeGroup = _groupFor(activeLanguageCode);
    final keep = <String>{activeGroup, 'en'};
    final keysToRemove = _assetWords.keys.where((g) => !keep.contains(g)).toList();
    for (final g in keysToRemove) {
      _assetWords.remove(g);
      _wordSets.remove(g);
      _wordRanks.remove(g);
      _prefixBuckets.remove(g);
      _lengthBuckets.remove(g);
      _deleteIndex.remove(g);
      _loadingFutures.remove(g);
      if (g == 'bn') {
        _bnPhoneticIndex.clear();
      }
    }
  }

  Future<void> _loadGroup(String group) async {
    try {
      final raw = await rootBundle.loadString(_assetForGroup(group));
      final fallback = _fallbackWordsForGroup(group);
      final built = await Isolate.run(() => _buildGroupInIsolate(group, raw, fallback));
      _assetWords[group] = built.words;
      _wordSets[group] = built.wordSet;
      _wordRanks[group] = built.wordRanks;
      _prefixBuckets[group] = built.prefixBuckets;
      _lengthBuckets[group] = built.lengthBuckets;
      _deleteIndex[group] = built.deleteIndex;
      if (group == 'bn') {
        _bnPhoneticIndex
          ..clear()
          ..addAll(built.bnPhoneticIndex);
      }
    } catch (_) {
      // Safe fallback when running in headless Dart tests without asset bundle
      final fallback = _fallbackWordsForGroup(group);
      _assetWords[group] = fallback;
      _buildIndices(group, fallback);
    }
  }

  static _BuiltGroupIndex _buildGroupInIsolate(
    String group,
    String raw,
    List<String> fallbackWords,
  ) {
    final lines = raw.split('\n');
    final List<String> merged = [];
    final HashSet<String> seen = HashSet<String>();

    void addWord(String rawWord) {
      final w = rawWord.trim();
      if (w.isEmpty) return;
      final low = w.toLowerCase();
      if (seen.add(low)) {
        merged.add(w);
      }
    }

    for (final w in fallbackWords) {
      addWord(w);
    }
    for (final line in lines) {
      addWord(line);
    }

    final HashSet<String> set = HashSet<String>();
    final Map<String, int> ranks = {};
    final Map<String, List<String>> prefix = {};
    final Map<int, List<String>> lengths = {};
    final Map<String, String> deletes = {};
    final Map<String, List<String>> bnPhonetic = {};

    final int symSpellLimit = merged.length < 9000 ? merged.length : 9000;

    for (int i = 0; i < merged.length; i++) {
      final w = merged[i];
      if (w.isEmpty) continue;
      final low = w.toLowerCase();
      set.add(low);
      ranks.putIfAbsent(low, () => i);

      final firstChar = low[0];
      prefix.putIfAbsent(firstChar, () => []).add(w);

      final len = low.length;
      final lenList = lengths.putIfAbsent(len, () => []);
      if (lenList.length < 600) {
        lenList.add(w);
      }

      if (i < symSpellLimit && len >= 3 && len <= 16) {
        for (int pos = 0; pos < len; pos++) {
          final del = '${low.substring(0, pos)}${low.substring(pos + 1)}';
          deletes.putIfAbsent(del, () => w);
        }
      }

      if (group == 'bn') {
        final skel = banglaToPhoneticSkeleton(w);
        if (skel.isNotEmpty) {
          final bucket = bnPhonetic.putIfAbsent(skel, () => []);
          if (bucket.length < 30) {
            bucket.add(w);
          }
        }
      }
    }

    return _BuiltGroupIndex(
      words: merged,
      wordSet: set,
      wordRanks: ranks,
      prefixBuckets: prefix,
      lengthBuckets: lengths,
      deleteIndex: deletes,
      bnPhoneticIndex: bnPhonetic,
    );
  }

  void _ensureSyncIndices(String group) {
    if (_wordSets.containsKey(group)) return;
    _buildIndices(group, _fallbackWordsForGroup(group));
  }

  void _buildIndices(String group, List<String> words) {
    final HashSet<String> set = HashSet<String>();
    final Map<String, int> ranks = {};
    final Map<String, List<String>> prefix = {};
    final Map<int, List<String>> lengths = {};
    final Map<String, String> deletes = {};

    final int symSpellLimit = words.length < 9000 ? words.length : 9000;

    for (int i = 0; i < words.length; i++) {
      final w = words[i];
      if (w.isEmpty) continue;
      final low = w.toLowerCase();
      set.add(low);
      ranks.putIfAbsent(low, () => i);

      final firstChar = low[0];
      prefix.putIfAbsent(firstChar, () => []).add(w);

      final len = low.length;
      final lenList = lengths.putIfAbsent(len, () => []);
      if (lenList.length < 600) {
        lenList.add(w);
      }

      if (i < symSpellLimit && len >= 3 && len <= 16) {
        for (int pos = 0; pos < len; pos++) {
          final del = '${low.substring(0, pos)}${low.substring(pos + 1)}';
          deletes.putIfAbsent(del, () => w);
        }
      }
    }

    _wordSets[group] = set;
    _wordRanks[group] = ranks;
    _prefixBuckets[group] = prefix;
    _lengthBuckets[group] = lengths;
    _deleteIndex[group] = deletes;

    if (group == 'bn') {
      _bnPhoneticIndex.clear();
      for (final w in words) {
        if (w.isEmpty) continue;
        final skel = banglaToPhoneticSkeleton(w);
        if (skel.isNotEmpty) {
          final bucket = _bnPhoneticIndex.putIfAbsent(skel, () => []);
          if (bucket.length < 30) {
            bucket.add(w);
          }
        }
      }
    }
  }

  List<String> getWordsForLanguage(String languageCode) {
    final group = _groupFor(languageCode);
    final userWords = PreferencesHelper().userDictionary;
    final base = _assetWords[group] ?? _fallbackWordsForGroup(group);
    if (userWords.isEmpty) return base;
    return [...userWords, ...base];
  }

  int wordCountForLanguage(String languageCode) {
    final group = _groupFor(languageCode);
    return (_assetWords[group] ?? _fallbackWordsForGroup(group)).length;
  }

  HashSet<String>? _userWordSetCache;
  List<String>? _userWordSetSource;

  HashSet<String> _userWordSet() {
    final src = PreferencesHelper().userDictionary;
    if (!identical(src, _userWordSetSource) || _userWordSetCache == null) {
      _userWordSetSource = src;
      _userWordSetCache = HashSet<String>.from(src.map((w) => w.toLowerCase()));
    }
    return _userWordSetCache!;
  }

  /// Fast O(1) check used by the autocorrect candidate generator ([lower] must be lowercase).
  bool isKnownWord(String lower, String languageCode) {
    if (lower.isEmpty) return false;
    if (_userWordSet().contains(lower)) return true;
    final group = _groupFor(languageCode);
    _ensureSyncIndices(group);
    return _wordSets[group]?.contains(lower) ?? false;
  }

  /// Returns the dictionary spelling (keeps capitalisation such as "I", "London").
  String canonicalForm(String lower, String languageCode) {
    final group = _groupFor(languageCode);
    _ensureSyncIndices(group);
    return _findCanonicalCase(group, lower);
  }

  bool containsExact(String word, String languageCode) {
    final clean = word.trim().toLowerCase();
    if (clean.isEmpty) return false;
    for (final uw in PreferencesHelper().userDictionary) {
      if (uw.toLowerCase() == clean) return true;
    }
    final group = _groupFor(languageCode);
    _ensureSyncIndices(group);
    return _wordSets[group]?.contains(clean) ?? false;
  }

  /// Returns lower index for higher-frequency words, or 999999 if not found.
  int getWordRank(String word, String languageCode) {
    final clean = word.trim().toLowerCase();
    if (clean.isEmpty) return 999999;
    final group = _groupFor(languageCode);
    _ensureSyncIndices(group);
    return _wordRanks[group]?[clean] ?? 999999;
  }

  /// O(1) lookup for edit-distance-1 errors (deletions, insertions, swaps, substitutions).
  String? findFastCorrection(String input, String languageCode) {
    final low = input.trim().toLowerCase();
    if (low.length < 2) return null;

    final group = _groupFor(languageCode);
    _ensureSyncIndices(group);
    final set = _wordSets[group]!;
    final deletes = _deleteIndex[group]!;

    // 1. Exact deletion hit -> input had an extra char (e.g. "helllo" -> "hello", "বাংলাা" -> "বাংলা")
    for (int i = 0; i < low.length; i++) {
      final del = '${low.substring(0, i)}${low.substring(i + 1)}';
      if (set.contains(del)) {
        return _findCanonicalCase(group, del);
      }
    }

    // 2. Adjacent character swap -> transposition (e.g. "teh" -> "the", "recieve" -> "receive")
    for (int i = 0; i < low.length - 1; i++) {
      final swapped =
          '${low.substring(0, i)}${low[i + 1]}${low[i]}${low.substring(i + 2)}';
      if (set.contains(swapped)) {
        return _findCanonicalCase(group, swapped);
      }
    }

    // 3. Direct SymSpell delete hit -> input missed 1 char (e.g. "tomorow" -> "tomorrow")
    if (deletes.containsKey(low)) {
      return deletes[low];
    }

    // 4. Delete-1 on input checked against deleteIndex -> 1 substituted char (e.g. "helo" or "বাংলাদেস")
    for (int i = 0; i < low.length; i++) {
      final del = '${low.substring(0, i)}${low.substring(i + 1)}';
      final candidate = deletes[del];
      if (candidate != null && (candidate.length - low.length).abs() <= 1) {
        return candidate;
      }
    }

    return null;
  }

  String _findCanonicalCase(String group, String lowerMatch) {
    final bucket = _prefixBuckets[group]?[lowerMatch[0]];
    if (bucket != null) {
      for (final w in bucket) {
        if (w.toLowerCase() == lowerMatch) return w;
      }
    }
    return lowerMatch;
  }

  List<String> getLengthBucketCandidates(int targetLen, String languageCode) {
    final group = _groupFor(languageCode);
    _ensureSyncIndices(group);
    final buckets = _lengthBuckets[group];
    if (buckets == null) return const [];
    return [
      ...?buckets[targetLen],
      ...?buckets[targetLen - 1],
      ...?buckets[targetLen + 1],
    ];
  }

  List<String> searchPrefix(String prefix, String languageCode, {int limit = 5}) {
    final clean = prefix.trim().toLowerCase();
    if (clean.isEmpty) return [];

    final List<String> matches = [];
    final HashSet<String> seen = HashSet<String>();

    for (final w in PreferencesHelper().userDictionary) {
      if (w.toLowerCase().startsWith(clean) && seen.add(w.toLowerCase())) {
        matches.add(w);
        if (matches.length >= limit) return matches;
      }
    }

    final group = _groupFor(languageCode);
    _ensureSyncIndices(group);
    final bucket = _prefixBuckets[group]?[clean[0]];
    if (bucket != null) {
      for (final w in bucket) {
        final low = w.toLowerCase();
        if (low.startsWith(clean) && seen.add(low)) {
          matches.add(w);
          if (matches.length >= limit) break;
        }
      }
    }
    return matches;
  }

  /// Searches the 18,000+ Bangla dictionary using a phonetic consonant-skeleton index
  /// so any Banglish spelling variation (e.g. valobasa, somossa, porikha, obostha)
  /// resolves to the right Bangla word in O(1) time.
  List<String> searchBnPhonetic(String roman, String parsedBangla, {int limit = 5}) {
    _ensureSyncIndices('bn');
    final skel = romanToPhoneticSkeleton(roman);
    if (skel.isEmpty) return const [];

    final List<String> candidates = [];
    final HashSet<String> seen = HashSet<String>();
    void collect(List<String>? list) {
      if (list == null) return;
      for (final w in list) {
        if (seen.add(w)) candidates.add(w);
      }
    }

    collect(_bnPhoneticIndex[skel]);

    // Fuzzy phonetic fallback: 1-char deletion on skeleton (catches dropped/extra Banglish letters)
    if (candidates.length < limit && skel.length >= 3) {
      for (int i = 0; i < skel.length; i++) {
        final del = '${skel.substring(0, i)}${skel.substring(i + 1)}';
        collect(_bnPhoneticIndex[del]);
        if (candidates.length >= 18) break;
      }
    }

    // Skeleton prefix fallback (e.g. typing "banglade" finds "বাংলাদেশ")
    if (candidates.length < limit && skel.length >= 3) {
      for (final entry in _bnPhoneticIndex.entries) {
        if (entry.key.startsWith(skel) && entry.key.length <= skel.length + 2) {
          collect(entry.value);
          if (candidates.length >= 18) break;
        }
      }
    }

    if (candidates.isEmpty) return const [];

    final parsedVowels = _extractBanglaVowels(parsedBangla);
    final scored = <MapEntry<String, double>>[];

    for (int i = 0; i < candidates.length; i++) {
      final word = candidates[i];
      final wordSkel = banglaToPhoneticSkeleton(word);
      final wordVowels = _extractBanglaVowels(word);
      double score = i * 0.5;
      if (word == parsedBangla) {
        score -= 50.0;
      } else if (wordSkel == skel) {
        score -= 20.0;
      }
      if (wordVowels == parsedVowels) {
        score -= 10.0;
      } else if (parsedVowels.isNotEmpty && wordVowels.isNotEmpty) {
        if (wordVowels[0] == parsedVowels[0]) score -= 3.0;
        if (wordVowels.length == parsedVowels.length) score -= 2.0;
      }
      if ((word.length - parsedBangla.length).abs() <= 1) {
        score -= 1.5;
      }
      scored.add(MapEntry(word, score));
    }

    scored.sort((a, b) => a.value.compareTo(b.value));
    return scored.take(limit).map((e) => e.key).toList();
  }

  static String _extractBanglaVowels(String s) {
    final sb = StringBuffer();
    for (int i = 0; i < s.length; i++) {
      final c = s[i];
      switch (c) {
        case 'আ':
        case 'া':
          sb.write('a');
          break;
        case 'ই':
        case 'ঈ':
        case 'ি':
        case 'ী':
          sb.write('i');
          break;
        case 'উ':
        case 'ঊ':
        case 'ু':
        case 'ূ':
          sb.write('u');
          break;
        case 'এ':
        case 'ে':
          sb.write('e');
          break;
        case 'ও':
        case 'ো':
          sb.write('o');
          break;
        case 'ঐ':
        case 'ৈ':
          sb.write('oi');
          break;
        case 'ঔ':
        case 'ৌ':
          sb.write('ou');
          break;
      }
    }
    return sb.toString();
  }

  static String banglaToPhoneticSkeleton(String bn) {
    final sb = StringBuffer();
    String last = '';
    void addCh(String ch) {
      if (ch.isEmpty || ch == last) return;
      sb.write(ch);
      last = ch;
    }

    for (int i = 0; i < bn.length; i++) {
      final ch = bn[i];
      // Keep leading vowel only
      if (i == 0) {
        if (ch == 'অ' || ch == 'ও') { addCh('o'); continue; }
        if (ch == 'আ') { addCh('a'); continue; }
        if (ch == 'ই' || ch == 'ঈ') { addCh('i'); continue; }
        if (ch == 'উ' || ch == 'ঊ') { addCh('u'); continue; }
        if (ch == 'এ' || ch == 'ঐ') { addCh('e'); continue; }
        if (ch == 'ঔ') { addCh('o'); continue; }
      }
      switch (ch) {
        case 'ক':
        case 'খ':
        case 'ক্ষ':
          addCh('k');
          break;
        case 'গ':
        case 'ঘ':
          addCh('g');
          break;
        case 'ঙ':
        case 'ং':
        case 'ন':
        case 'ণ':
        case 'ঞ':
          addCh('n');
          break;
        case 'চ':
        case 'ছ':
          addCh('c');
          break;
        case 'জ':
        case 'ঝ':
        case 'য':
          addCh('j');
          break;
        case 'ট':
        case 'ঠ':
        case 'ত':
        case 'থ':
        case 'ৎ':
          addCh('t');
          break;
        case 'ড':
        case 'ঢ':
        case 'দ':
        case 'ধ':
          addCh('d');
          break;
        case 'প':
        case 'ফ':
          addCh('p');
          break;
        case 'ব':
        case 'ভ':
          addCh('b');
          break;
        case 'ম':
          addCh('m');
          break;
        case 'র':
        case 'ড়':
        case 'ঢ়':
          addCh('r');
          break;
        case 'ল':
          addCh('l');
          break;
        case 'শ':
        case 'ষ':
        case 'স':
          addCh('s');
          break;
        case 'হ':
          addCh('h');
          break;
        case 'য়':
          addCh('y');
          break;
        case '্য':
          // Ya-phala: optional in Banglish (e.g. somossa vs shomoshya), skip
          break;
        case '্র':
          addCh('r');
          break;
      }
    }
    return sb.toString();
  }

  static String romanToPhoneticSkeleton(String roman) {
    var s = roman.toLowerCase().trim();
    if (s.isEmpty) return '';

    // Normalize common digraphs before stripping vowels
    s = s
        .replaceAll('kkh', 'k')
        .replaceAll('kh', 'k')
        .replaceAll('gh', 'g')
        .replaceAll('ng', 'n')
        .replaceAll('chh', 'c')
        .replaceAll('ch', 'c')
        .replaceAll('jh', 'j')
        .replaceAll('shh', 's')
        .replaceAll('sh', 's')
        .replaceAll('th', 't')
        .replaceAll('dh', 'd')
        .replaceAll('ph', 'p')
        .replaceAll('bh', 'b')
        .replaceAll('v', 'b')
        .replaceAll('f', 'p')
        .replaceAll('z', 'j')
        .replaceAll('q', 'k')
        .replaceAll('x', 'ks')
        .replaceAll('w', 'b');

    final sb = StringBuffer();
    String last = '';
    void addCh(String ch) {
      if (ch.isEmpty || ch == last) return;
      sb.write(ch);
      last = ch;
    }

    for (int i = 0; i < s.length; i++) {
      final ch = s[i];
      if (i == 0 && (ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u')) {
        if (ch == 'o' || ch == 'u') {
          addCh(ch);
        } else if (ch == 'e') {
          addCh('e');
        } else {
          addCh(ch);
        }
        continue;
      }
      if (ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u') {
        continue;
      }
      if (RegExp(r'[a-z]').hasMatch(ch)) {
        addCh(ch);
      }
    }
    return sb.toString();
  }
}

class _BuiltGroupIndex {
  final List<String> words;
  final HashSet<String> wordSet;
  final Map<String, int> wordRanks;
  final Map<String, List<String>> prefixBuckets;
  final Map<int, List<String>> lengthBuckets;
  final Map<String, String> deleteIndex;
  final Map<String, List<String>> bnPhoneticIndex;

  const _BuiltGroupIndex({
    required this.words,
    required this.wordSet,
    required this.wordRanks,
    required this.prefixBuckets,
    required this.lengthBuckets,
    required this.deleteIndex,
    required this.bnPhoneticIndex,
  });
}
