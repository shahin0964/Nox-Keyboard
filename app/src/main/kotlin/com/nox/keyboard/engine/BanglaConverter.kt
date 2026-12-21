package com.nox.keyboard.engine

import java.util.Calendar

/**
 * Bangla number & date helper (v1.2.0).
 *  - 21 → ২১ (and ২১ → 21)
 *  - December → ডিসেম্বর, Monday → সোমবার
 *  - "date" / "tarikh" / "তারিখ" → today's date in Bangla, "time" / "somoy" → the time now
 */
object BanglaConverter {

    private const val BN_DIGITS = "০১২৩৪৫৬৭৮৯"

    private val months = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val monthKeys = listOf(
        listOf("january", "jan", "januari"), listOf("february", "feb", "februari", "febuary"),
        listOf("march", "mar"), listOf("april", "apr"), listOf("may"), listOf("june", "jun"),
        listOf("july", "jul"), listOf("august", "aug", "agost"), listOf("september", "sep", "sept"),
        listOf("october", "oct"), listOf("november", "nov"), listOf("december", "dec", "disember")
    )

    // Calendar.SUNDAY = 1 … SATURDAY = 7
    private val weekdays = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
    private val weekdayKeys = listOf(
        listOf("sunday", "robibar"), listOf("monday", "sombar", "shombar"), listOf("tuesday", "mongolbar"),
        listOf("wednesday", "budhbar", "budbar"), listOf("thursday", "brihospotibar", "brihoshpotibar"),
        listOf("friday", "shukrobar", "sukrobar"), listOf("saturday", "shonibar", "sonibar")
    )

    private val dateTriggers = setOf("date", "tarikh", "tarik", "তারিখ", "ajkertarikh", "today")
    private val timeTriggers = setOf("time", "somoy", "shomoy", "সময়")
    private val dayTriggers = setOf("weekday", "ajkebar", "konbar")

    fun toBanglaDigits(s: String): String = buildString(s.length) {
        for (c in s) append(if (c in '0'..'9') BN_DIGITS[c - '0'] else c)
    }

    fun toEnglishDigits(s: String): String = buildString(s.length) {
        for (c in s) {
            val i = BN_DIGITS.indexOf(c)
            append(if (i >= 0) ('0' + i) else c)
        }
    }

    /** Trailing number before the cursor ("price 250" → "250"), English or Bangla digits. */
    fun trailingNumber(textBeforeCursor: String): String? {
        val m = Regex("([0-9০-৯][0-9০-৯.,/:-]{0,18})$").find(textBeforeCursor) ?: return null
        val token = m.groupValues[1]
        if (!token.any { it in '0'..'9' || it in '০'..'৯' }) return null
        // Don't convert something that is glued to letters (e.g. "mp3")
        val start = m.range.first
        if (start > 0 && textBeforeCursor[start - 1].isLetter()) return null
        return token
    }

    /** Opposite-script version of a number: 21 → ২১, ২১ → 21. */
    fun convertNumber(token: String): String? {
        val hasEn = token.any { it in '0'..'9' }
        val hasBn = token.any { it in '০'..'৯' }
        return when {
            hasEn && !hasBn -> toBanglaDigits(token)
            hasBn && !hasEn -> toEnglishDigits(token)
            else -> null
        }
    }

    /** Bangla for an English/Banglish month or weekday name, else null. */
    fun wordToBangla(word: String): String? {
        val w = word.lowercase().trim()
        if (w.length < 3) return null
        monthKeys.forEachIndexed { i, keys -> if (w in keys) return months[i] }
        weekdayKeys.forEachIndexed { i, keys -> if (w in keys) return weekdays[i] }
        return null
    }

    fun todayBangla(cal: Calendar = Calendar.getInstance()): String {
        val d = toBanglaDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val m = months[cal.get(Calendar.MONTH)]
        val y = toBanglaDigits(cal.get(Calendar.YEAR).toString())
        return "$d $m $y"
    }

    fun todayNumeric(cal: Calendar = Calendar.getInstance()): String =
        String.format(java.util.Locale.US, "%02d/%02d/%04d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))

    fun weekdayBangla(cal: Calendar = Calendar.getInstance()): String = weekdays[cal.get(Calendar.DAY_OF_WEEK) - 1]

    fun timeBangla(cal: Calendar = Calendar.getInstance()): String {
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val part = when (h24) {
            in 4..5 -> "ভোর"
            in 6..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val h12 = (h24 % 12).let { if (it == 0) 12 else it }
        val min = String.format(java.util.Locale.US, "%02d", cal.get(Calendar.MINUTE))
        return "$part ${toBanglaDigits(h12.toString())}:${toBanglaDigits(min)}"
    }

    /**
     * Smart suggestions for the word being typed (raw Latin or Bangla).
     * Returns up to 3 ready-to-insert texts.
     */
    fun suggestionsFor(word: String): List<String> {
        val w = word.lowercase().trim()
        if (w.isEmpty()) return emptyList()
        val out = ArrayList<String>(3)
        when (w) {
            in dateTriggers -> {
                out.add(todayBangla())
                out.add("${weekdayBangla()}, ${todayBangla()}")
                out.add(todayNumeric())
            }
            in timeTriggers -> out.add(timeBangla())
            in dayTriggers -> out.add(weekdayBangla())
        }
        wordToBangla(w)?.let { out.add(it) }
        return out
    }
}
