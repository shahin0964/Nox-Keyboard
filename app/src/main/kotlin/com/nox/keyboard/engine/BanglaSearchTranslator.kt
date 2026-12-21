package com.nox.keyboard.engine

/**
 * Turns a Bangla / Banglish search ("হাসি", "valobasha", "jonmodin") into an English GIF query
 * ("laugh", "love", "birthday"), so GIF search works in Bangla too. English passes through.
 */
object BanglaSearchTranslator {

    private val dict: Map<String, String> = mapOf(
        // feelings
        "হাসি" to "laugh", "hasi" to "laugh", "haha" to "laugh", "মজা" to "funny", "moja" to "funny",
        "ভালোবাসা" to "love", "valobasha" to "love", "bhalobasha" to "love", "valobasi" to "i love you",
        "ভালোবাসি" to "i love you", "প্রেম" to "romance", "prem" to "romance",
        "কান্না" to "crying", "kanna" to "crying", "দুঃখ" to "sad", "dukkho" to "sad", "kosto" to "sad", "কষ্ট" to "sad",
        "রাগ" to "angry", "rag" to "angry", "ভয়" to "scared", "voy" to "scared", "bhoy" to "scared",
        "অবাক" to "surprised", "obak" to "surprised", "লজ্জা" to "shy", "lojja" to "shy",
        "ঘুম" to "sleepy", "ghum" to "sleepy", "ক্লান্ত" to "tired", "klanto" to "tired",
        "খুশি" to "happy", "khushi" to "happy", "khusi" to "happy", "আনন্দ" to "excited", "anondo" to "excited",
        "বিরক্ত" to "annoyed", "birokto" to "annoyed", "চিন্তা" to "thinking", "chinta" to "thinking",
        // greetings & occasions
        "হ্যালো" to "hello", "hello" to "hello", "সালাম" to "salam", "salam" to "salam",
        "ধন্যবাদ" to "thank you", "dhonnobad" to "thank you", "thanks" to "thank you",
        "শুভ সকাল" to "good morning", "suvo sokal" to "good morning", "sokal" to "good morning",
        "শুভ রাত্রি" to "good night", "suvo ratri" to "good night", "ratri" to "good night",
        "জন্মদিন" to "happy birthday", "jonmodin" to "happy birthday", "birthday" to "happy birthday",
        "ঈদ" to "eid mubarak", "eid" to "eid mubarak", "ঈদ মোবারক" to "eid mubarak",
        "অভিনন্দন" to "congratulations", "ovinondon" to "congratulations", "congrats" to "congratulations",
        "বিয়ে" to "wedding", "biye" to "wedding", "নববর্ষ" to "happy new year", "noboborsho" to "happy new year",
        "বৈশাখ" to "celebration", "boishakh" to "celebration", "রমজান" to "ramadan", "ramjan" to "ramadan",
        "বিদায়" to "bye", "biday" to "bye", "bye" to "bye", "সরি" to "sorry", "sorry" to "sorry", "dukkhito" to "sorry",
        // actions
        "নাচ" to "dance", "nach" to "dance", "গান" to "singing", "gaan" to "singing", "gan" to "singing",
        "খাওয়া" to "eating", "khawa" to "eating", "খাবার" to "food", "khabar" to "food", "চা" to "tea", "cha" to "tea",
        "হাততালি" to "clapping", "hattali" to "clapping", "আলিঙ্গন" to "hug", "hug" to "hug", "jhoriye" to "hug",
        "চুমু" to "kiss", "chumu" to "kiss", "দৌড়" to "running", "dour" to "running",
        "হ্যাঁ" to "yes", "ha" to "yes", "না" to "no", "na" to "no", "ঠিক আছে" to "ok", "thik ache" to "ok",
        "অপেক্ষা" to "waiting", "opekkha" to "waiting", "পড়া" to "studying", "pora" to "studying",
        // things & animals
        "বিড়াল" to "cat", "biral" to "cat", "কুকুর" to "dog", "kukur" to "dog", "বাঘ" to "tiger", "bagh" to "tiger",
        "ক্রিকেট" to "cricket", "cricket" to "cricket", "ফুটবল" to "football", "football" to "football",
        "বৃষ্টি" to "rain", "bristi" to "rain", "brishti" to "rain", "ফুল" to "flowers", "ful" to "flowers", "phul" to "flowers",
        "টাকা" to "money", "taka" to "money", "বাংলাদেশ" to "bangladesh", "bangladesh" to "bangladesh"
    )

    /** English query for GIF search. */
    fun toEnglish(raw: String): String {
        val q = raw.trim().lowercase()
        if (q.isEmpty()) return ""
        dict[q]?.let { return it }
        // Translate word by word, keep unknown words as typed
        val parts = q.split(Regex("\\s+")).map { w -> dict[w] ?: w }
        return parts.joinToString(" ")
    }

    /** Bangla word(s) to look for in sticker titles. */
    fun stickerKeywords(raw: String): List<String> {
        val q = raw.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val out = LinkedHashSet<String>()
        out.add(q)
        if (q.any { it in 'a'..'z' }) out.add(AvroPhoneticEngine.transliterate(q))
        dict.filterValues { it == dict[q] }.keys.filter { k -> k.any { it in '\u0980'..'\u09FF' } }.forEach { out.add(it) }
        return out.toList()
    }
}
