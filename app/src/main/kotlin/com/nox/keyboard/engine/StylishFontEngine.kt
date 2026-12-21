package com.nox.keyboard.engine

data class StylishFontSpec(
    val id: String,
    val name: String,
    val preview: String
)

/**
 * Transforms Latin characters into 17 real Unicode Stylish Fonts so typed text
 * looks stylish everywhere (WhatsApp, Facebook, Instagram, Bios, etc.).
 */
object StylishFontEngine {

    val fonts: List<StylishFontSpec> = listOf(
        StylishFontSpec("normal", "Normal", "Nox Keyboard 123"),
        StylishFontSpec("math_bold", "Bold Serif", "𝐍𝐨𝐱 𝐊𝐞𝐲𝐛𝐨𝐚𝐫𝐝 𝟏𝟐𝟑"),
        StylishFontSpec("math_italic", "Italic Serif", "𝑁𝑜𝑥 𝐾𝑒𝑦𝑏𝑜𝑎𝑟𝑑 123"),
        StylishFontSpec("math_bold_italic", "Bold Italic", "𝑵𝒐𝒙 𝑲𝒆𝒚𝒃𝒐𝒂𝒓𝒅 123"),
        StylishFontSpec("script", "Cursive Script", "𝒩𝑜𝓍 𝒦𝑒𝓎𝒷𝑜𝒶𝓇𝒹 123"),
        StylishFontSpec("bold_script", "Bold Script", "𝓝𝓸𝔁 𝓚𝓮𝔂𝓫𝓸𝓪𝓻𝓭 123"),
        StylishFontSpec("fraktur", "Gothic", "𝔑𝔬𝔵 𝔎𝔢𝔶𝔟𝔬𝔞𝔯𝔡 123"),
        StylishFontSpec("bold_fraktur", "Bold Gothic", "𝕹𝖔𝖝 𝕶𝖊𝖞𝖇𝖔𝖆𝖗𝖉 123"),
        StylishFontSpec("double_struck", "Double Outline", "ℕ𝕠𝕩 𝕂𝕖𝕪𝕓𝕠𝕒𝕣𝕕 𝟙𝟚𝟛"),
        StylishFontSpec("monospace", "Typewriter Mono", "𝙽𝚘𝚡 𝙺𝚎𝚢𝚋𝚘𝚊𝚛𝚍 𝟷𝟸𝟹"),
        StylishFontSpec("sans_bold", "Bold Sans", "𝗡𝗼𝘅 𝗞𝗲𝘆𝗯𝗼𝗮𝗿𝗱 𝟭𝟮𝟯"),
        StylishFontSpec("sans_italic", "Italic Sans", "𝘕𝘰𝘹 𝘒𝘦𝘺𝘣𝘰𝘢𝘳𝘥 123"),
        StylishFontSpec("bubble", "Bubble Circle", "Ⓝⓞⓧ Ⓚⓔⓨⓑⓞⓐⓡⓓ ①②③"),
        StylishFontSpec("squared", "Dark Squared", "🅽🅾🆇 🅺🅴🆈🅱🅾🅰🆁🅳 123"),
        StylishFontSpec("wide", "Aesthetic Wide", "Ｎｏｘ Ｋｅｙｂｏａｒｄ １２３"),
        StylishFontSpec("small_caps", "Small Caps", "Nᴏx Kᴇʏʙᴏᴀʀᴅ 123"),
        StylishFontSpec("upside_down", "Upside Down", "uox ʞǝʎboɐɹp 123"),
        // ===== v1.2.0: 20 new styles =====
        StylishFontSpec("sans", "Clean Sans", "𝖭𝗈𝗑 𝖪𝖾𝗒𝖻𝗈𝖺𝗋𝖽 𝟣𝟤𝟥"),
        StylishFontSpec("sans_bold_italic", "Bold Italic Sans", "𝙉𝙤𝙭 𝙆𝙚𝙮𝙗𝙤𝙖𝙧𝙙 123"),
        StylishFontSpec("bubble_dark", "Dark Bubble", "🅝🅞🅧 🅚🅔🅨🅑🅞🅐🅡🅓 ➊➋➌"),
        StylishFontSpec("squared_outline", "Outline Squared", "🄽🄾🅇 🄺🄴🅈🄱🄾🄰🅁🄳 123"),
        StylishFontSpec("parenthesized", "Parenthesized", "⒩⒪⒳ ⒦⒠⒴⒝⒪⒜⒭⒟ ⑴⑵⑶"),
        StylishFontSpec("superscript", "Tiny Superscript", "ᴺᵒˣ ᴷᵉʸᵇᵒᵃʳᵈ ¹²³"),
        StylishFontSpec("strike", "Strikethrough", "N̶o̶x̶ K̶e̶y̶b̶o̶a̶r̶d̶"),
        StylishFontSpec("underline", "Underline", "N̲o̲x̲ K̲e̲y̲b̲o̲a̲r̲d̲"),
        StylishFontSpec("double_underline", "Double Underline", "N̳o̳x̳ K̳e̳y̳b̳o̳a̳r̳d̳"),
        StylishFontSpec("slash", "Slashed", "N̸o̸x̸ K̸e̸y̸b̸o̸a̸r̸d̸"),
        StylishFontSpec("overline", "Overline", "N̅o̅x̅ K̅e̅y̅b̅o̅a̅r̅d̅"),
        StylishFontSpec("wavy", "Wavy", "N̰o̰x̰ K̰ḛy̰b̰o̰a̰r̰d̰"),
        StylishFontSpec("sparkle", "Sparkle", "N҉o҉x҉ K҉e҉y҉b҉o҉a҉r҉d҉"),
        StylishFontSpec("hearts", "Hearts", "N♥o♥x♥ K♥e♥y♥b♥o♥a♥r♥d♥"),
        StylishFontSpec("stars", "Stars", "N★o★x★ K★e★y★b★o★a★r★d★"),
        StylishFontSpec("brackets", "Lenticular", "【N】【o】【x】 【K】【e】【y】"),
        StylishFontSpec("asian", "Asian Style", "几ㄖ乂 Ҝ乇ㄚ乃ㄖ卂尺ᗪ"),
        StylishFontSpec("currency", "Currency", "₦Ø₴ ₭ɆɎ฿Ø₳ⱤĐ"),
        StylishFontSpec("greek", "Greek Look", "ИσЖ ҜΣΨβσΛЯD"),
        StylishFontSpec("mirror", "Mirror", "ᴎox ʞɘγdoɒɿb")
    )

    private val superscriptMap = mapOf(
        'a' to "ᵃ", 'b' to "ᵇ", 'c' to "ᶜ", 'd' to "ᵈ", 'e' to "ᵉ", 'f' to "ᶠ", 'g' to "ᵍ", 'h' to "ʰ",
        'i' to "ⁱ", 'j' to "ʲ", 'k' to "ᵏ", 'l' to "ˡ", 'm' to "ᵐ", 'n' to "ⁿ", 'o' to "ᵒ", 'p' to "ᵖ",
        'q' to "ᑫ", 'r' to "ʳ", 's' to "ˢ", 't' to "ᵗ", 'u' to "ᵘ", 'v' to "ᵛ", 'w' to "ʷ", 'x' to "ˣ",
        'y' to "ʸ", 'z' to "ᶻ",
        'A' to "ᴬ", 'B' to "ᴮ", 'C' to "ᶜ", 'D' to "ᴰ", 'E' to "ᴱ", 'F' to "ᶠ", 'G' to "ᴳ", 'H' to "ᴴ",
        'I' to "ᴵ", 'J' to "ᴶ", 'K' to "ᴷ", 'L' to "ᴸ", 'M' to "ᴹ", 'N' to "ᴺ", 'O' to "ᴼ", 'P' to "ᴾ",
        'Q' to "ᑫ", 'R' to "ᴿ", 'S' to "ˢ", 'T' to "ᵀ", 'U' to "ᵁ", 'V' to "ⱽ", 'W' to "ᵂ", 'X' to "ˣ",
        'Y' to "ʸ", 'Z' to "ᶻ",
        '0' to "⁰", '1' to "¹", '2' to "²", '3' to "³", '4' to "⁴", '5' to "⁵", '6' to "⁶", '7' to "⁷",
        '8' to "⁸", '9' to "⁹", '+' to "⁺", '-' to "⁻", '=' to "⁼", '(' to "⁽", ')' to "⁾"
    )

    private const val ASIAN_LOWER = "卂乃匚ᗪ乇千Ꮆ卄丨ﾌҜㄥ爪几ㄖ卩Ɋ尺丂ㄒㄩᐯ山乂ㄚ乙"
    private const val CURRENCY_UPPER = "₳฿₵Đ€₣₲ⱧłJ₭Ⱡ₥₦Ø₱QⱤ₴₮ɄV₩ӾɎⱫ"
    private const val GREEK_UPPER = "ΛβCDΣFGΉIJҜLMИσPQЯSTUVШЖΨZ"
    private val mirrorMap = mapOf(
        'a' to "ɒ", 'b' to "d", 'c' to "ɔ", 'd' to "b", 'e' to "ɘ", 'f' to "Ꮈ", 'g' to "ǫ", 'h' to "ʜ",
        'j' to "ꞁ", 'k' to "ʞ", 'n' to "ᴎ", 'p' to "q", 'q' to "p", 'r' to "ɿ", 's' to "ꙅ", 't' to "ƚ",
        'y' to "γ", 'z' to "z", 'B' to "ᗺ", 'C' to "Ɔ", 'D' to "ᗡ", 'E' to "Ǝ", 'F' to "ꟻ", 'G' to "Ꭾ",
        'J' to "Ⴑ", 'K' to "ꓘ", 'L' to "⅃", 'N' to "И", 'P' to "ꟼ", 'Q' to "Ọ", 'R' to "Я", 'S' to "Ꙅ", 'Z' to "Z"
    )

    private fun combining(ch: Char, mark: String): String =
        if (ch.isWhitespace()) ch.toString() else ch.toString() + mark

    private fun between(ch: Char, sep: String): String =
        if (ch.isWhitespace()) ch.toString() else ch.toString() + sep

    private fun letterIndex(ch: Char): Int = when (ch) {
        in 'a'..'z' -> ch.code - 'a'.code
        in 'A'..'Z' -> ch.code - 'A'.code
        else -> -1
    }

    private val smallCapsMap = mapOf(
        'a' to 'ᴀ', 'b' to 'ʙ', 'c' to 'ᴄ', 'd' to 'ᴅ', 'e' to 'ᴇ', 'f' to 'ꜰ', 'g' to 'ɢ',
        'h' to 'ʜ', 'i' to 'ɪ', 'j' to 'ᴊ', 'k' to 'ᴋ', 'l' to 'ʟ', 'm' to 'ᴍ', 'n' to 'ɴ',
        'o' to 'ᴏ', 'p' to 'ᴘ', 'q' to 'ǫ', 'r' to 'ʀ', 's' to 's', 't' to 'ᴛ', 'u' to 'ᴜ',
        'v' to 'ᴠ', 'w' to 'ᴡ', 'x' to 'x', 'y' to 'ʏ', 'z' to 'ᴢ'
    )

    private val upsideDownMap = mapOf(
        'a' to 'ɐ', 'b' to 'q', 'c' to 'ɔ', 'd' to 'p', 'e' to 'ǝ', 'f' to 'ɟ', 'g' to 'ƃ',
        'h' to 'ɥ', 'i' to 'ᴉ', 'j' to 'ɾ', 'k' to 'ʞ', 'l' to 'l', 'm' to 'ɯ', 'n' to 'u',
        'o' to 'o', 'p' to 'd', 'q' to 'b', 'r' to 'ɹ', 's' to 's', 't' to 'ʇ', 'u' to 'n',
        'v' to 'ʌ', 'w' to 'ʍ', 'x' to 'x', 'y' to 'ʎ', 'z' to 'z',
        'A' to '∀', 'B' to 'ᗺ', 'C' to 'Ɔ', 'D' to 'ᗡ', 'E' to 'Ǝ', 'F' to 'Ⅎ', 'G' to 'פ',
        'H' to 'H', 'I' to 'I', 'J' to 'ſ', 'K' to 'ʞ', 'L' to '˥', 'M' to 'W', 'N' to 'N',
        'O' to 'O', 'P' to 'Ԁ', 'Q' to 'Q', 'R' to 'ɹ', 'S' to 'S', 'T' to '⊥', 'U' to '∩',
        'V' to 'Λ', 'W' to 'M', 'X' to 'X', 'Y' to '⅄', 'Z' to 'Z'
    )

    fun findById(id: String): StylishFontSpec =
        fonts.firstOrNull { it.id == id } ?: fonts.first()

    fun transform(text: String, fontId: String): String {
        if (fontId == "normal" || fontId.isBlank() || text.isEmpty()) return text
        val sb = StringBuilder(text.length * 2)
        for (ch in text) {
            sb.append(transformChar(ch, fontId))
        }
        return sb.toString()
    }

    private fun transformChar(ch: Char, fontId: String): String {
        val code = ch.code
        return when (fontId) {
            "math_bold" -> mapMath(ch, 0x1D400, 0x1D41A, 0x1D7CE)
            "math_italic" -> when (ch) {
                'h' -> "\u210E"
                else -> mapMath(ch, 0x1D434, 0x1D44E, null)
            }
            "math_bold_italic" -> mapMath(ch, 0x1D468, 0x1D482, null)
            "script" -> mapMath(ch, 0x1D49C, 0x1D4B6, null)
            "bold_script" -> mapMath(ch, 0x1D4D0, 0x1D4EA, null)
            "fraktur" -> mapMath(ch, 0x1D504, 0x1D51E, null)
            "bold_fraktur" -> mapMath(ch, 0x1D56C, 0x1D586, null)
            "double_struck" -> mapMath(ch, 0x1D538, 0x1D552, 0x1D7D8)
            "monospace" -> mapMath(ch, 0x1D670, 0x1D68A, 0x1D7F6)
            "sans_bold" -> mapMath(ch, 0x1D5D4, 0x1D5EE, 0x1D7EC)
            "sans_italic" -> mapMath(ch, 0x1D608, 0x1D622, null)
            "bubble" -> when (ch) {
                in 'A'..'Z' -> (0x24B6 + (code - 'A'.code)).toChar().toString()
                in 'a'..'z' -> (0x24D0 + (code - 'a'.code)).toChar().toString()
                in '1'..'9' -> (0x2460 + (code - '1'.code)).toChar().toString()
                '0' -> "⓪"
                else -> ch.toString()
            }
            "squared" -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x1F170 + (code - 'A'.code)))
                in 'a'..'z' -> String(Character.toChars(0x1F170 + (code - 'a'.code)))
                else -> ch.toString()
            }
            "wide" -> when (ch) {
                in '!'..'~' -> (0xFF01 + (code - '!'.code)).toChar().toString()
                else -> ch.toString()
            }
            "small_caps" -> smallCapsMap[ch]?.toString() ?: ch.toString()
            "upside_down" -> upsideDownMap[ch]?.toString() ?: ch.toString()
            "sans" -> mapMath(ch, 0x1D5A0, 0x1D5BA, 0x1D7E2)
            "sans_bold_italic" -> mapMath(ch, 0x1D63C, 0x1D656, null)
            "bubble_dark" -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x1F150 + (code - 'A'.code)))
                in 'a'..'z' -> String(Character.toChars(0x1F150 + (code - 'a'.code)))
                in '1'..'9' -> (0x2776 + (code - '1'.code)).toChar().toString()
                '0' -> "⓿"
                else -> ch.toString()
            }
            "squared_outline" -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x1F130 + (code - 'A'.code)))
                in 'a'..'z' -> String(Character.toChars(0x1F130 + (code - 'a'.code)))
                else -> ch.toString()
            }
            "parenthesized" -> when (ch) {
                in 'a'..'z' -> (0x249C + (code - 'a'.code)).toChar().toString()
                in 'A'..'Z' -> (0x249C + (code - 'A'.code)).toChar().toString()
                in '1'..'9' -> (0x2474 + (code - '1'.code)).toChar().toString()
                else -> ch.toString()
            }
            "superscript" -> superscriptMap[ch] ?: ch.toString()
            "strike" -> combining(ch, "\u0336")
            "underline" -> combining(ch, "\u0332")
            "double_underline" -> combining(ch, "\u0333")
            "slash" -> combining(ch, "\u0338")
            "overline" -> combining(ch, "\u0305")
            "wavy" -> combining(ch, "\u0330")
            "sparkle" -> combining(ch, "\u0489")
            "hearts" -> between(ch, "♥")
            "stars" -> between(ch, "★")
            "brackets" -> if (ch.isWhitespace()) ch.toString() else "【$ch】"
            "asian" -> letterIndex(ch).let { i -> if (i >= 0) ASIAN_LOWER[i].toString() else ch.toString() }
            "currency" -> letterIndex(ch).let { i -> if (i >= 0) CURRENCY_UPPER[i].toString() else ch.toString() }
            "greek" -> letterIndex(ch).let { i ->
                if (i < 0) ch.toString() else if (ch.isLowerCase() && ch in "aeo") mapOf('a' to "α", 'e' to "ε", 'o' to "σ")[ch]!! else GREEK_UPPER[i].toString()
            }
            "mirror" -> mirrorMap[ch] ?: ch.toString()
            else -> ch.toString()
        }
    }

    private fun mapMath(ch: Char, upperBase: Int, lowerBase: Int, digitBase: Int?): String {
        val cp = when (ch) {
            in 'A'..'Z' -> upperBase + (ch.code - 'A'.code)
            in 'a'..'z' -> lowerBase + (ch.code - 'a'.code)
            in '0'..'9' -> if (digitBase != null) digitBase + (ch.code - '0'.code) else return ch.toString()
            else -> return ch.toString()
        }
        return String(Character.toChars(cp))
    }
}
