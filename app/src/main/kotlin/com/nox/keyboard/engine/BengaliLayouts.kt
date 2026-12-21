package com.nox.keyboard.engine

import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.ime.KeyAction
import com.nox.keyboard.ime.KeySpec

/**
 * Defines all keyboard pages:
 * - English QWERTY (with corner number/symbol hints & long-press subkeys)
 * - Bengali Avro Phonetic (QWERTY keys + Bengali phonetic corner hints)
 * - Bengali Probhat (unshifted + shifted)
 * - Bengali Jatiyo / National (unshifted + shifted + smart pre-kar reordering)
 * - Symbols Page 1 (?123), Symbols Page 2 (=\<), and Numpad
 */
object BengaliLayouts {

    val PRE_KARS: Set<String> = setOf("ি", "ে", "ৈ")

    fun buildRows(
        layoutId: KeyboardLayoutId,
        shifted: Boolean,
        symbolPage: Int, // 0 = alpha, 1 = ?123, 2 = =\<, 3 = numpad (number fields), 4 = Gboard-style numpad (1234 key)
        showNumberRow: Boolean,
        actionLabel: String
    ): List<List<KeySpec>> {
        if (symbolPage == 4) return buildThumbNumpad(layoutId.isBengali, actionLabel)
        if (symbolPage == 3) return buildNumpad(actionLabel)
        if (symbolPage == 1) return buildSymbolsPage1(layoutId.isBengali, actionLabel)
        if (symbolPage == 2) return buildSymbolsPage2(layoutId.isBengali, actionLabel)

        val rows = mutableListOf<List<KeySpec>>()
        if (showNumberRow) {
            val digits = if (layoutId.isBengali) {
                listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
            } else {
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
            }
            rows.add(digits.map { d -> KeySpec(label = d, output = d) })
        }

        val alphaRows = when (layoutId) {
            KeyboardLayoutId.ENGLISH -> buildEnglishRows(shifted, showNumberRow)
            KeyboardLayoutId.BN_AVRO -> buildAvroRows(shifted, showNumberRow)
            KeyboardLayoutId.BN_PROBHAT -> buildProbhatRows(shifted)
            KeyboardLayoutId.BN_JATIYO -> buildJatiyoRows(shifted)
        }
        rows.addAll(alphaRows)
        rows.add(buildBottomRow(layoutId, actionLabel))
        return rows
    }

    private fun buildEnglishRows(shifted: Boolean, hasNumberRow: Boolean): List<List<KeySpec>> {
        val r1Letters = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
        val r1Hints = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val r1Subs = mapOf(
            "e" to listOf("3", "é", "è", "ê"),
            "u" to listOf("7", "ú", "ü"),
            "i" to listOf("8", "í", "î"),
            "o" to listOf("9", "ó", "ö"),
            "a" to listOf("@", "á", "à", "â")
        )

        val r2Letters = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
        val r2Hints = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")")

        val r3Letters = listOf("z", "x", "c", "v", "b", "n", "m")
        val r3Hints = listOf("*", "\"", "'", ":", ";", "!", "?")

        val row1 = r1Letters.mapIndexed { idx, ch ->
            val out = if (shifted) ch.uppercase() else ch
            val hint = if (hasNumberRow) "" else r1Hints[idx]
            val subs = r1Subs[ch] ?: listOf(r1Hints[idx])
            KeySpec(label = out, output = out, hint = hint, subKeys = subs)
        }

        val row2 = r2Letters.mapIndexed { idx, ch ->
            val out = if (shifted) ch.uppercase() else ch
            KeySpec(label = out, output = out, hint = r2Hints[idx], subKeys = listOf(r2Hints[idx]))
        }

        val row3 = buildList {
            add(KeySpec(label = if (shifted) "⬆" else "⇧", action = KeyAction.SHIFT, weight = 1.5f, isFunctional = true))
            r3Letters.forEachIndexed { idx, ch ->
                val out = if (shifted) ch.uppercase() else ch
                add(KeySpec(label = out, output = out, hint = r3Hints[idx], subKeys = listOf(r3Hints[idx])))
            }
            add(KeySpec(label = "⌫", action = KeyAction.BACKSPACE, weight = 1.5f, isFunctional = true))
        }

        return listOf(row1, row2, row3)
    }

    private fun buildAvroRows(shifted: Boolean, hasNumberRow: Boolean): List<List<KeySpec>> {
        val r1Letters = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
        val r1Hints = if (hasNumberRow) listOf("ক", "ও", "এ", "র", "ত", "য়", "উ", "ই", "অ", "প")
        else listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")

        val r2Letters = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
        val r2Hints = listOf("আ", "স", "দ", "ফ", "গ", "হ", "জ", "ক", "ল")

        val r3Letters = listOf("z", "x", "c", "v", "b", "n", "m")
        val r3Hints = listOf("য", "ক্স", "চ", "ভ", "ব", "ন", "ম")

        val row1 = r1Letters.mapIndexed { idx, ch ->
            val out = if (shifted) ch.uppercase() else ch
            val subDigit = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")[idx]
            KeySpec(label = out, output = out, hint = r1Hints[idx], subKeys = listOf(subDigit, "${idx + 1}".takeIf { idx < 9 } ?: "0"))
        }
        val row2 = r2Letters.mapIndexed { idx, ch ->
            val out = if (shifted) ch.uppercase() else ch
            KeySpec(label = out, output = out, hint = r2Hints[idx], subKeys = listOf(r2Hints[idx]))
        }
        val row3 = buildList {
            add(KeySpec(label = if (shifted) "⬆" else "⇧", action = KeyAction.SHIFT, weight = 1.5f, isFunctional = true))
            r3Letters.forEachIndexed { idx, ch ->
                val out = if (shifted) ch.uppercase() else ch
                add(KeySpec(label = out, output = out, hint = r3Hints[idx], subKeys = listOf(r3Hints[idx])))
            }
            add(KeySpec(label = "⌫", action = KeyAction.BACKSPACE, weight = 1.5f, isFunctional = true))
        }
        return listOf(row1, row2, row3)
    }

    private fun buildProbhatRows(shifted: Boolean): List<List<KeySpec>> {
        val r1Normal = listOf("দ", "ূ", "ী", "র", "ট", "এ", "ু", "ি", "ও", "প")
        val r1Shift  = listOf("ধ", "ঊ", "ঈ", "ড়", "ঠ", "ঐ", "উ", "ই", "ঔ", "ফ")
        val r2Normal = listOf("া", "স", "ড", "ত", "গ", "হ", "জ", "ক", "ল")
        val r2Shift  = listOf("অ", "ষ", "ঢ", "থ", "ঘ", "ঃ", "ঝ", "খ", "ং")
        val r3Normal = listOf("য়", "শ", "চ", "আ", "ব", "ন", "ম")
        val r3Shift  = listOf("য", "ৃ", "ছ", "ঋ", "ভ", "ণ", "ঙ")

        val r1 = (if (shifted) r1Shift else r1Normal).mapIndexed { i, ch ->
            val alt = if (shifted) r1Normal[i] else r1Shift[i]
            KeySpec(label = ch, output = ch, hint = alt, subKeys = listOf(alt, "১২৩৪৫৬৭৮৯০"[i].toString()))
        }
        val r2 = (if (shifted) r2Shift else r2Normal).mapIndexed { i, ch ->
            val alt = if (shifted) r2Normal[i] else r2Shift[i]
            KeySpec(label = ch, output = ch, hint = alt, subKeys = listOf(alt))
        }
        val r3 = buildList {
            add(KeySpec(label = if (shifted) "⬆" else "⇧", action = KeyAction.SHIFT, weight = 1.4f, isFunctional = true))
            val cur = if (shifted) r3Shift else r3Normal
            val opp = if (shifted) r3Normal else r3Shift
            cur.forEachIndexed { i, ch ->
                add(KeySpec(label = ch, output = ch, hint = opp[i], subKeys = listOf(opp[i])))
            }
            add(KeySpec(label = "্", output = "্", hint = "ে", subKeys = listOf("ে", "ৈ", "ো", "ৌ", "ঁ"), weight = 0.9f, isFunctional = true))
            add(KeySpec(label = "⌫", action = KeyAction.BACKSPACE, weight = 1.4f, isFunctional = true))
        }
        return listOf(r1, r2, r3)
    }

    private fun buildJatiyoRows(shifted: Boolean): List<List<KeySpec>> {
        val r1Normal = listOf("ঙ", "য", "ড", "প", "ট", "চ", "জ", "হ", "গ", "ড়")
        val r1Shift  = listOf("ং", "য়", "ঢ", "ফ", "ঠ", "ছ", "ঝ", "ঞ", "ঘ", "ঢ়")
        val r2Normal = listOf("ৃ", "ু", "ি", "া", "্", "ব", "ক", "ত", "দ")
        val r2Shift  = listOf("ঋ", "উ", "ই", "আ", "অ", "ভ", "খ", "থ", "ধ")
        val r3Normal = listOf("্র", "ো", "ে", "র", "ন", "স", "ম")
        val r3Shift  = listOf("্য", "ৌ", "ৈ", "ল", "ণ", "শ", "ষ")

        val r1 = (if (shifted) r1Shift else r1Normal).mapIndexed { i, ch ->
            val alt = if (shifted) r1Normal[i] else r1Shift[i]
            KeySpec(label = ch, output = ch, hint = alt, subKeys = listOf(alt, "১২৩৪৫৬৭৮৯০"[i].toString()))
        }
        val r2 = (if (shifted) r2Shift else r2Normal).mapIndexed { i, ch ->
            val alt = if (shifted) r2Normal[i] else r2Shift[i]
            KeySpec(label = ch, output = ch, hint = alt, subKeys = listOf(alt))
        }
        val r3 = buildList {
            add(KeySpec(label = if (shifted) "⬆" else "⇧", action = KeyAction.SHIFT, weight = 1.5f, isFunctional = true))
            val cur = if (shifted) r3Shift else r3Normal
            val opp = if (shifted) r3Normal else r3Shift
            cur.forEachIndexed { i, ch ->
                add(KeySpec(label = ch, output = ch, hint = opp[i], subKeys = listOf(opp[i])))
            }
            add(KeySpec(label = "⌫", action = KeyAction.BACKSPACE, weight = 1.5f, isFunctional = true))
        }
        return listOf(r1, r2, r3)
    }

    private fun buildSymbolsPage1(isBengali: Boolean, actionLabel: String): List<List<KeySpec>> {
        val row1 = if (isBengali) {
            listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০").mapIndexed { i, b ->
                KeySpec(label = b, output = b, hint = "${(i + 1) % 10}", subKeys = listOf("${(i + 1) % 10}"))
            }
        } else {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(label = it, output = it) }
        }
        val row2 = listOf("@", "#", "৳", "_", "&", "-", "+", "(", ")", "/").map {
            KeySpec(label = it, output = it, subKeys = if (it == "৳") listOf("$", "€", "£", "₹") else emptyList())
        }
        val row3 = buildList {
            add(KeySpec(label = "=\\<", action = KeyAction.SYMBOLS_MORE, weight = 1.5f, isFunctional = true))
            listOf("*", "\"", "'", ":", ";", "!", "?").forEach {
                add(KeySpec(label = it, output = it))
            }
            add(KeySpec(label = "⌫", action = KeyAction.BACKSPACE, weight = 1.5f, isFunctional = true))
        }
        val row4 = listOf(
            KeySpec(label = if (isBengali) "কখগ" else "ABC", action = KeyAction.ALPHA, weight = 1.5f, isFunctional = true),
            KeySpec(label = ",", output = ",", weight = 1.0f, isFunctional = true),
            // Gboard-style "1234" key: opens a big number pad right under the thumb
            KeySpec(label = "1234", action = KeyAction.NUMPAD, weight = 1.15f, isFunctional = true),
            KeySpec(label = "Space", action = KeyAction.SPACE, weight = 3.35f),
            KeySpec(label = if (isBengali) "।" else ".", output = if (isBengali) "।" else ".", hint = if (isBengali) "." else "?", subKeys = listOf(".", "।", "?", "!", ","), weight = 1.0f, isFunctional = true),
            KeySpec(label = actionLabel, action = KeyAction.ENTER, weight = 1.6f, isAction = true)
        )
        return listOf(row1, row2, row3, row4)
    }

    /**
     * Gboard-style number pad (opened by the "1234" key on the ?123 page):
     * big phone-style digits in the middle, handy math symbols on the left,
     * space / backspace / enter on the right, ABC and ?123 to go back.
     */
    private fun buildThumbNumpad(isBengali: Boolean, actionLabel: String): List<List<KeySpec>> {
        val bnDigit = mapOf(
            "1" to "১", "2" to "২", "3" to "৩", "4" to "৪", "5" to "৫",
            "6" to "৬", "7" to "৭", "8" to "৮", "9" to "৯", "0" to "০"
        )
        fun side(sym: String, subs: List<String> = emptyList()) =
            KeySpec(label = sym, output = sym, subKeys = subs, weight = 0.85f, isFunctional = true)
        fun digit(d: String) = KeySpec(
            label = d,
            output = d,
            hint = if (isBengali) bnDigit[d].orEmpty() else "",
            subKeys = listOfNotNull(bnDigit[d]),
            weight = 1.25f
        )
        return listOf(
            listOf(side("+"), side("("), side(")"), digit("1"), digit("2"), digit("3"), KeySpec(label = "-", output = "-", subKeys = listOf("–", "_"), weight = 1.3f, isFunctional = true)),
            listOf(side("*", listOf("×")), side("/", listOf("÷")), side("=", listOf("≠", "≈")), digit("4"), digit("5"), digit("6"), KeySpec(label = "␣", action = KeyAction.SPACE, weight = 1.3f, isFunctional = true)),
            listOf(side("#"), side("%", listOf("‰")), side(":"), digit("7"), digit("8"), digit("9"), KeySpec(label = "⌫", action = KeyAction.BACKSPACE, weight = 1.3f, isFunctional = true)),
            listOf(
                KeySpec(label = if (isBengali) "কখগ" else "ABC", action = KeyAction.ALPHA, weight = 0.85f, isFunctional = true),
                KeySpec(label = "?123", action = KeyAction.SYMBOLS, weight = 0.85f, isFunctional = true),
                side("৳", listOf("$", "€", "£", "₹")),
                KeySpec(label = ",", output = ",", weight = 1.25f, isFunctional = true),
                digit("0"),
                KeySpec(label = ".", output = ".", weight = 1.25f, isFunctional = true),
                KeySpec(label = actionLabel, action = KeyAction.ENTER, weight = 1.3f, isAction = true)
            )
        )
    }

    private fun buildSymbolsPage2(isBengali: Boolean, actionLabel: String): List<List<KeySpec>> {
        val row1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(label = it, output = it) }
        val row2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(label = it, output = it) }
        val row3 = buildList {
            add(KeySpec(label = "?123", action = KeyAction.SYMBOLS, weight = 1.5f, isFunctional = true))
            listOf("%", "©", "®", "™", "✓", "[", "]").forEach { add(KeySpec(label = it, output = it)) }
            add(KeySpec(label = "⌫", action = KeyAction.BACKSPACE, weight = 1.5f, isFunctional = true))
        }
        val row4 = listOf(
            KeySpec(label = if (isBengali) "কখগ" else "ABC", action = KeyAction.ALPHA, weight = 1.5f, isFunctional = true),
            KeySpec(label = "<", output = "<", weight = 1.0f, isFunctional = true),
            KeySpec(label = "Space", action = KeyAction.SPACE, weight = 4.5f),
            KeySpec(label = ">", output = ">", weight = 1.0f, isFunctional = true),
            KeySpec(label = actionLabel, action = KeyAction.ENTER, weight = 1.6f, isAction = true)
        )
        return listOf(row1, row2, row3, row4)
    }

    private fun buildNumpad(actionLabel: String): List<List<KeySpec>> {
        return listOf(
            listOf("1", "2", "3", "-").map { KeySpec(label = it, output = it, isFunctional = it == "-") },
            listOf("4", "5", "6", "+").map { KeySpec(label = it, output = it, isFunctional = it == "+") },
            listOf("7", "8", "9", "⌫").map {
                if (it == "⌫") KeySpec(label = "⌫", action = KeyAction.BACKSPACE, isFunctional = true)
                else KeySpec(label = it, output = it)
            },
            listOf(
                KeySpec(label = "*", output = "*", isFunctional = true),
                KeySpec(label = "0", output = "0", hint = "+", subKeys = listOf("+")),
                KeySpec(label = ".", output = ".", isFunctional = true),
                KeySpec(label = actionLabel, action = KeyAction.ENTER, isAction = true)
            )
        )
    }

    private fun buildBottomRow(layoutId: KeyboardLayoutId, actionLabel: String): List<KeySpec> {
        val period = if (layoutId.isBengali) "।" else "."
        val periodSubs = if (layoutId.isBengali) listOf(".", "?", "!", ",", ":", ";", "৳") else listOf("?", "!", ",", ":", ";", "'", "\"")
        return listOf(
            KeySpec(label = if (layoutId.isBengali) "?১২৩" else "?123", action = KeyAction.SYMBOLS, weight = 1.4f, isFunctional = true),
            KeySpec(label = "🌐", action = KeyAction.SWITCH_LANGUAGE, weight = 0.95f, isFunctional = true),
            KeySpec(label = ",", output = ",", hint = "😀", subKeys = listOf("😀", "😂", "❤️", "👍", "🙏"), weight = 1.0f, isFunctional = true),
            KeySpec(label = layoutId.spaceLabel, action = KeyAction.SPACE, weight = 3.95f),
            KeySpec(label = period, output = period, hint = if (layoutId.isBengali) "." else "?", subKeys = periodSubs, weight = 1.1f, isFunctional = true),
            KeySpec(label = actionLabel, action = KeyAction.ENTER, weight = 1.6f, isAction = true)
        )
    }
}
