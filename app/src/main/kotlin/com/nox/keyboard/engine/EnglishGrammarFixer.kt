package com.nox.keyboard.engine

/**
 * Lightweight, fully offline English spelling & grammar helper (v1.2.0).
 *
 * - [autoCorrect]: only "sure" fixes (dont → don't, teh → the, i → I …). These are applied
 *   automatically when space / punctuation is pressed — Gboard style, and Backspace right after
 *   undoes it. The list avoids words that are also common Banglish so Bangla-in-English typing
 *   is never "corrected".
 * - [suggestFix]: wider list of common misspellings, shown first in the suggestion bar.
 * - [articleFix]: "a apple" → "an apple", "an book" → "a book".
 * - [isRepeatedWord]: "the the".
 */
object EnglishGrammarFixer {

    private val sure: Map<String, String> = mapOf(
        "i" to "I", "im" to "I'm", "ive" to "I've",
        "teh" to "the", "adn" to "and", "taht" to "that", "waht" to "what", "hte" to "the",
        "dont" to "don't", "doesnt" to "doesn't", "didnt" to "didn't", "isnt" to "isn't",
        "wasnt" to "wasn't", "arent" to "aren't", "werent" to "weren't", "cant" to "can't",
        "couldnt" to "couldn't", "shouldnt" to "shouldn't", "wouldnt" to "wouldn't",
        "wont" to "won't", "havent" to "haven't", "hasnt" to "hasn't", "hadnt" to "hadn't",
        "youre" to "you're", "theyre" to "they're", "youve" to "you've", "theyve" to "they've",
        "weve" to "we've", "youll" to "you'll", "theyll" to "they'll", "itll" to "it'll",
        "thats" to "that's", "whats" to "what's", "wheres" to "where's", "whos" to "who's",
        "theres" to "there's", "heres" to "here's",
        "recieve" to "receive", "recieved" to "received", "beleive" to "believe", "belive" to "believe",
        "definately" to "definitely", "definitly" to "definitely", "seperate" to "separate",
        "occured" to "occurred", "untill" to "until", "wich" to "which", "becuase" to "because",
        "beacuse" to "because", "thier" to "their", "freind" to "friend", "freinds" to "friends",
        "tommorow" to "tomorrow", "tomorow" to "tomorrow", "tommorrow" to "tomorrow",
        "accomodate" to "accommodate", "adress" to "address", "wierd" to "weird", "truely" to "truly",
        "finaly" to "finally", "begining" to "beginning", "comming" to "coming", "alot" to "a lot",
        "goverment" to "government", "enviroment" to "environment", "occassion" to "occasion",
        "neccessary" to "necessary", "necesary" to "necessary", "embarass" to "embarrass",
        "existance" to "existence", "independant" to "independent", "calender" to "calendar",
        "realy" to "really", "succesful" to "successful", "sucessful" to "successful",
        "buisness" to "business", "bussiness" to "business", "arguement" to "argument",
        "publically" to "publicly", "occurence" to "occurrence", "noticable" to "noticeable",
        "persue" to "pursue", "wether" to "whether", "writting" to "writing", "writen" to "written",
        "knowlege" to "knowledge", "acheive" to "achieve", "acheived" to "achieved",
        "basicly" to "basically", "beautifull" to "beautiful", "beatiful" to "beautiful",
        "completly" to "completely", "concious" to "conscious", "familar" to "familiar",
        "foriegn" to "foreign", "grammer" to "grammar", "happend" to "happened", "immediatly" to "immediately",
        "intresting" to "interesting", "interresting" to "interesting", "lenght" to "length",
        "libary" to "library", "mispell" to "misspell", "mesage" to "message", "messege" to "message",
        "peice" to "piece", "posession" to "possession", "prefered" to "preferred", "privelege" to "privilege",
        "probaly" to "probably", "probly" to "probably", "promiss" to "promise", "reccomend" to "recommend",
        "recomend" to "recommend", "refered" to "referred", "relevent" to "relevant", "remeber" to "remember",
        "resturant" to "restaurant", "rythm" to "rhythm", "sence" to "sense", "similiar" to "similar",
        "sincerly" to "sincerely", "speach" to "speech", "stoped" to "stopped", "strenght" to "strength",
        "suprise" to "surprise", "surprize" to "surprise",
        "tounge" to "tongue", "truley" to "truly", "unfortunatly" to "unfortunately", "useing" to "using",
        "vaccum" to "vacuum", "wensday" to "Wednesday", "wendsday" to "Wednesday", "feburary" to "February",
        "febuary" to "February", "whith" to "with", "wiht" to "with", "becasue" to "because",
        "jsut" to "just", "konw" to "know", "nkow" to "know", "abotu" to "about", "yuo" to "you", "yoru" to "your",
        "thnaks" to "thanks", "thansk" to "thanks"
    )

    /** "a" is right before these even though they start with a vowel letter. */
    private val vowelSoundExceptions = setOf(
        "university", "unique", "unit", "united", "uniform", "union", "universal", "unicorn", "usual",
        "usually", "use", "used", "user", "useful", "european", "euro", "one", "once", "ubiquitous", "utensil"
    )
    private val silentH = setOf("hour", "hours", "honest", "honestly", "honor", "honour", "heir", "herb")

    /** Sure correction for the word just typed (keeps the user's capitalisation), or null. */
    fun autoCorrect(word: String): String? {
        if (word.isEmpty() || word.length > 20) return null
        val lower = word.lowercase()
        val fix = sure[lower] ?: return null
        return matchCase(word, fix)
    }

    /** Suggestion-bar fix (same list — they are all safe to show). */
    fun suggestFix(word: String): String? = autoCorrect(word)

    /**
     * "a apple" → "an", "an book" → "a". Returns the correct article for [nextWord] if the
     * [article] typed before it is wrong, else null.
     */
    fun articleFix(article: String, nextWord: String): String? {
        val a = article.lowercase()
        if (a != "a" && a != "an") return null
        val w = nextWord.lowercase().trim()
        if (w.length < 2 || !w[0].isLetter()) return null
        val needsAn = when {
            w in silentH -> true
            vowelSoundExceptions.any { w.startsWith(it) } -> false
            w[0] in "aeiou" -> true
            else -> false
        }
        val correct = if (needsAn) "an" else "a"
        if (correct == a) return null
        return if (article[0].isUpperCase()) correct.replaceFirstChar { it.uppercase() } else correct
    }

    fun isRepeatedWord(previous: String, current: String): Boolean =
        previous.isNotBlank() && previous.length > 1 && previous.equals(current, ignoreCase = true) &&
            previous.lowercase() !in setOf("had", "that", "very", "so", "bye", "ha", "no", "yes")

    private fun matchCase(original: String, fix: String): String = when {
        original.length > 1 && original.all { !it.isLetter() || it.isUpperCase() } -> fix.uppercase()
        original[0].isUpperCase() -> fix.replaceFirstChar { it.uppercase() }
        else -> fix
    }
}
