package com.nox.keyboard.ime

import com.nox.keyboard.languages.LanguagePack

enum class ShiftState {
    OFF,
    SHIFT_ONCE,
    CAPS_LOCK,
}

enum class KeyStyle {
    PRIMARY,
    SECONDARY,
    ACCENT,
}

sealed interface KeyAction {
    data class Text(val value: String) : KeyAction
    data object Shift : KeyAction
    data object Backspace : KeyAction
    data object Space : KeyAction
    data object EditorAction : KeyAction
    data class SwitchMode(val targetMode: KeyboardMode) : KeyAction
    data object SwitchIme : KeyAction
    data object HideKeyboard : KeyAction
    data object CursorLeft : KeyAction
    data object CursorRight : KeyAction
    data object CycleAlphaLayout : KeyAction
    data object ToggleNumberRow : KeyAction
    data object ToggleOneHanded : KeyAction
    data object SwitchOneHandedSide : KeyAction
    data object ToggleFloating : KeyAction
    data object SwitchLanguage : KeyAction
    data class SelectCandidate(val candidate: String) : KeyAction
    data object UndoAutocorrect : KeyAction
    data object OpenVoiceTyping : KeyAction
    data object OpenClipboard : KeyAction
    data object OpenEmojiPanel : KeyAction
    data object OpenAiPanel : KeyAction
    data object OpenToolsMenu : KeyAction
}

data class KeySpec(
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
    val style: KeyStyle = KeyStyle.PRIMARY,
    val contentDescription: String = label,
    val alternatives: List<String> = emptyList(),
)

/**
 * Builds native keyboard row layouts for QWERTY, AZERTY, QWERTZ, Alphabet (ABC),
 * Number Row, Primary/Secondary Symbols, Numeric/PIN, and Phone fields.
 */
object KeyboardLayoutBuilder {

    private val numberDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    fun buildRows(
        mode: KeyboardMode,
        shiftState: ShiftState,
        profile: InputFieldProfile,
        config: KeyboardLayoutConfig = KeyboardLayoutConfig(),
        languagePack: LanguagePack? = null,
    ): List<List<KeySpec>> = when (mode) {
        KeyboardMode.QWERTY -> buildAlphaRows(shiftState, profile, config, languagePack)
        KeyboardMode.SYMBOLS_PRIMARY -> buildPrimarySymbolsRows(profile)
        KeyboardMode.SYMBOLS_SECONDARY -> buildSecondarySymbolsRows(profile)
        KeyboardMode.NUMERIC -> buildNumericRows(profile)
        KeyboardMode.PHONE -> buildPhoneRows(profile)
    }

    private fun buildAlphaRows(
        shiftState: ShiftState,
        profile: InputFieldProfile,
        config: KeyboardLayoutConfig,
        languagePack: LanguagePack?,
    ): List<List<KeySpec>> {
        val uppercase = shiftState != ShiftState.OFF

        fun letterKey(ch: String, topRowDigit: String? = null): KeySpec {
            val rendered = if (uppercase && ch.length == 1 && ch[0].isLetter()) ch.uppercase() else ch
            return KeySpec(
                label = rendered,
                action = KeyAction.Text(rendered),
                alternatives = AlternativeCharacters.forKey(
                    baseLabel = ch,
                    uppercase = uppercase,
                    topRowDigit = if (config.showNumberRow) null else topRowDigit,
                ),
            )
        }

        val usePackLayout = languagePack != null && languagePack.metadata.id != "en_US"
        val (rawRow1, rawRow2, rawRow3) = if (usePackLayout) {
            Triple(
                languagePack!!.layout.row1,
                languagePack.layout.row2,
                languagePack.layout.row3,
            )
        } else {
            when (config.alphaLayout) {
                AlphaLayoutType.QWERTY -> Triple(
                    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                    listOf("z", "x", "c", "v", "b", "n", "m"),
                )
                AlphaLayoutType.AZERTY -> Triple(
                    listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
                    listOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
                    listOf("w", "x", "c", "v", "b", "n"),
                )
                AlphaLayoutType.QWERTZ -> Triple(
                    listOf("q", "w", "e", "r", "t", "z", "u", "i", "o", "p"),
                    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                    listOf("y", "x", "c", "v", "b", "n", "m"),
                )
                AlphaLayoutType.ALPHABET -> Triple(
                    listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"),
                    listOf("k", "l", "m", "n", "o", "p", "q", "r", "s"),
                    listOf("t", "u", "v", "w", "x", "y", "z"),
                )
            }
        }

        val shiftLabel = when (shiftState) {
            ShiftState.OFF -> "⇧"
            ShiftState.SHIFT_ONCE -> "⬆"
            ShiftState.CAPS_LOCK -> "⇪"
        }

        val row1 = rawRow1.mapIndexed { idx, ch ->
            letterKey(ch, numberDigits.getOrNull(idx))
        }
        val row2 = rawRow2.map { ch -> letterKey(ch) }
        val row3 = buildList {
            add(
                KeySpec(
                    label = shiftLabel,
                    action = KeyAction.Shift,
                    weight = 1.5f,
                    style = if (shiftState == ShiftState.OFF) KeyStyle.SECONDARY else KeyStyle.ACCENT,
                    contentDescription = when (shiftState) {
                        ShiftState.OFF -> "Shift off"
                        ShiftState.SHIFT_ONCE -> "Shift active"
                        ShiftState.CAPS_LOCK -> "Caps lock active"
                    },
                ),
            )
            rawRow3.forEach { add(letterKey(it)) }
            add(
                KeySpec(
                    label = "⌫",
                    action = KeyAction.Backspace,
                    weight = 1.5f,
                    style = KeyStyle.SECONDARY,
                    contentDescription = "Backspace",
                ),
            )
        }

        val packLeftPunct = languagePack?.layout?.leftPunctuation ?: ","
        val packRightPunct = languagePack?.layout?.rightPunctuation ?: "."

        val leftContextual = when (profile.fieldKind) {
            InputFieldKind.EMAIL -> KeySpec("@", KeyAction.Text("@"), 1f, KeyStyle.SECONDARY)
            InputFieldKind.URL -> KeySpec("/", KeyAction.Text("/"), 1f, KeyStyle.SECONDARY)
            else -> KeySpec(
                label = packLeftPunct,
                action = KeyAction.Text(packLeftPunct),
                weight = 1f,
                style = KeyStyle.SECONDARY,
                alternatives = AlternativeCharacters.forKey(packLeftPunct, false),
            )
        }

        val rightContextual = when (profile.fieldKind) {
            InputFieldKind.URL -> KeySpec(
                label = ".com",
                action = KeyAction.Text(".com"),
                weight = 1.2f,
                style = KeyStyle.SECONDARY,
                alternatives = listOf(".org", ".net", ".io", ".dev"),
            )
            else -> KeySpec(
                label = packRightPunct,
                action = KeyAction.Text(packRightPunct),
                weight = 1f,
                style = KeyStyle.SECONDARY,
                alternatives = (languagePack?.layout?.extraPunctuation.orEmpty() +
                    AlternativeCharacters.forKey(packRightPunct, false)).distinct(),
            )
        }

        val spaceLabel = if (usePackLayout) {
            "Nox · ${languagePack!!.metadata.nativeName}"
        } else {
            "Nox · ${config.alphaLayout.displayLabel}"
        }

        val row4 = listOf(
            KeySpec(
                label = "?123",
                action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_PRIMARY),
                weight = 1.5f,
                style = KeyStyle.SECONDARY,
                contentDescription = "Symbols",
            ),
            KeySpec(
                label = "🌐",
                action = KeyAction.SwitchLanguage,
                weight = 1f,
                style = KeyStyle.SECONDARY,
                contentDescription = "Switch language or keyboard",
            ),
            leftContextual,
            KeySpec(
                label = spaceLabel,
                action = KeyAction.Space,
                weight = if (profile.fieldKind == InputFieldKind.URL) 3.3f else 3.5f,
                style = KeyStyle.PRIMARY,
                contentDescription = "Space, swipe to move cursor",
            ),
            rightContextual,
            KeySpec(
                label = profile.actionKind.label,
                action = KeyAction.EditorAction,
                weight = 2.0f,
                style = KeyStyle.ACCENT,
                contentDescription = profile.actionKind.label,
            ),
        )

        return buildList {
            if (config.showNumberRow) {
                add(
                    numberDigits.map { d ->
                        KeySpec(
                            label = d,
                            action = KeyAction.Text(d),
                            alternatives = AlternativeCharacters.forKey(d, false),
                        )
                    },
                )
            }
            add(row1)
            add(row2)
            add(row3)
            add(row4)
        }
    }

    private fun buildPrimarySymbolsRows(profile: InputFieldProfile): List<List<KeySpec>> {
        fun sym(ch: String): KeySpec = KeySpec(
            label = ch,
            action = KeyAction.Text(ch),
            alternatives = AlternativeCharacters.forKey(ch, false),
        )

        val row1 = numberDigits.map(::sym)
        val row2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/").map(::sym)
        val row3 = buildList {
            add(
                KeySpec(
                    label = "=\\<",
                    action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_SECONDARY),
                    weight = 1.5f,
                    style = KeyStyle.SECONDARY,
                    contentDescription = "More symbols",
                ),
            )
            listOf("*", "\"", "'", ":", ";", "!", "?").forEach { add(sym(it)) }
            add(
                KeySpec(
                    label = "⌫",
                    action = KeyAction.Backspace,
                    weight = 1.5f,
                    style = KeyStyle.SECONDARY,
                    contentDescription = "Backspace",
                ),
            )
        }
        val row4 = listOf(
            KeySpec("ABC", KeyAction.SwitchMode(KeyboardMode.QWERTY), 1.4f, KeyStyle.SECONDARY),
            KeySpec("🌐", KeyAction.SwitchIme, 1f, KeyStyle.SECONDARY, "Switch keyboard"),
            KeySpec(",", KeyAction.Text(","), 1f, KeyStyle.SECONDARY),
            KeySpec("Space", KeyAction.Space, 3.8f, KeyStyle.PRIMARY),
            KeySpec(".", KeyAction.Text("."), 1f, KeyStyle.SECONDARY),
            KeySpec(profile.actionKind.label, KeyAction.EditorAction, 1.6f, KeyStyle.ACCENT),
        )
        return listOf(row1, row2, row3, row4)
    }

    private fun buildSecondarySymbolsRows(profile: InputFieldProfile): List<List<KeySpec>> {
        fun sym(ch: String): KeySpec = KeySpec(label = ch, action = KeyAction.Text(ch))

        val row1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "△").map(::sym)
        val row2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map(::sym)
        val row3 = buildList {
            add(
                KeySpec(
                    label = "?123",
                    action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_PRIMARY),
                    weight = 1.5f,
                    style = KeyStyle.SECONDARY,
                    contentDescription = "Primary symbols",
                ),
            )
            listOf("%", "©", "®", "™", "✓", "[", "]").forEach { add(sym(it)) }
            add(
                KeySpec(
                    label = "⌫",
                    action = KeyAction.Backspace,
                    weight = 1.5f,
                    style = KeyStyle.SECONDARY,
                    contentDescription = "Backspace",
                ),
            )
        }
        val row4 = listOf(
            KeySpec("ABC", KeyAction.SwitchMode(KeyboardMode.QWERTY), 1.4f, KeyStyle.SECONDARY),
            KeySpec("<", KeyAction.Text("<"), 1f, KeyStyle.SECONDARY),
            KeySpec(">", KeyAction.Text(">"), 1f, KeyStyle.SECONDARY),
            KeySpec("Space", KeyAction.Space, 3.8f, KeyStyle.PRIMARY),
            KeySpec(".", KeyAction.Text("."), 1f, KeyStyle.SECONDARY),
            KeySpec(profile.actionKind.label, KeyAction.EditorAction, 1.6f, KeyStyle.ACCENT),
        )
        return listOf(row1, row2, row3, row4)
    }

    private fun buildNumericRows(profile: InputFieldProfile): List<List<KeySpec>> {
        fun digit(d: String): KeySpec = KeySpec(label = d, action = KeyAction.Text(d))
        val isPin = profile.fieldKind == InputFieldKind.PIN

        return listOf(
            listOf(digit("1"), digit("2"), digit("3"), KeySpec("-", KeyAction.Text("-"), 1f, KeyStyle.SECONDARY)),
            listOf(digit("4"), digit("5"), digit("6"), KeySpec(" ", KeyAction.Space, 1f, KeyStyle.SECONDARY, "Space")),
            listOf(digit("7"), digit("8"), digit("9"), KeySpec("⌫", KeyAction.Backspace, 1f, KeyStyle.SECONDARY, "Backspace")),
            listOf(
                if (isPin) {
                    KeySpec("⌄", KeyAction.HideKeyboard, 1f, KeyStyle.SECONDARY, "Hide keyboard")
                } else {
                    KeySpec(".", KeyAction.Text("."), 1f, KeyStyle.SECONDARY)
                },
                digit("0"),
                KeySpec("🌐", KeyAction.SwitchIme, 1f, KeyStyle.SECONDARY, "Switch keyboard"),
                KeySpec(profile.actionKind.label, KeyAction.EditorAction, 1f, KeyStyle.ACCENT),
            ),
        )
    }

    private fun buildPhoneRows(profile: InputFieldProfile): List<List<KeySpec>> {
        fun key(k: String): KeySpec = KeySpec(label = k, action = KeyAction.Text(k))

        return listOf(
            listOf(key("1"), key("2"), key("3"), KeySpec("+", KeyAction.Text("+"), 1f, KeyStyle.SECONDARY)),
            listOf(key("4"), key("5"), key("6"), KeySpec("-", KeyAction.Text("-"), 1f, KeyStyle.SECONDARY)),
            listOf(key("7"), key("8"), key("9"), KeySpec("⌫", KeyAction.Backspace, 1f, KeyStyle.SECONDARY, "Backspace")),
            listOf(
                key("*"),
                key("0"),
                key("#"),
                KeySpec(profile.actionKind.label, KeyAction.EditorAction, 1f, KeyStyle.ACCENT),
            ),
        )
    }
}
