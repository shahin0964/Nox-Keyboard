package com.nox.keyboard.languages

import com.nox.keyboard.languages.composers.BengaliNativeComposer
import com.nox.keyboard.languages.composers.BengaliPhoneticComposer
import com.nox.keyboard.languages.composers.ChinesePinyinComposer
import com.nox.keyboard.languages.composers.DevanagariComposer
import com.nox.keyboard.languages.composers.DirectTextComposer
import com.nox.keyboard.languages.composers.HangulComposer
import com.nox.keyboard.languages.composers.JapaneseRomajiComposer
import com.nox.keyboard.languages.composers.VietnameseTelexComposer

/**
 * Curated offline built-in language packs covering all 20 global priority languages
 * (including both Bengali Phonetic and Bengali Native Script packs).
 */
object BuiltInLanguagePacks {

    private val coreLicense = LicenseInfo(
        spdxId = "Apache-2.0",
        attribution = "Nox Studios Core Linguistic Pack (Unicode CLDR-aligned layouts & curated core vocabulary)",
        sourceNote = "Bundled offline within Nox Keyboard; no third-party proprietary dictionaries.",
    )

    private val qwertyLayout = LanguageKeyboardLayout(
        row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        row3 = listOf("z", "x", "c", "v", "b", "n", "m"),
    )

    fun all(): List<LanguagePack> = listOf(
        english(),
        bengaliPhonetic(),
        bengaliNative(),
        hindi(),
        arabic(),
        urdu(),
        spanish(),
        french(),
        german(),
        portuguese(),
        russian(),
        turkish(),
        chinesePinyin(),
        japaneseRomaji(),
        koreanHangul(),
        indonesian(),
        vietnamese(),
        thai(),
        persian(),
        italian(),
        dutch(),
    )

    fun english() = LanguagePack(
        metadata = LanguageMetadata("en_US", "en-US", "English", "English", "Latin"),
        layout = qwertyLayout,
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "en-US",
            listOf(
                "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
                "hello", "world", "keyboard", "thank", "please", "welcome", "good", "morning",
                "today", "tomorrow", "message", "android", "system", "privacy", "security",
            ),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun bengaliPhonetic() = LanguagePack(
        metadata = LanguageMetadata("bn_BD_phonetic", "bn-BD", "Bengali (Phonetic)", "বাংলা (ফোনেটিক)", "Bengali"),
        layout = qwertyLayout.copy(rightPunctuation = "।", extraPunctuation = listOf("৳", "?", "!")),
        inputMethod = InputMethodKind.PHONETIC,
        composerFactory = ::BengaliPhoneticComposer,
        dictionary = OfflineDictionary(
            "bn-BD",
            listOf(
                "আমি", "তুমি", "আমরা", "বাংলা", "বাংলাদেশ", "ধন্যবাদ", "স্বাগতম",
                "ভালো", "কেমন", "আছেন", "নমস্কার", "সালাম", "কীবোর্ড", "সময়", "মানুষ",
            ),
            mapOf(
                "ami" to listOf("আমি"),
                "bangla" to listOf("বাংলা", "বাংলাদেশ"),
                "bangladesh" to listOf("বাংলাদেশ"),
                "dhonnobad" to listOf("ধন্যবাদ"),
                "valo" to listOf("ভালো"),
                "kemon" to listOf("কেমন"),
            ),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun bengaliNative() = LanguagePack(
        metadata = LanguageMetadata("bn_BD_native", "bn-BD", "Bengali (Native)", "বাংলা", "Bengali"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("অ", "আ", "ই", "ঈ", "উ", "এ", "ও", "ক", "খ", "গ"),
            row2 = listOf("চ", "জ", "ট", "ত", "থ", "দ", "ধ", "ন", "প", "ব"),
            row3 = listOf("ভ", "ম", "য", "র", "ল", "শ", "স", "হ", "্", "ং"),
            leftPunctuation = ",",
            rightPunctuation = "।",
            extraPunctuation = listOf("৳", "?", "!"),
        ),
        inputMethod = InputMethodKind.INDIC_COMPOSITION,
        composerFactory = ::BengaliNativeComposer,
        dictionary = bengaliPhonetic().dictionary,
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun hindi() = LanguagePack(
        metadata = LanguageMetadata("hi_IN", "hi-IN", "Hindi", "हिन्दी", "Devanagari"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("अ", "आ", "इ", "ई", "उ", "ए", "ओ", "क", "ख", "ग"),
            row2 = listOf("च", "ज", "ट", "त", "थ", "द", "ध", "न", "प", "ब"),
            row3 = listOf("भ", "म", "य", "र", "ल", "व", "श", "स", "ह", "्"),
            leftPunctuation = ",",
            rightPunctuation = "।",
            extraPunctuation = listOf("₹", "?", "!"),
        ),
        inputMethod = InputMethodKind.INDIC_COMPOSITION,
        composerFactory = ::DevanagariComposer,
        dictionary = OfflineDictionary(
            "hi-IN",
            listOf(
                "नमस्ते", "धन्यवाद", "भारत", "हिन्दी", "आप", "मैं", "हम", "अच्छा",
                "स्वागत", "कृपया", "समय", "दोस्त", "परिवार", "संदेश",
            ),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun arabic() = LanguagePack(
        metadata = LanguageMetadata("ar", "ar", "Arabic", "العربية", "Arabic", ScriptDirection.RTL),
        layout = LanguageKeyboardLayout(
            row1 = listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح"),
            row2 = listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك"),
            row3 = listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "د"),
            leftPunctuation = "،",
            rightPunctuation = ".",
            extraPunctuation = listOf("؟", "؛"),
        ),
        inputMethod = InputMethodKind.RTL_DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "ar",
            listOf(
                "مرحبا", "شكرا", "السلام", "عليكم", "أهلا", "العربية",
                "صباح", "الخير", "مساء", "نعم", "كيف", "حالك",
            ),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun urdu() = LanguagePack(
        metadata = LanguageMetadata("ur_PK", "ur-PK", "Urdu", "اردو", "Arabic", ScriptDirection.RTL),
        layout = LanguageKeyboardLayout(
            row1 = listOf("ق", "و", "ع", "ر", "ت", "ے", "ء", "ی", "ہ", "پ"),
            row2 = listOf("ا", "س", "د", "ف", "گ", "ح", "ج", "ک", "ل", "ش"),
            row3 = listOf("ز", "خ", "چ", "ب", "ن", "م", "ں", "ٹ", "ڈ", "ڑ"),
            leftPunctuation = "،",
            rightPunctuation = "۔",
            extraPunctuation = listOf("؟", "؛"),
        ),
        inputMethod = InputMethodKind.RTL_DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "ur-PK",
            listOf(
                "سلام", "شکریہ", "اردو", "پاکستان", "خوش", "آمدید",
                "کیسے", "ہیں", "آپ", "بہت", "اچھا",
            ),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun spanish() = LanguagePack(
        metadata = LanguageMetadata("es_ES", "es-ES", "Spanish", "Español", "Latin"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ"),
            row3 = listOf("z", "x", "c", "v", "b", "n", "m"),
            extraPunctuation = listOf("¿", "¡"),
        ),
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "es-ES",
            listOf("hola", "gracias", "español", "buenos", "días", "por", "favor", "mañana", "amigo"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun french() = LanguagePack(
        metadata = LanguageMetadata("fr_FR", "fr-FR", "French", "Français", "Latin"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
            row2 = listOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
            row3 = listOf("w", "x", "c", "v", "b", "n", "é"),
            extraPunctuation = listOf("«", "»", "ç"),
        ),
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "fr-FR",
            listOf("bonjour", "merci", "français", "salut", "bienvenue", "demain", "aujourd'hui"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun german() = LanguagePack(
        metadata = LanguageMetadata("de_DE", "de-DE", "German", "Deutsch", "Latin"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("q", "w", "e", "r", "t", "z", "u", "i", "o", "p"),
            row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ü"),
            row3 = listOf("y", "x", "c", "v", "b", "n", "m", "ä", "ö"),
            extraPunctuation = listOf("ß"),
        ),
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "de-DE",
            listOf("hallo", "danke", "deutsch", "bitte", "guten", "morgen", "straße", "über"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun portuguese() = LanguagePack(
        metadata = LanguageMetadata("pt_BR", "pt-BR", "Portuguese", "Português", "Latin"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ç"),
            row3 = listOf("z", "x", "c", "v", "b", "n", "m"),
        ),
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "pt-BR",
            listOf("olá", "obrigado", "português", "bom", "dia", "não", "você", "coração"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun russian() = LanguagePack(
        metadata = LanguageMetadata("ru_RU", "ru-RU", "Russian", "Русский", "Cyrillic"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з"),
            row2 = listOf("ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж"),
            row3 = listOf("я", "ч", "с", "м", "и", "т", "ь", "б", "ю"),
        ),
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "ru-RU",
            listOf("привет", "спасибо", "русский", "доброе", "утро", "пожалуйста", "мир"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun turkish() = LanguagePack(
        metadata = LanguageMetadata("tr_TR", "tr-TR", "Turkish", "Türkçe", "Latin"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("q", "w", "e", "r", "t", "y", "u", "ı", "o", "p"),
            row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ş"),
            row3 = listOf("z", "x", "c", "v", "b", "n", "m", "ö", "ç"),
            extraPunctuation = listOf("ğ", "ü"),
        ),
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "tr-TR",
            listOf("merhaba", "teşekkürler", "türkçe", "günaydın", "lütfen", "güzel"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun chinesePinyin() = LanguagePack(
        metadata = LanguageMetadata("zh_CN", "zh-CN", "Chinese (Pinyin)", "中文 (拼音)", "Han"),
        layout = qwertyLayout.copy(leftPunctuation = "，", rightPunctuation = "。", extraPunctuation = listOf("？", "！")),
        inputMethod = InputMethodKind.PINYIN_IME,
        composerFactory = ::ChinesePinyinComposer,
        dictionary = OfflineDictionary(
            "zh-CN",
            listOf("你好", "中国", "谢谢", "再见", "朋友", "世界"),
            mapOf(
                "ni" to listOf("你", "尼", "拟"),
                "hao" to listOf("好", "号", "豪"),
                "nihao" to listOf("你好", "您好"),
                "zhong" to listOf("中", "重", "种"),
                "guo" to listOf("国", "果", "过"),
                "zhongguo" to listOf("中国"),
                "xie" to listOf("谢", "写", "些"),
                "xiexie" to listOf("谢谢"),
                "wo" to listOf("我", "握"),
                "shi" to listOf("是", "时", "事"),
                "shijie" to listOf("世界"),
                "pengyou" to listOf("朋友"),
                "zaijian" to listOf("再见"),
            ),
        ),
        predictionConfig = PredictionConfig(maxCandidates = 6),
        license = coreLicense,
    )

    fun japaneseRomaji() = LanguagePack(
        metadata = LanguageMetadata("ja_JP", "ja-JP", "Japanese (Romaji)", "日本語", "Kana/Kanji"),
        layout = qwertyLayout.copy(leftPunctuation = "、", rightPunctuation = "。", extraPunctuation = listOf("「", "」")),
        inputMethod = InputMethodKind.ROMAJI_IME,
        composerFactory = ::JapaneseRomajiComposer,
        dictionary = OfflineDictionary(
            "ja-JP",
            listOf("日本", "こんにちは", "ありがとう", "東京", "世界"),
            mapOf(
                "にほん" to listOf("日本", "にほん", "ニホン"),
                "こんにちは" to listOf("こんにちは", "今日は"),
                "ありがとう" to listOf("ありがとう", "有難う"),
                "とうきょう" to listOf("東京", "とうきょう"),
                "せかい" to listOf("世界", "せかい"),
                "おはよう" to listOf("おはよう", "お早う"),
            ),
        ),
        predictionConfig = PredictionConfig(maxCandidates = 6),
        license = coreLicense,
    )

    fun koreanHangul() = LanguagePack(
        metadata = LanguageMetadata("ko_KR", "ko-KR", "Korean (Hangul)", "한국어", "Hangul"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("ㅂ", "ㅈ", "ㄷ", "ㄱ", "ㅅ", "ㅛ", "ㅕ", "ㅑ", "ㅐ", "ㅔ"),
            row2 = listOf("ㅁ", "ㄴ", "ㅇ", "ㄹ", "ㅎ", "ㅗ", "ㅓ", "ㅏ", "ㅣ"),
            row3 = listOf("ㅋ", "ㅌ", "ㅊ", "ㅍ", "ㅠ", "ㅜ", "ㅡ"),
        ),
        inputMethod = InputMethodKind.HANGUL_AUTOMATA,
        composerFactory = ::HangulComposer,
        dictionary = OfflineDictionary(
            "ko-KR",
            listOf("한글", "한국어", "안녕하세요", "감사합니다", "사랑", "친구", "가나"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun indonesian() = LanguagePack(
        metadata = LanguageMetadata("id_ID", "id-ID", "Indonesian", "Bahasa Indonesia", "Latin"),
        layout = qwertyLayout,
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "id-ID",
            listOf("halo", "terima", "kasih", "selamat", "pagi", "indonesia", "teman"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun vietnamese() = LanguagePack(
        metadata = LanguageMetadata("vi_VN", "vi-VN", "Vietnamese (Telex)", "Tiếng Việt", "Latin"),
        layout = qwertyLayout,
        inputMethod = InputMethodKind.TELEX_DIACRITIC,
        composerFactory = ::VietnameseTelexComposer,
        dictionary = OfflineDictionary(
            "vi-VN",
            listOf("xin", "chào", "cảm", "ơn", "việt", "nam", "tiếng", "đẹp"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun thai() = LanguagePack(
        metadata = LanguageMetadata("th_TH", "th-TH", "Thai", "ไทย", "Thai"),
        layout = LanguageKeyboardLayout(
            row1 = listOf("ก", "ข", "ค", "ง", "จ", "ช", "ด", "ต", "ท", "น"),
            row2 = listOf("บ", "ป", "พ", "ม", "ย", "ร", "ล", "ว", "ส", "ห"),
            row3 = listOf("อ", "ะ", "า", "ิ", "ี", "ุ", "ู", "เ", "แ", "ไ"),
        ),
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "th-TH",
            listOf("สวัสดี", "ขอบคุณ", "ไทย", "ภาษา", "สบายดี"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun persian() = LanguagePack(
        metadata = LanguageMetadata("fa_IR", "fa-IR", "Persian", "فارسی", "Arabic", ScriptDirection.RTL),
        layout = LanguageKeyboardLayout(
            row1 = listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح"),
            row2 = listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک"),
            row3 = listOf("پ", "گ", "چ", "ژ", "ر", "د", "و", "ز", "ذ", "ج"),
            leftPunctuation = "،",
            rightPunctuation = ".",
            extraPunctuation = listOf("؟", "؛"),
        ),
        inputMethod = InputMethodKind.RTL_DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "fa-IR",
            listOf("سلام", "ممنون", "فارسی", "خوش", "آمدید", "صبح", "بخیر"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun italian() = LanguagePack(
        metadata = LanguageMetadata("it_IT", "it-IT", "Italian", "Italiano", "Latin"),
        layout = qwertyLayout,
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "it-IT",
            listOf("ciao", "grazie", "italiano", "buongiorno", "prego", "perché", "città"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )

    fun dutch() = LanguagePack(
        metadata = LanguageMetadata("nl_NL", "nl-NL", "Dutch", "Nederlands", "Latin"),
        layout = qwertyLayout,
        inputMethod = InputMethodKind.DIRECT,
        composerFactory = ::DirectTextComposer,
        dictionary = OfflineDictionary(
            "nl-NL",
            listOf("hallo", "dank", "nederlands", "goedemorgen", "alstublieft", "vriend"),
        ),
        predictionConfig = PredictionConfig(),
        license = coreLicense,
    )
}
