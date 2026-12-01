import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nox_keyboard/keyboard/engine/glide_typing_engine.dart';
import 'package:nox_keyboard/keyboard/layouts/english_layout.dart';
import 'package:nox_keyboard/languages/language_pack_loader.dart';
import 'package:nox_keyboard/keyboard/suggestions/dictionary_service.dart';
import 'package:nox_keyboard/keyboard/suggestions/ngram_predictor.dart';
import 'package:nox_keyboard/keyboard/suggestions/autocorrect_service.dart';
import 'package:nox_keyboard/keyboard/suggestions/suggestion_engine.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  group('Suggestions and Autocorrect Tests', () {
    test('DictionaryService prefix search', () {
      final service = DictionaryService();
      final results = service.searchPrefix('tha', 'en_US');
      expect(results.isNotEmpty, true);
      expect(results.contains('that') || results.contains('thanks') || results.contains('thank'), true);
    });

    test('NgramPredictor predicts next word', () {
      final predictor = NgramPredictor();
      final nextWords = predictor.predictNextWords('how are', 'en_US');
      expect(nextWords.contains('you'), true);
    });

    test('AutocorrectService detects common typos across English & Bangla', () {
      final autocorrect = AutocorrectService();
      expect(autocorrect.findCorrection('teh', 'en_US'), 'the');
      expect(autocorrect.findCorrection('adn', 'en_US'), 'and');
      expect(autocorrect.findCorrection('dont', 'en_US'), "don't");
      expect(autocorrect.findCorrection('tomorow', 'en_US'), 'tomorrow');
      expect(autocorrect.findCorrection('ভালবাসা', 'bn_BD'), 'ভালোবাসা');
      expect(autocorrect.findCorrection('বাংলাদেস', 'bn_BD'), 'বাংলাদেশ');
    });

    test('SuggestionEngine generates candidates including Bangla spell fix', () {
      final engine = SuggestionEngine();
      final candidates = engine.getSuggestions(
        composingWord: 'tha',
        contextBefore: '',
        languageCode: 'en_US',
        isBanglaPhonetic: false,
        autocorrectEnabled: true,
        nextWordEnabled: true,
      );
      expect(candidates.isNotEmpty, true);

      final bnCandidates = engine.getSuggestions(
        composingWord: 'বাংলাদেস',
        contextBefore: '',
        languageCode: 'bn_BD',
        isBanglaPhonetic: false,
        autocorrectEnabled: true,
        nextWordEnabled: true,
      );
      expect(bnCandidates.any((c) => c.text == 'বাংলাদেশ'), true);
    });

    test('Contextual emoji & bilingual Avro fallback', () {
      final engine = SuggestionEngine();
      final nextCandidates = engine.getSuggestions(
        composingWord: '',
        contextBefore: 'thank you',
        languageCode: 'en_US',
        isBanglaPhonetic: false,
        autocorrectEnabled: true,
        nextWordEnabled: true,
      );
      expect(nextCandidates.any((c) => c.text == '🙏'), true);

      final avroBilingual = engine.getSuggestions(
        composingWord: 'office',
        contextBefore: '',
        languageCode: 'bn_avro',
        isBanglaPhonetic: true,
        autocorrectEnabled: true,
        nextWordEnabled: true,
      );
      expect(avroBilingual.any((c) => c.text == 'office'), true);
      expect(AutocorrectService().findCorrection('thats', 'en_US'), "that's");
      expect(AutocorrectService().findCorrection('i', 'en_US'), 'I');
      DictionaryService().evictUnusedLanguages('en_US');
      expect(DictionaryService().containsExact('hello', 'en_US'), true);
    });

    test('LanguagePackLoader & GlideTypingEngine basic decoding', () {
      final loader = LanguagePackLoader();
      expect(loader.hasPack('es'), true);
      expect(loader.hasPack('fr'), true);
      final esPage = loader.getPage('es', isShifted: false, isCapsLock: false);
      expect(esPage != null && esPage.rows.length == 4, true);

      // Swipe path across 't' (0.45, 0.125) -> 'h' (0.61, 0.375) -> 'e' (0.25, 0.125)
      final page = EnglishLayout.getPage(isShifted: false, isCapsLock: false);
      final glideMatches = GlideTypingEngine().decodePath(
        normalizedPoints: const [
          Offset(0.45, 0.125),
          Offset(0.61, 0.375),
          Offset(0.25, 0.125),
        ],
        page: page,
        languageCode: 'en_US',
      );
      expect(glideMatches.contains('the'), true);
    });
  });
}
