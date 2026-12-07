import 'package:flutter_test/flutter_test.dart';
import 'package:nox_keyboard/keyboard/engine/bangla_phonetic_engine.dart';

void main() {
  group('BanglaPhoneticEngine Tests', () {
    late BanglaPhoneticEngine engine;

    setUp(() {
      engine = BanglaPhoneticEngine();
    });

    test('Exact high-frequency dictionary matches', () {
      expect(engine.getExactWord('ami'), 'আমি');
      expect(engine.getExactWord('tumi'), 'তুমি');
      expect(engine.getExactWord('apni'), 'আপনি');
      expect(engine.getExactWord('bangla'), 'বাংলা');
      expect(engine.getExactWord('bangladesh'), 'বাংলাদেশ');
      expect(engine.getExactWord('dhaka'), 'ঢাকা');
      expect(engine.getExactWord('bhalobashi'), 'ভালোবাসি');
      expect(engine.getExactWord('kemon'), 'কেমন');
      expect(engine.getExactWord('dhonnobad'), 'ধন্যবাদ');
      expect(engine.getExactWord('shagotom'), 'স্বাগতম');
    });

    test('Phonetic suggestions prefix matching', () {
      final suggestions = engine.getPhoneticSuggestions('am');
      expect(suggestions.isNotEmpty, true);
      expect(suggestions.contains('আমি') || suggestions.contains('আমার') || suggestions.contains('আমাদের'), true);
    });

    test('Rule-based phonetic transliteration', () {
      final res = engine.parse('ami');
      expect(res, 'আমি');
    });

    test('Banglish SMS shorthand & conjuncts', () {
      expect(engine.getExactWord('kmn'), 'কেমন');
      expect(engine.getExactWord('vlo'), 'ভালো');
      expect(engine.getExactWord('shomossha'), 'সমস্যা');
    });

    test('Reverse-phonetic & consecutive vowel rules', () {
      expect(engine.parse('tui'), 'তুই');
      expect(engine.parse('bhai'), 'ভাই');
      expect(engine.getPhoneticSuggestions('valobasa').contains('ভালোবাসা'), true);
      expect(engine.getPhoneticSuggestions('obostha').contains('অবস্থা'), true);
      expect(engine.getPhoneticSuggestions('dhakar').contains('ঢাকার'), true);
      expect(engine.getPhoneticSuggestions('banglades').contains('বাংলাদেশ'), true);
      // Common words: Banglish dictionary wins (what you see is what you get on space)
      expect(engine.getTopCandidate('kormo'), 'কর্ম');
      expect(engine.getTopCandidate('dhormo'), 'ধর্ম');
      expect(engine.getTopCandidate('ortho'), 'অর্থ');
      expect(engine.getTopCandidate('kemon'), 'কেমন');
      // Names / unknown words keep the exact Avro transliteration
      expect(engine.parse('shahin'), 'শাহিন');
      expect(engine.parse('abir'), 'আবির');
      expect(engine.getPhoneticSuggestions('shahin').first, 'শাহিন');
    });

    test('Official Avro Phonetic rules', () {
      expect(engine.parse('amar sOnar bangla'), 'আমার সোনার বাংলা');
      expect(engine.parse('kemon'), 'কেমন');
      expect(engine.parse('bhalO'), 'ভালো');
      expect(engine.parse('Taka'), 'টাকা');
      expect(engine.parse('kOtha'), 'কোথা');
      expect(engine.parse('obostha'), 'অবস্থা');
      expect(engine.parse('kormo'), 'করম');
    });

    test('Learned choice becomes the first suggestion', () {
      engine.learnChoice('sohel', 'সোহেল');
      expect(engine.getTopCandidate('sohel'), 'সোহেল');
      engine.forgetChoice('sohel');
      expect(engine.getTopCandidate('sohel'), isNot('সোহেল'));
    });

    test('English words in Avro suggest natural Bangla pronunciation', () {
      expect(engine.getTopCandidate('option'), 'অপশন');
      expect(engine.getTopCandidate('optiongulo'), 'অপশনগুলো');
      expect(engine.getTopCandidate('setting'), 'সেটিং');
      expect(engine.getTopCandidate('action'), 'অ্যাকশন');
      expect(engine.getTopCandidate('station'), 'স্টেশন');
      expect(engine.getPhoneticSuggestions('opti').contains('অপশন'), true);
    });
  });
}
