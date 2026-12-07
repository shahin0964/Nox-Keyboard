import '../suggestions/dictionary_service.dart';
import 'avro_phonetic_data.dart';

class BanglaPhoneticEngine {
  static final BanglaPhoneticEngine _instance = BanglaPhoneticEngine._internal();
  factory BanglaPhoneticEngine() => _instance;
  BanglaPhoneticEngine._internal();

  // Common high-frequency phonetic dictionary mappings
  static const Map<String, String> _dictionary = {
    'ami': 'আমি',
    'amra': 'আমরা',
    'amar': 'আমার',
    'amader': 'আমাদের',
    'amake': 'আমাকে',
    'tumi': 'তুমি',
    'tomra': 'তোমরা',
    'tomar': 'তোমার',
    'tomader': 'তোমাদের',
    'tomake': 'তোমাকে',
    'apni': 'আপনি',
    'apnara': 'আপনারা',
    'apnar': 'আপনার',
    'apnader': 'আপনাদের',
    'she': 'সে',
    'tara': 'তারা',
    'tader': 'তাদের',
    'take': 'তাকে',
    'tini': 'তিনি',
    'bangla': 'বাংলা',
    'bangladesh': 'বাংলাদেশ',
    'ovro': 'অভ্র',
    'avro': 'অভ্র',
    'dhaka': 'ঢাকা',
    'assalamu': 'আসসালামু',
    'alaikum': 'আলাইকুম',
    'alhamdulillah': 'আলহামদুলিল্লাহ',
    'inshallah': 'ইনশাআল্লাহ',
    'mashallah': 'মাশাআল্লাহ',
    'subhanallah': 'সুবহানাল্লাহ',
    'shuvo': 'শুভ',
    'valo': 'ভালো',
    'valobashi': 'ভালোবাসি',
    'bhalobashi': 'ভালোবাসি',
    'bhalobasha': 'ভালোবাসা',
    'kemon': 'কেমন',
    'achen': 'আছেন',
    'acho': 'আছো',
    'achi': 'আছি',
    'ki': 'কী',
    'khobor': 'খবর',
    'dhonnobad': 'ধন্যবাদ',
    'shagotom': 'স্বাগতম',
    'shundor': 'সুন্দর',
    'desh': 'দেশ',
    'kichu': 'কিছু',
    'shomoy': 'সময়',
    'kaj': 'কাজ',
    'bhalo': 'ভালো',
    'khub': 'খুব',
    'onek': 'অনেক',
    'ekhon': 'এখন',
    'kokhon': 'কখন',
    'tokhon': 'তখন',
    'kothay': 'কোথায়',
    'keno': 'কেন',
    'kivabe': 'কীভাবে',
    'hobe': 'হবে',
    'hoyeche': 'হয়েছে',
    'hoye': 'হয়ে',
    'ache': 'আছে',
    'nai': 'নাই',
    'nei': 'নেই',
    'asche': 'আসছে',
    'ashbo': 'আসবো',
    'jachhi': 'যাচ্ছি',
    'jabo': 'যাবো',
    'dekhi': 'দেখি',
    'dekho': 'দেখো',
    'dekhun': 'দেখুন',
    'bolchi': 'বলছি',
    'bolbo': 'বলবো',
    'shunchen': 'শুনছেন',
    'shunchi': 'শুনছি',
    'chai': 'চাই',
    'chan': 'চান',
    'parbo': 'পারবো',
    'paren': 'পারেন',
    'shob': 'সব',
    'shobai': 'সবাই',
    'manush': 'মানুষ',
    'jibon': 'জীবন',
    'mon': 'মন',
    'bondhu': 'বন্ধু',
    'bhai': 'ভাই',
    'bon': 'বোন',
    'ma': 'মা',
    'baba': 'বাবা',
    'ghor': 'ঘর',
    'bari': 'বাড়ি',
    'shokal': 'সকাল',
    'dupur': 'দুপুর',
    'shondha': 'সন্ধ্যা',
    'raat': 'রাত',
    'din': 'দিন',
    'aaj': 'আজ',
    'kal': 'কাল',
    'porshu': 'পরশু',
    'bochor': 'বছর',
    'mash': 'মাস',
    'shoptaho': 'সপ্তাহ',
    'notun': 'নতুন',
    'puraton': 'পুরাতন',
    'shotti': 'সত্যি',
    'mitthe': 'মিথ্যা',
    'thik': 'ঠিক',
    'bhul': 'ভুল',
    'shanto': 'শান্ত',
    'alo': 'আলো',
    'andhar': 'অন্ধকার',
    'pani': 'পানি',
    'jol': 'জল',
    'khabar': 'খাবার',
    'cha': 'চা',
    'bhat': 'ভাত',
    'roti': 'রুটি',
    'mach': 'মাছ',
    'mangsho': 'মাংস',
    'sobji': 'সবজি',
    'fol': 'ফল',
    'boi': 'বই',
    'katha': 'কথা',
    'gaan': 'গান',
    'chobi': 'ছবি',
    'mobile': 'মোবাইল',
    'phone': 'ফোন',
    'computer': 'কম্পিউটার',
    'internet': 'ইন্টারনেট',
    'shikha': 'শিক্ষা',
    'school': 'স্কুল',
    'college': 'কলেজ',
    'university': 'বিশ্ববিদ্যালয়',
    'office': 'অফিস',
    'bazar': 'বাজার',
    'dokan': 'দোকান',
    'rasta': 'রাস্তা',
    'gari': 'গাড়ি',
    'train': 'ট্রেন',
    'bristy': 'বৃষ্টি',
    'rod': 'রোদ',
    'batas': 'বাতাস',
    'akash': 'আকাশ',
    'nodi': 'নদী',
    'shaghor': 'সাগর',
    'pahar': 'পাহাড়',
    'gram': 'গ্রাম',
    'shohor': 'শহর',
    'nam': 'নাম',
    'kothao': 'কোথাও',
    'ekta': 'একটা',
    'duto': 'দুটো',
    'tin': 'তিন',
    'char': 'চার',
    'paach': 'পাঁচ',
    'choy': 'ছয়',
    'shaat': 'সাত',
    'aat': 'আট',
    'noy': 'নয়',
    'dosh': 'দশ',
    'shoto': 'শত',
    'hazar': 'হাজার',
    'lakh': 'লাখ',
    'koti': 'কোটি',
    'prothom': 'প্রথম',
    'shesh': 'শেষ',
    'shuru': 'শুরু',
    'kintu': 'কিন্তু',
    'ebong': 'এবং',
    'othoba': 'অথবা',
    'karon': 'কারণ',
    'tai': 'তাই',
    'tobu': 'তবু',
    'jodi': 'যদি',
    'tobe': 'তবে',
    'shathe': 'সাথে',
    'por': 'পর',
    'age': 'আগে',
    'majhe': 'মাঝে',
    'bhetore': 'ভেতরে',
    'baire': 'বাইরে',
    'upore': 'উপরে',
    'niche': 'নিচে',
    'samne': 'সামনে',
    'pichone': 'পেছনে',
    'kache': 'কাছে',
    'dure': 'দূরে',
    'choto': 'ছোট',
    'boro': 'বড়',
    'esho': 'এসো',
    'ashun': 'আসুন',
    'jaan': 'যান',
    'jao': 'যাও',
    'koro': 'করো',
    'korun': 'করুন',
    'korchi': 'করছি',
    'korbo': 'করবো',
    'khushi': 'খুশি',
    'duhkho': 'দুঃখ',
    'koshto': 'কষ্ট',
    'anondo': 'আনন্দ',
    'bhalo_theko': 'ভালো থেকো',
    'shubhokal': 'শুভ সকাল',
    'shubhoraat': 'শুভ রাত্রি',
    // Common Banglish / SMS shorthand & everyday words
    'kmn': 'কেমন',
    'vlo': 'ভালো',
    'bhaloi': 'ভালোই',
    'tmi': 'তুমি',
    'tmr': 'তোমার',
    'amr': 'আমার',
    'apn': 'আপনি',
    'kn': 'কেন',
    'kno': 'কেন',
    'accha': 'আচ্ছা',
    'acha': 'আচ্ছা',
    'ase': 'আছে',
    'lagbe': 'লাগবে',
    'khabo': 'খাবো',
    'ghum': 'ঘুম',
    'ajke': 'আজকে',
    'kalke': 'কালকে',
    'bikel': 'বিকেল',
    'sakal': 'সকাল',
    'vai': 'ভাই',
    'vaiya': 'ভাইয়া',
    'apu': 'আপু',
    'kotha': 'কথা',
    'shomoshya': 'সমস্যা',
    'shomossha': 'সমস্যা',
    'shomadhan': 'সমাধান',
    'proyojon': 'প্রয়োজন',
    'dorkar': 'দরকার',
    'korte': 'করতে',
    'korso': 'করছো',
    'korcho': 'করছো',
    'korsen': 'করছেন',
    'korchen': 'করছেন',
    'asbo': 'আসবো',
    'ashchi': 'আসছি',
    'shuno': 'শুনো',
    'shunun': 'শুনুন',
    'boli': 'বলি',
    'sundor': 'সুন্দর',
    'chinta': 'চিন্তা',
    'obostha': 'অবস্থা',
    'ektu': 'একটু',
    'ekdom': 'একদম',
    'onno': 'অন্য',
    'aar': 'আর',
    'toh': 'তো',
    'naki': 'নাকি',
    'kobe': 'কবে',
    'koto': 'কত',
    'eid': 'ঈদ',
    'mubarak': 'মোবারক',
    'ramadan': 'রমজান',
    'namaz': 'নামাজ',
    'dua': 'দোয়া',
    'doya': 'দোয়া',
    'maaf': 'মাফ',
    'bishwas': 'বিশ্বাস',
    'mittha': 'মিথ্যা',
    'prem': 'প্রেম',
    'swapno': 'স্বপ্ন',
    'shopno': 'স্বপ্ন',
    'bristi': 'বৃষ্টি',
    'brishti': 'বৃষ্টি',
    'kormo': 'কর্ম',
    'dhormo': 'ধর্ম',
    'ortho': 'অর্থ',
    'surjo': 'সূর্য',
    'borno': 'বর্ণ',
    'sorbo': 'সর্ব',
  };

  // Check direct Banglish shorthand match (kmn, vlo, ami …)
  String? getExactWord(String roman) {
    return _dictionary[roman.toLowerCase()];
  }

  // ---------------------------------------------------------------------------
  // Learned choices: when the user picks a word from the suggestion strip for a
  // given roman spelling, that word becomes the first choice next time (Gboard
  // behaviour). Stored by KeyboardEngine via PreferencesHelper.
  // ---------------------------------------------------------------------------
  final Map<String, String> _learnedChoices = {};

  void loadLearnedChoices(Map<String, String> map) {
    _learnedChoices
      ..clear()
      ..addAll(map);
  }

  void learnChoice(String roman, String bangla) {
    final key = roman.toLowerCase();
    if (key.isEmpty || bangla.isEmpty) return;
    _learnedChoices[key] = bangla;
  }

  void forgetChoice(String roman) {
    _learnedChoices.remove(roman.toLowerCase());
  }

  String? learnedChoice(String roman) => _learnedChoices[roman.toLowerCase()];

  /// The word shown while composing AND committed on space.
  /// Both always come from here, so what the user sees is exactly what gets typed.
  String getTopCandidate(String roman) {
    final list = getPhoneticSuggestions(roman, limit: 1);
    return list.isNotEmpty ? list.first : parse(roman);
  }

  /// Normalises spelling ambiguities that Banglish cannot express
  /// (ি/ী, ু/ূ, শ/ষ/স, ণ/ন, final ো, hasanta …) so we can tell when a dictionary
  /// word is "the same word" as the Avro transliteration.
  static String _norm(String w) {
    final sb = StringBuffer();
    for (int i = 0; i < w.length; i++) {
      var c = w[i];
      switch (c) {
        case 'ী':
          c = 'ি';
          break;
        case 'ূ':
          c = 'ু';
          break;
        case 'ঈ':
          c = 'ই';
          break;
        case 'ঊ':
          c = 'উ';
          break;
        case 'শ':
        case 'ষ':
          c = 'স';
          break;
        case 'ণ':
          c = 'ন';
          break;
        case 'য':
          c = 'জ';
          break;
        case 'ৎ':
          c = 'ত';
          break;
        case '্':
        case 'ো':
        case 'ঁ':
          c = '';
          break;
      }
      sb.write(c);
    }
    return sb.toString();
  }

  // Get smart phonetic candidates backed by the 18,000+ word Bangla dictionary.
  // Index 0 is the best guess (Gboard-style), the raw Avro transliteration is
  // always present so names and new words can still be typed exactly.
  List<String> getPhoneticSuggestions(String roman, {int limit = 5}) {
    if (roman.isEmpty) return [];
    final clean = roman.toLowerCase();
    final List<String> results = [];
    void add(String? w) {
      if (w == null || w.isEmpty || results.contains(w)) return;
      results.add(w);
    }

    final dict = DictionaryService();
    final avro = parse(roman);
    final avroInDict = dict.containsExact(avro, 'bn_BD');

    // Tier A — confident first choices
    add(_learnedChoices[clean]);
    add(_dictionary[clean]);
    if (avroInDict) add(avro);

    // Dictionary words that are spelling-equivalent to the Avro output
    final variants = _generatePhoneticVariants(avro);
    final List<MapEntry<String, int>> rankedDictHits = [];
    for (final v in variants) {
      if (v.isEmpty || v == avro) continue;
      if (dict.containsExact(v, 'bn_BD')) {
        rankedDictHits.add(MapEntry(v, dict.getWordRank(v, 'bn_BD')));
      }
    }
    rankedDictHits.sort((a, b) => a.value.compareTo(b.value));

    final skeletonHits = clean.length >= 2
        ? dict.searchBnPhonetic(clean, avro, limit: 6)
        : const <String>[];

    final avroNorm = _norm(avro);
    String? strong;
    for (final w in [...rankedDictHits.map((e) => e.key), ...skeletonHits]) {
      // Only common words may replace the literal Avro output (keeps names intact).
      if (_norm(w) == avroNorm && dict.getWordRank(w, 'bn_BD') < 4000) {
        strong = w;
        break;
      }
    }
    // A high-frequency word with identical consonant skeleton & vowel pattern
    if (strong == null && skeletonHits.isNotEmpty && clean.length >= 3) {
      final first = skeletonHits.first;
      if (dict.getWordRank(first, 'bn_BD') < 3000 &&
          DictionaryService.banglaToPhoneticSkeleton(first) ==
              DictionaryService.romanToPhoneticSkeleton(clean) &&
          _vowelShape(first) == _vowelShape(avro)) {
        strong = first;
      }
    }
    if (results.isEmpty) add(strong);

    // Inflected forms (dhakar -> ঢাকার, desher -> দেশের)
    if (results.isEmpty && clean.length >= 4) {
      add(_tryInflectedBangla(clean, dict));
    }

    // Exact Avro output is always available (first when nothing better is known)
    add(avro);
    add(strong);

    for (final hit in rankedDictHits) {
      add(hit.key);
    }
    for (final sh in skeletonHits) {
      add(sh);
    }
    if (results.length < limit) add(_tryInflectedBangla(clean, dict));

    // Banglish shorthand prefix completions
    if (results.length < limit) {
      for (final entry in _dictionary.entries) {
        if (results.length >= limit) break;
        if (entry.key.length > clean.length && entry.key.startsWith(clean)) add(entry.value);
      }
    }

    // Prefix completions from the full Bangla dictionary
    if (results.length < limit && avro.isNotEmpty && clean.length >= 2) {
      for (final bp in dict.searchPrefix(avro, 'bn_BD', limit: limit)) {
        if (results.length >= limit) break;
        add(bp);
      }
    }

    return results.take(limit).toList();
  }

  static String _vowelShape(String s) {
    final sb = StringBuffer();
    for (int i = 0; i < s.length; i++) {
      switch (s[i]) {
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
        case 'ৈ':
        case 'ঐ':
          sb.write('y');
          break;
        case 'ৌ':
        case 'ঔ':
          sb.write('w');
          break;
      }
    }
    return sb.toString();
  }

  String? _tryInflectedBangla(String clean, DictionaryService dict) {
    const suffixes = [
      MapEntry('gulo', 'গুলো'),
      MapEntry('der', 'দের'),
      MapEntry('er', 'ের'),
      MapEntry('r', 'র'),
      MapEntry('te', 'তে'),
      MapEntry('ke', 'কে'),
      MapEntry('ra', 'রা'),
      MapEntry('ta', 'টা'),
      MapEntry('ti', 'টি'),
      MapEntry('ay', 'ায়'),
    ];
    for (final s in suffixes) {
      if (clean.endsWith(s.key) && clean.length - s.key.length >= 2) {
        final rootRoman = clean.substring(0, clean.length - s.key.length);
        final rootBn = _dictionary[rootRoman] ??
            dict.searchBnPhonetic(rootRoman, parse(rootRoman), limit: 1).firstOrNull;
        if (rootBn != null && rootBn.isNotEmpty) {
          final last = rootBn[rootBn.length - 1];
          final endsWithVowelKar = last == 'া' ||
              last == 'ি' ||
              last == 'ী' ||
              last == 'ু' ||
              last == 'ূ' ||
              last == 'ে' ||
              last == 'ো' ||
              last == 'ৈ' ||
              last == 'ৌ';
          if (s.key == 'r' && !endsWithVowelKar) continue;
          if (s.key == 'er' && endsWithVowelKar) {
            return '${rootBn}র';
          }
          if (s.key == 'ay' && last == 'া') {
            return '${rootBn}য়';
          }
          return '$rootBn${s.value}';
        }
      }
    }
    return null;
  }

  List<String> _generatePhoneticVariants(String base) {
    if (base.isEmpty) return const [];
    final Set<String> out = {base};

    // Avro leaves the final inherent vowel implicit (bhalo -> ভাল); Bangla words often
    // spell it with ো (ভালো, কালো) — offer that variant too.
    final lastCh = base[base.length - 1];
    if (RegExp(r'[\u0995-\u09B9\u09DC-\u09DF]').hasMatch(lastCh)) {
      out.add('${base}ো');
    }

    // Strip inherent 'ো' kar (e.g. কোতো -> কত, বোরো -> বর)
    if (base.contains('ো')) {
      out.add(base.replaceAll('ো', ''));
      final lastIdx = base.lastIndexOf('ো');
      if (lastIdx != -1) {
        out.add(base.substring(0, lastIdx) + base.substring(lastIdx + 1));
      }
    }

    // Common Bangla phonetic ambiguities (ত/ট, দ/ড, স/শ/ষ, ন/ণ, র/ড়, জ/য, ই/য়)
    final snapshot = out.toList();
    const swaps = <String, List<String>>{
      'ত': ['ট'],
      'ট': ['ত'],
      'দ': ['ড'],
      'ড': ['দ'],
      'স': ['শ', 'ষ'],
      'শ': ['স', 'ষ'],
      'ন': ['ণ'],
      'র': ['ড়'],
      'ড়': ['র'],
      'জ': ['য'],
      'ই': ['য়'],
    };

    for (final w in snapshot) {
      for (int i = 0; i < w.length; i++) {
        final ch = w[i];
        final alts = swaps[ch];
        if (alts == null) continue;
        for (final alt in alts) {
          out.add('${w.substring(0, i)}$alt${w.substring(i + 1)}');
        }
      }
    }
    return out.toList();
  }

  // ---------------------------------------------------------------------------
  // Avro Phonetic transliteration — faithful port of the official OmicronLab
  // rule engine (jsAvroPhonetic). Data lives in avro_phonetic_data.dart.
  // Examples: ami→আমি, kemon→কেমন, amar sOnar bangla→আমার সোনার বাংলা,
  // rri→ঋ, k``→ক্‌ (Avro rules: o after consonant = inherent vowel, O = ো, etc.)
  // ---------------------------------------------------------------------------
  final Map<String, String> _parseCache = {};

  String parse(String input) {
    if (input.isEmpty) return '';
    final cached = _parseCache[input];
    if (cached != null) return cached;
    final out = _avroParse(input);
    if (_parseCache.length > 400) _parseCache.clear();
    _parseCache[input] = out;
    return out;
  }

  static bool _isVowel(String c) => AvroData.vowel.contains(c.toLowerCase());
  static bool _isConsonant(String c) => AvroData.consonant.contains(c.toLowerCase());
  static bool _isPunctuation(String c) => !(_isVowel(c) || _isConsonant(c));

  static String _fixString(String input) {
    final sb = StringBuffer();
    for (int i = 0; i < input.length; i++) {
      final c = input[i];
      sb.write(AvroData.caseSensitive.contains(c.toLowerCase()) ? c : c.toLowerCase());
    }
    return sb.toString();
  }

  static bool _isExact(String needle, String hay, int start, int end, bool not) {
    final hit = start >= 0 && end < hay.length && hay.substring(start, end) == needle;
    return hit != not;
  }

  static String _avroParse(String input) {
    final fixed = _fixString(input);
    final out = StringBuffer();
    final len = fixed.length;
    for (int cur = 0; cur < len; cur++) {
      final start = cur;
      bool matched = false;
      for (final pattern in AvroData.patterns) {
        final end = cur + pattern.find.length;
        if (end > len || fixed.substring(start, end) != pattern.find) continue;
        final prev = start - 1;
        for (final rule in pattern.rules) {
          bool replace = true;
          for (final m in rule.matches) {
            final chk = m.type == 'suffix' ? end : prev;
            bool ok;
            switch (m.scope) {
              case 'punctuation':
                ok = (chk < 0 && m.type == 'prefix') ||
                    (chk >= len && m.type == 'suffix') ||
                    (chk >= 0 && chk < len && _isPunctuation(fixed[chk]));
                break;
              case 'vowel':
                ok = ((chk >= 0 && m.type == 'prefix') || (chk < len && m.type == 'suffix')) &&
                    chk >= 0 &&
                    chk < len &&
                    _isVowel(fixed[chk]);
                break;
              case 'consonant':
                ok = ((chk >= 0 && m.type == 'prefix') || (chk < len && m.type == 'suffix')) &&
                    chk >= 0 &&
                    chk < len &&
                    _isConsonant(fixed[chk]);
                break;
              case 'exact':
                final int s;
                final int e;
                if (m.type == 'suffix') {
                  s = end;
                  e = end + m.value.length;
                } else {
                  s = start - m.value.length;
                  e = start;
                }
                // _isExact already applies negation.
                if (!_isExact(m.value, fixed, s, e, m.negative)) {
                  replace = false;
                }
                ok = true;
                break;
              default:
                ok = true;
            }
            if (!replace) break;
            if (m.scope != 'exact' && (ok == m.negative)) {
              replace = false;
              break;
            }
          }
          if (replace) {
            out.write(rule.replace);
            cur = end - 1;
            matched = true;
            break;
          }
        }
        if (matched) break;
        out.write(pattern.replace);
        cur = end - 1;
        matched = true;
        break;
      }
      if (!matched) out.write(fixed[cur]);
    }
    return out.toString();
  }
}
