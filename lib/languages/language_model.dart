import 'language_pack_loader.dart';

class LanguageModel {
  final String code;
  final String name;
  final String nativeName;
  final String flag;
  final bool isRtl;
  final bool hasPhonetic;
  final String script;
  final bool supportsAutoCap;
  final String dictionaryGroup;

  const LanguageModel({
    required this.code,
    required this.name,
    required this.nativeName,
    required this.flag,
    this.isRtl = false,
    this.hasPhonetic = false,
    this.script = 'Latin',
    this.supportsAutoCap = false,
    this.dictionaryGroup = 'en',
  });

  static const LanguageModel englishUs = LanguageModel(
    code: 'en_US',
    name: 'English (US)',
    nativeName: 'English (US)',
    flag: '🇺🇸',
    isRtl: false,
    hasPhonetic: false,
    script: 'Latin',
    supportsAutoCap: true,
    dictionaryGroup: 'en',
  );

  static const LanguageModel englishUk = LanguageModel(
    code: 'en_UK',
    name: 'English (UK)',
    nativeName: 'English (UK)',
    flag: '🇬🇧',
    isRtl: false,
    hasPhonetic: false,
    script: 'Latin',
    supportsAutoCap: true,
    dictionaryGroup: 'en',
  );

  static const LanguageModel banglaAvro = LanguageModel(
    code: 'bn_avro',
    name: 'Bangla (Avro Phonetic)',
    nativeName: 'বাংলা (অভ্র)',
    flag: '🇧🇩',
    isRtl: false,
    hasPhonetic: true,
    script: 'Bengali',
    supportsAutoCap: false,
    dictionaryGroup: 'bn',
  );

  static const LanguageModel bangla = LanguageModel(
    code: 'bn_BD',
    name: 'Bangla (Standard)',
    nativeName: 'বাংলা',
    flag: '🇧🇩',
    isRtl: false,
    hasPhonetic: false,
    script: 'Bengali',
    supportsAutoCap: false,
    dictionaryGroup: 'bn',
  );

  static const LanguageModel hindi = LanguageModel(
    code: 'hi',
    name: 'Hindi',
    nativeName: 'हिन्दी',
    flag: '🇮🇳',
    isRtl: false,
    hasPhonetic: false,
    script: 'Devanagari',
    supportsAutoCap: false,
    dictionaryGroup: 'hi',
  );

  static const LanguageModel arabic = LanguageModel(
    code: 'ar',
    name: 'Arabic',
    nativeName: 'العربية',
    flag: '🇸🇦',
    isRtl: true,
    hasPhonetic: false,
    script: 'Arabic',
    supportsAutoCap: false,
    dictionaryGroup: 'ar',
  );

  static const LanguageModel urdu = LanguageModel(
    code: 'ur',
    name: 'Urdu',
    nativeName: 'اردو',
    flag: '🇵🇰',
    isRtl: true,
    hasPhonetic: false,
    script: 'Arabic',
    supportsAutoCap: false,
    dictionaryGroup: 'ur',
  );

  static List<LanguageModel> get supportedLanguages => [
    banglaAvro,
    bangla,
    englishUs,
    englishUk,
    hindi,
    arabic,
    urdu,
    ...LanguagePackLoader().registeredModels,
  ];

  static LanguageModel findByCode(String code) {
    return supportedLanguages.firstWhere(
      (l) => l.code == code,
      orElse: () => englishUs,
    );
  }
}
