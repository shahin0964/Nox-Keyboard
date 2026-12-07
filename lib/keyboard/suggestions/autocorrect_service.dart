import 'dart:math';
import 'dictionary_service.dart';

/// Gboard-style autocorrect.
///
/// Rules:
///  * A word that is already valid (dictionary, user dictionary, learned) is NEVER changed.
///  * Only clear misspellings are corrected: keyboard-neighbour substitutions, swapped
///    letters, missing / doubled letters (edit distance 1), and for longer words a
///    conservative edit distance 2.
///  * Candidates are ranked by keyboard geometry + word frequency, not by "first hit".
///  * Proper nouns, ALL-CAPS, words with digits and very short words are left alone.
class AutocorrectService {
  static final AutocorrectService _instance = AutocorrectService._internal();
  factory AutocorrectService() => _instance;
  AutocorrectService._internal();

  /// Unambiguous typos only. Slang expansions (gonna, msg, pls …) are intentionally NOT here —
  /// Gboard never rewrites what you meant to type.
  static const Map<String, String> _commonTypos = {
    'teh': 'the',
    'hte': 'the',
    'adn': 'and',
    'nad': 'and',
    'taht': 'that',
    'thta': 'that',
    'waht': 'what',
    'wiht': 'with',
    'recieve': 'receive',
    'recieved': 'received',
    'beleive': 'believe',
    'seperate': 'separate',
    'becuase': 'because',
    'becasue': 'because',
    'definatly': 'definitely',
    'definately': 'definitely',
    'tomorow': 'tomorrow',
    'tommorow': 'tomorrow',
    'tommorrow': 'tomorrow',
    'im': "I'm",
    'ive': "I've",
    'dont': "don't",
    'cant': "can't",
    'wont': "won't",
    'didnt': "didn't",
    'doesnt': "doesn't",
    'isnt': "isn't",
    'arent': "aren't",
    'wasnt': "wasn't",
    'werent': "weren't",
    'hasnt': "hasn't",
    'havent': "haven't",
    'hadnt': "hadn't",
    'couldnt': "couldn't",
    'wouldnt': "wouldn't",
    'shouldnt': "shouldn't",
    'youre': "you're",
    'youve': "you've",
    'youll': "you'll",
    'theyre': "they're",
    'theyve': "they've",
    'theyll': "they'll",
    'thats': "that's",
    'whats': "what's",
    'theres': "there's",
    'heres': "here's",
    'wheres': "where's",
    'shes': "she's",
    'alot': 'a lot',
    'occured': 'occurred',
    'thier': 'their',
    'untill': 'until',
    'wich': 'which',
    'freind': 'friend',
    'goverment': 'government',
    'enviroment': 'environment',
    'begining': 'beginning',
    'truely': 'truly',
    'wierd': 'weird',
    'ভালবাসা': 'ভালোবাসা',
    'বাংলাদেস': 'বাংলাদেশ',
    'বাঙলাদেশ': 'বাংলাদেশ',
    'সন্দুর': 'সুন্দর',
    'ধন্যবাধ': 'ধন্যবাদ',
    'কেমোন': 'কেমন',
    'ব্যাবহার': 'ব্যবহার',
    'পরিক্ষা': 'পরীক্ষা',
    'সমসসা': 'সমস্যা',
    'প্রয়জন': 'প্রয়োজন',
  };

  /// Words that look like typos to a frequency list but are real & common in chat.
  static const Set<String> _neverCorrect = {
    'ok', 'okay', 'lol', 'omg', 'btw', 'idk', 'brb', 'thx', 'pls', 'plz', 'msg', 'u', 'ur',
    'gonna', 'wanna', 'gotta', 'haha', 'hehe', 'hmm', 'yeah', 'yep', 'nope', 'bro', 'sis',
    'lets', 'its', 'were', 'well', 'hell', 'shell', 'wed', 'cause', 'tho', 'coz',
  };

  Map<String, String>? _lastAutocorrection;
  Map<String, String>? get lastAutocorrection => _lastAutocorrection;

  void recordAutocorrect(String original, String corrected) {
    _lastAutocorrection = {'original': original, 'corrected': corrected};
  }

  void clearLastAutocorrect() {
    _lastAutocorrection = null;
  }

  /// Fast check whether [input] is a known word (dictionary / user dictionary).
  bool isValidWord(String input, String languageCode) {
    final lower = input.toLowerCase();
    if (lower.isEmpty) return false;
    final dict = DictionaryService();
    if (dict.isKnownWord(lower, languageCode)) return true;
    // Accept possessives / contractions of known words: "john's", "it's"
    if (lower.endsWith("'s") && dict.isKnownWord(lower.substring(0, lower.length - 2), languageCode)) {
      return true;
    }
    return false;
  }

  String? findCorrection(String input, String languageCode) {
    final isEnglish = languageCode.startsWith('en');
    if (isEnglish && input == 'i') return 'I';
    if (input.length < 2) return null;
    final lower = input.toLowerCase();

    // 1. Known unambiguous typo map
    final common = _commonTypos[lower];
    if (common != null) {
      if (common.toLowerCase() == lower) return null;
      return _matchCase(input, common);
    }

    if (input.length < 3) return null;
    if (_neverCorrect.contains(lower)) return null;
    if (RegExp(r'\d').hasMatch(input)) return null;

    // Leave ALL-CAPS and camelCase / mixed-case words alone (acronyms, brand names).
    if (isEnglish) {
      final hasUpper = input != lower;
      final allCaps = input == input.toUpperCase();
      if (hasUpper && allCaps) return null;
      if (hasUpper && input.substring(1) != input.substring(1).toLowerCase()) return null;
    }

    // 2. Never touch an already valid word.
    if (isValidWord(input, languageCode)) return null;

    final dict = DictionaryService();

    if (isEnglish && RegExp(r"^[a-z']+$").hasMatch(lower)) {
      final best = _bestLatinCorrection(lower, languageCode, dict);
      if (best != null) return _matchCase(input, dict.canonicalForm(best, languageCode));
      return null;
    }

    // 3. Other scripts: SymSpell edit-distance-1 index + length buckets.
    final fastMatch = dict.findFastCorrection(lower, languageCode);
    if (fastMatch != null && fastMatch.toLowerCase() != lower) {
      return _matchCase(input, fastMatch);
    }
    final candidates = dict.getLengthBucketCandidates(lower.length, languageCode);
    String? bestMatch;
    int bestDist = 99;
    int bestRank = 1 << 30;
    int scanned = 0;
    for (final word in candidates) {
      if (++scanned > 600) break;
      final wLow = word.toLowerCase();
      if (wLow.isEmpty || wLow[0] != lower[0]) continue;
      final dist = _levenshtein(lower, wLow);
      if (dist == 0) continue;
      final rank = dict.getWordRank(wLow, languageCode);
      if (dist < bestDist || (dist == bestDist && rank < bestRank)) {
        bestDist = dist;
        bestRank = rank;
        bestMatch = word;
      }
    }
    if (bestMatch != null && bestDist <= (input.length > 5 ? 2 : 1)) {
      return _matchCase(input, bestMatch);
    }
    return null;
  }

  /// Generates every edit-distance-1 candidate, scores with keyboard geometry and frequency.
  String? _bestLatinCorrection(String w, String lang, DictionaryService dict) {
    const letters = 'abcdefghijklmnopqrstuvwxyz';
    final Map<String, double> scored = {};

    void consider(String cand, double editCost) {
      if (cand.isEmpty || cand == w) return;
      if (!dict.isKnownWord(cand, lang)) return;
      final rank = dict.getWordRank(cand, lang);
      // Frequency prior: common words win ties, rare dictionary words are penalised.
      final freqPenalty = rank >= 999999 ? 0.9 : log(rank + 2) / log(25000) * 0.9;
      var cost = editCost + freqPenalty;
      // First letter is rarely wrong.
      if (cand[0] != w[0]) cost += 0.45;
      final prev = scored[cand];
      if (prev == null || cost < prev) scored[cand] = cost;
    }

    final n = w.length;
    // deletion (user typed an extra letter); doubled letters are the cheapest
    for (int i = 0; i < n; i++) {
      final cand = w.substring(0, i) + w.substring(i + 1);
      final doubled = (i > 0 && w[i] == w[i - 1]) || (i + 1 < n && w[i] == w[i + 1]);
      final neighbourExtra = (i > 0 && _isNeighbour(w[i], w[i - 1])) ||
          (i + 1 < n && _isNeighbour(w[i], w[i + 1]));
      consider(cand, doubled ? 0.3 : (neighbourExtra ? 0.55 : 0.85));
    }
    // transposition
    for (int i = 0; i < n - 1; i++) {
      if (w[i] == w[i + 1]) continue;
      final cand = w.substring(0, i) + w[i + 1] + w[i] + w.substring(i + 2);
      consider(cand, 0.5);
    }
    // substitution (neighbouring keys are cheap)
    for (int i = 0; i < n; i++) {
      for (int c = 0; c < letters.length; c++) {
        final ch = letters[c];
        if (ch == w[i]) continue;
        final cand = w.substring(0, i) + ch + w.substring(i + 1);
        consider(cand, _isNeighbour(w[i], ch) ? 0.4 : 1.0);
      }
    }
    // insertion (user missed a letter); doubling an existing letter is cheap
    for (int i = 0; i <= n; i++) {
      for (int c = 0; c < letters.length; c++) {
        final ch = letters[c];
        final cand = w.substring(0, i) + ch + w.substring(i);
        final doubling = (i > 0 && w[i - 1] == ch) || (i < n && w[i] == ch);
        consider(cand, doubling ? 0.35 : 0.75);
      }
    }
    // apostrophe contractions: "youd" -> "you'd"
    for (int i = 1; i < n; i++) {
      consider("${w.substring(0, i)}'${w.substring(i)}", 0.3);
    }

    if (scored.isEmpty && n >= 5) {
      // Conservative edit distance 2 using keyboard-weighted Levenshtein over same-length words.
      final candidates = dict.getLengthBucketCandidates(n, lang);
      int scanned = 0;
      for (final word in candidates) {
        if (++scanned > 1800) break;
        final low = word.toLowerCase();
        if (low.isEmpty || low[0] != w[0]) continue;
        final d = _spatialLevenshtein(w, low);
        if (d <= 1.4) consider(low, d + 0.4);
      }
    }

    if (scored.isEmpty) return null;
    final best = scored.entries.reduce((a, b) => a.value <= b.value ? a : b);
    // Confidence threshold: short words need a very cheap edit.
    final limit = n <= 3 ? 0.95 : (n <= 5 ? 1.45 : 1.85);
    return best.value <= limit ? best.key : null;
  }

  /// Ranked alternatives for the suggestion strip (does not require high confidence).
  List<String> alternatives(String input, String languageCode, {int limit = 3}) {
    final lower = input.toLowerCase();
    if (lower.length < 3 || !languageCode.startsWith('en')) return const [];
    if (!RegExp(r"^[a-z']+$").hasMatch(lower)) return const [];
    final dict = DictionaryService();
    final List<MapEntry<String, int>> found = [];
    final seen = <String>{};
    void add(String c) {
      if (c != lower && seen.add(c) && dict.isKnownWord(c, languageCode)) {
        found.add(MapEntry(c, dict.getWordRank(c, languageCode)));
      }
    }
    for (int i = 0; i < lower.length; i++) {
      add(lower.substring(0, i) + lower.substring(i + 1));
      final neigh = _qwertyNeighbors[lower[i]] ?? '';
      for (int k = 0; k < neigh.length; k++) {
        add(lower.substring(0, i) + neigh[k] + lower.substring(i + 1));
      }
    }
    for (int i = 0; i < lower.length - 1; i++) {
      add(lower.substring(0, i) + lower[i + 1] + lower[i] + lower.substring(i + 2));
    }
    found.sort((a, b) => a.value.compareTo(b.value));
    return found.take(limit).map((e) => _matchCase(input, dict.canonicalForm(e.key, languageCode))).toList();
  }

  static bool _isNeighbour(String a, String b) {
    final n = _qwertyNeighbors[a];
    return n != null && n.contains(b);
  }

  static const Map<String, String> _qwertyNeighbors = {
    'q': 'wa',
    'w': 'qeas',
    'e': 'wrsd',
    'r': 'etdf',
    't': 'ryfg',
    'y': 'tugh',
    'u': 'yijh',
    'i': 'uokj',
    'o': 'iplk',
    'p': 'ol',
    'a': 'qwsz',
    's': 'awedxz',
    'd': 'serfcx',
    'f': 'drtgvc',
    'g': 'ftyhbv',
    'h': 'gyujnb',
    'j': 'huikmn',
    'k': 'jiolm',
    'l': 'kop',
    'z': 'asx',
    'x': 'zsdc',
    'c': 'xdfv',
    'v': 'cfgb',
    'b': 'vghn',
    'n': 'bhjm',
    'm': 'njk',
  };

  double _spatialLevenshtein(String s1, String s2) {
    final m = s1.length;
    final n = s2.length;
    List<double> prev = List<double>.generate(n + 1, (j) => j.toDouble());
    List<double> curr = List<double>.filled(n + 1, 0.0);

    for (int i = 1; i <= m; i++) {
      curr[0] = i.toDouble();
      final ch1 = s1[i - 1];
      for (int j = 1; j <= n; j++) {
        final ch2 = s2[j - 1];
        double subCost = 0.0;
        if (ch1 != ch2) {
          subCost = _isNeighbour(ch1, ch2) ? 0.45 : 1.0;
        }
        final del = prev[j] + 1.0;
        final ins = curr[j - 1] + 1.0;
        final sub = prev[j - 1] + subCost;
        curr[j] = min(min(del, ins), sub);
      }
      final tmp = prev;
      prev = curr;
      curr = tmp;
    }
    return prev[n];
  }

  int _levenshtein(String s1, String s2) {
    final m = s1.length;
    final n = s2.length;
    List<int> prev = List<int>.generate(n + 1, (j) => j);
    List<int> curr = List<int>.filled(n + 1, 0);

    for (int i = 1; i <= m; i++) {
      curr[0] = i;
      final c1 = s1.codeUnitAt(i - 1);
      for (int j = 1; j <= n; j++) {
        final cost = (c1 == s2.codeUnitAt(j - 1)) ? 0 : 1;
        final del = prev[j] + 1;
        final ins = curr[j - 1] + 1;
        final sub = prev[j - 1] + cost;
        curr[j] = min(min(del, ins), sub);
      }
      final tmp = prev;
      prev = curr;
      curr = tmp;
    }
    return prev[n];
  }

  String _matchCase(String original, String corrected) {
    if (original.isEmpty || corrected.isEmpty) return corrected;
    if (original.length > 1 && original == original.toUpperCase() && original != original.toLowerCase()) {
      return corrected.toUpperCase();
    }
    if (original[0] == original[0].toUpperCase() && original[0] != original[0].toLowerCase()) {
      return corrected[0].toUpperCase() + corrected.substring(1);
    }
    return corrected;
  }
}
