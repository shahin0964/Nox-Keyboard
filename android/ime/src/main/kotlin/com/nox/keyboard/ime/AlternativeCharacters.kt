package com.nox.keyboard.ime

/**
 * Long-press alternative character mappings for letters, digits, and punctuation.
 */
object AlternativeCharacters {

    private val lowercaseMap: Map<String, List<String>> = mapOf(
        "a" to listOf("á", "à", "â", "ä", "ã", "å", "æ"),
        "c" to listOf("ç", "ć", "č"),
        "d" to listOf("ď", "ð"),
        "e" to listOf("é", "è", "ê", "ë", "ē", "ę"),
        "g" to listOf("ğ", "ģ"),
        "i" to listOf("í", "ì", "î", "ï", "ī", "į"),
        "l" to listOf("ł", "ľ"),
        "n" to listOf("ñ", "ń", "ň"),
        "o" to listOf("ó", "ò", "ô", "ö", "õ", "ø", "œ"),
        "r" to listOf("ř", "ŕ"),
        "s" to listOf("ß", "ś", "š", "ş"),
        "t" to listOf("ť", "þ"),
        "u" to listOf("ú", "ù", "û", "ü", "ū"),
        "y" to listOf("ý", "ÿ"),
        "z" to listOf("ž", "ź", "ż"),
        "." to listOf(",", "?", "!", ";", ":", "…", "/", "-"),
        "," to listOf("'", "\"", ";", ":"),
        "?" to listOf("¿"),
        "!" to listOf("¡"),
        "-" to listOf("_", "–", "—"),
        "$" to listOf("€", "£", "¥", "৳", "₹"),
        "0" to listOf("°", "∅"),
        "1" to listOf("¹", "½", "⅓", "¼"),
        "2" to listOf("²", "⅔"),
        "3" to listOf("³", "¾"),
    )

    fun forKey(baseLabel: String, uppercase: Boolean, topRowDigit: String? = null): List<String> {
        val baseAlts = lowercaseMap[baseLabel.lowercase()].orEmpty().map { alt ->
            if (uppercase && alt.length == 1 && alt[0].isLetter()) alt.uppercase() else alt
        }
        return if (topRowDigit != null) {
            listOf(topRowDigit) + baseAlts
        } else {
            baseAlts
        }
    }
}
