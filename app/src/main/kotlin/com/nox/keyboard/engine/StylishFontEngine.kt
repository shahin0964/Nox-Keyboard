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
        StylishFontSpec("upside_down", "Upside Down", "uox ʞǝʎboɐɹp 123")
    )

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
