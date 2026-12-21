package com.nox.keyboard.engine

/**
 * Ridmik / Avro-compatible Bengali Phonetic composition engine.
 * Converts Latin phonetic sequences into accurate Unicode Bengali with
 * context-aware vowels/kars, conjuncts (হসন্ত), ref, j-fola, r-fola, and
 * multi-candidate ranked output.
 */
object AvroPhoneticEngine {

    private val commonOverrides: Map<String, List<String>> = mapOf(
        "ami" to listOf("আমি", "অমি"),
        "amar" to listOf("আমার", "অমর"),
        "amake" to listOf("আমাকে"),
        "amader" to listOf("আমাদের"),
        "amra" to listOf("আমরা"),
        "tumi" to listOf("তুমি"),
        "tomar" to listOf("তোমার"),
        "tomake" to listOf("তোমাকে"),
        "tomra" to listOf("তোমরা"),
        "apni" to listOf("আপনি"),
        "apnar" to listOf("আপনার"),
        "apnake" to listOf("আপনাকে"),
        "apnara" to listOf("আপনারা"),
        "kemon" to listOf("কেমন"),
        "acho" to listOf("আছো", "আছ"),
        "achen" to listOf("আছেন"),
        "achi" to listOf("আছি"),
        "ache" to listOf("আছে"),
        "valo" to listOf("ভালো", "ভাল"),
        "bhalo" to listOf("ভালো", "ভাল"),
        "bhalobashi" to listOf("ভালোবাসি", "ভালবাসি"),
        "valobashi" to listOf("ভালোবাসি", "ভালবাসি"),
        "bangla" to listOf("বাংলা", "বাঙলা"),
        "bangladesh" to listOf("বাংলাদেশ"),
        "dhaka" to listOf("ঢাকা"),
        "dhonnobad" to listOf("ধন্যবাদ"),
        "shuvo" to listOf("শুভ"),
        "sokal" to listOf("সকাল"),
        "shokal" to listOf("সকাল"),
        "bikal" to listOf("বিকাল", "বিকেল"),
        "rat" to listOf("রাত"),
        "din" to listOf("দিন"),
        "aj" to listOf("আজ"),
        "ajke" to listOf("আজকে"),
        "kal" to listOf("কাল"),
        "kalke" to listOf("কালকে"),
        "ekhon" to listOf("এখন"),
        "takhon" to listOf("তখন"),
        "kokhon" to listOf("কখন"),
        "kothay" to listOf("কোথায়"),
        "keno" to listOf("কেন", "কেনো"),
        "kivabe" to listOf("কীভাবে", "কিভাবে"),
        "kibhabe" to listOf("কীভাবে", "কিভাবে"),
        "ki" to listOf("কি", "কী"),
        "ke" to listOf("কে"),
        "na" to listOf("না"),
        "ha" to listOf("হ্যাঁ", "হা"),
        "hea" to listOf("হ্যাঁ"),
        "hyan" to listOf("হ্যাঁ"),
        "ji" to listOf("জি", "জী"),
        "vai" to listOf("ভাই"),
        "bhai" to listOf("ভাই"),
        "vaiya" to listOf("ভাইয়া"),
        "apu" to listOf("আপু"),
        "bondhu" to listOf("বন্ধু"),
        "kotha" to listOf("কথা"),
        "kaj" to listOf("কাজ"),
        "shomoy" to listOf("সময়"),
        "somoy" to listOf("সময়"),
        "manush" to listOf("মানুষ"),
        "desh" to listOf("দেশ"),
        "bhasha" to listOf("ভাষা"),
        "vasa" to listOf("ভাষা", "ভাসা"),
        "shikkha" to listOf("শিক্ষা"),
        "porikkha" to listOf("পরীক্ষা"),
        "shundor" to listOf("সুন্দর"),
        "sundor" to listOf("সুন্দর"),
        "onek" to listOf("অনেক"),
        "khub" to listOf("খুব"),
        "ektu" to listOf("একটু"),
        "shob" to listOf("সব"),
        "sob" to listOf("সব"),
        "shobai" to listOf("সবাই"),
        "sobai" to listOf("সবাই"),
        "kisu" to listOf("কিছু"),
        "kichu" to listOf("কিছু"),
        "ekta" to listOf("একটা"),
        "duita" to listOf("দুইটা"),
        "tinta" to listOf("তিনটা"),
        "korbo" to listOf("করবো", "করব"),
        "korchi" to listOf("করছি"),
        "koro" to listOf("করো", "কর"),
        "koren" to listOf("করেন"),
        "kora" to listOf("করা"),
        "kore" to listOf("করে"),
        "hobe" to listOf("হবে"),
        "hoy" to listOf("হয়"),
        "hoye" to listOf("হয়ে"),
        "hoyeche" to listOf("হয়েছে"),
        "hoiche" to listOf("হইছে", "হয়েছে"),
        "chilo" to listOf("ছিল", "ছিলো"),
        "jabo" to listOf("যাবো", "যাব"),
        "jachi" to listOf("যাচ্ছি"),
        "ashbo" to listOf("আসবো", "আসব"),
        "asbo" to listOf("আসবো", "আসব"),
        "dekho" to listOf("দেখো", "দেখ"),
        "bolo" to listOf("বলো", "বল"),
        "bolchi" to listOf("বলছি"),
        "thakbo" to listOf("থাকবো", "থাকব"),
        "parbo" to listOf("পারবো", "পারব"),
        "pari" to listOf("পারি"),
        "lagbe" to listOf("লাগবে"),
        "lage" to listOf("লাগে"),
        "dorkar" to listOf("দরকার"),
        "proyojon" to listOf("প্রয়োজন"),
        "thik" to listOf("ঠিক"),
        "accha" to listOf("আচ্ছা"),
        "acha" to listOf("আচ্ছা"),
        "inshallah" to listOf("ইনশাআল্লাহ"),
        "alhamdulillah" to listOf("আলহামদুলিল্লাহ"),
        "assalamu" to listOf("আসসালামু"),
        "alaikum" to listOf("আলাইকুম"),
        "eid" to listOf("ঈদ"),
        "mubarak" to listOf("মোবারক"),
        "mobile" to listOf("মোবাইল"),
        "phone" to listOf("ফোন"),
        "keyboard" to listOf("কিবোর্ড"),
        "nox" to listOf("নক্স")
    )

    private val vowelFull = mapOf(
        "rri" to "ঋ",
        "OI" to "ঐ",
        "OU" to "ঔ",
        "oo" to "উ",
        "ee" to "ঈ",
        "aa" to "আ",
        "a" to "আ",
        "A" to "আ",
        "i" to "ই",
        "I" to "ঈ",
        "u" to "উ",
        "U" to "ঊ",
        "e" to "এ",
        "E" to "এ",
        "o" to "অ",
        "O" to "ও"
    )

    private val vowelKar = mapOf(
        "rri" to "ৃ",
        "OI" to "ৈ",
        "OU" to "ৌ",
        "oo" to "ু",
        "ee" to "ী",
        "aa" to "া",
        "a" to "া",
        "A" to "া",
        "i" to "ি",
        "I" to "ী",
        "u" to "ু",
        "U" to "ূ",
        "e" to "ে",
        "E" to "ে",
        "o" to "", // inherent অ
        "O" to "ো"
    )

    private val consonants = linkedMapOf(
        // 3-char clusters first
        "kSh" to "ক্ষ",
        "kkh" to "ক্ষ",
        "chh" to "ছ",
        "ngk" to "ঙ্ক",
        "ngg" to "ঙ্গ",
        "shh" to "ষ",
        // 2-char digraphs
        "kh" to "খ",
        "gh" to "ঘ",
        "Ng" to "ঙ",
        "ng" to "ং",
        "ch" to "চ",
        "jh" to "ঝ",
        "NG" to "ঞ",
        "Th" to "ঠ",
        "Dh" to "ঢ",
        "th" to "থ",
        "dh" to "ধ",
        "ph" to "ফ",
        "bh" to "ভ",
        "sh" to "শ",
        "Sh" to "ষ",
        "Rh" to "ঢ়",
        "t`" to "ৎ",
        "gy" to "জ্ঞ",
        "jNG" to "জ্ঞ",
        // 1-char consonants
        "k" to "ক",
        "g" to "গ",
        "c" to "চ",
        "j" to "জ",
        "T" to "ট",
        "D" to "ড",
        "N" to "ণ",
        "t" to "ত",
        "d" to "দ",
        "n" to "ন",
        "p" to "প",
        "f" to "ফ",
        "b" to "ব",
        "v" to "ভ",
        "m" to "ম",
        "z" to "য",
        "Z" to "্য",
        "r" to "র",
        "l" to "ল",
        "S" to "শ",
        "s" to "স",
        "h" to "হ",
        "R" to "ড়",
        "y" to "য়",
        "w" to "ও",
        "x" to "ক্স",
        "q" to "ক"
    )

    private val banglaDigits = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )

    private enum class PrevType { NONE, CONSONANT, VOWEL, OTHER }

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        val lower = input.lowercase()
        // What the user picked before for this exact Banglish spelling wins
        BanglishLearner.lookup(lower)?.let { return it }
        commonOverrides[lower]?.firstOrNull()?.let { return it }
        // Correctly spelled English word → its real Bangla pronunciation (computer → কম্পিউটার)
        EnglishBanglaLexicon.lookup(input)?.let { return it }
        return convertCore(input, preferInitialAAsAA = true, preferFinalOAsKar = false)
    }

    fun getCandidates(input: String, maxCount: Int = 5): List<String> {
        if (input.isEmpty()) return emptyList()
        val out = LinkedHashSet<String>()
        val lower = input.lowercase()

        BanglishLearner.lookup(lower)?.let { out.add(it) }
        commonOverrides[lower]?.forEach { out.add(it) }
        EnglishBanglaLexicon.lookup(input)?.let { out.add(it) }

        out.add(convertCore(input, preferInitialAAsAA = true, preferFinalOAsKar = false))
        out.add(convertCore(input, preferInitialAAsAA = true, preferFinalOAsKar = true))
        out.add(convertCore(input, preferInitialAAsAA = false, preferFinalOAsKar = false))

        // Common s/sh & b/v alternatives for everyday Banglish
        if (lower.contains("s") && !lower.contains("sh")) {
            out.add(convertCore(input.replace("s", "sh"), preferInitialAAsAA = true, preferFinalOAsKar = false))
        }
        if (lower.endsWith("i")) {
            val alt = input.dropLast(1) + "I"
            out.add(convertCore(alt, preferInitialAAsAA = true, preferFinalOAsKar = false))
        }

        // Always keep raw English as last fallback option in suggestion strip
        out.add(input)
        return out.filter { it.isNotBlank() }.take(maxCount)
    }

    private fun convertCore(
        input: String,
        preferInitialAAsAA: Boolean,
        preferFinalOAsKar: Boolean
    ): String {
        val sb = StringBuilder(input.length * 2)
        var i = 0
        var prev = PrevType.NONE

        while (i < input.length) {
            val remaining = input.substring(i)

            // Explicit hasanta
            if (remaining.startsWith(",,")) {
                sb.append("্")
                i += 2
                prev = PrevType.OTHER
                continue
            }

            // Punctuation & special signs
            if (remaining.startsWith("..")) {
                sb.append('.')
                i += 2
                prev = PrevType.OTHER
                continue
            }
            if (input[i] == '.') {
                sb.append('।')
                i += 1
                prev = PrevType.OTHER
                continue
            }
            if (input[i] == ':') {
                sb.append('ঃ')
                i += 1
                prev = PrevType.OTHER
                continue
            }
            if (input[i] == '^') {
                sb.append('ঁ')
                i += 1
                prev = PrevType.OTHER
                continue
            }
            if (input[i] == '`') {
                // Force break between consonant and next token
                i += 1
                prev = PrevType.OTHER
                continue
            }
            val bnDigit = banglaDigits[input[i]]
            if (bnDigit != null) {
                sb.append(bnDigit)
                i += 1
                prev = PrevType.OTHER
                continue
            }

            // Check vowels (longest match first)
            val matchedVowel = matchLongest(remaining, vowelFull.keys)
            if (matchedVowel != null) {
                val isEnd = (i + matchedVowel.length == input.length)
                if (prev == PrevType.CONSONANT) {
                    if (matchedVowel == "o" && preferFinalOAsKar && isEnd) {
                        sb.append("ো")
                    } else {
                        sb.append(vowelKar[matchedVowel] ?: "")
                    }
                } else {
                    if (matchedVowel == "a" && !preferInitialAAsAA && prev == PrevType.NONE) {
                        sb.append("অ")
                    } else {
                        sb.append(vowelFull[matchedVowel] ?: matchedVowel)
                    }
                }
                i += matchedVowel.length
                prev = PrevType.VOWEL
                continue
            }

            // Special j-fola when 'y' immediately follows a consonant
            if (prev == PrevType.CONSONANT && (input[i] == 'y' || input[i] == 'Z')) {
                sb.append("্য")
                i += 1
                prev = PrevType.CONSONANT
                continue
            }

            // Check consonants (longest match first)
            val matchedCons = matchLongest(remaining, consonants.keys)
            if (matchedCons != null) {
                val bnCons = consonants[matchedCons] ?: matchedCons
                if (bnCons == "ং") {
                    sb.append(bnCons)
                    prev = PrevType.OTHER
                } else {
                    if (prev == PrevType.CONSONANT && bnCons != "্য") {
                        sb.append('্')
                    }
                    sb.append(bnCons)
                    prev = PrevType.CONSONANT
                }
                i += matchedCons.length
                continue
            }

            // Passthrough any other character (spaces, punctuation, emoji)
            sb.append(input[i])
            i += 1
            prev = PrevType.OTHER
        }

        return sb.toString()
    }

    private fun matchLongest(text: String, keys: Set<String>): String? {
        var best: String? = null
        for (k in keys) {
            if (text.startsWith(k) && (best == null || k.length > best.length)) {
                best = k
            }
        }
        return best
    }
}
