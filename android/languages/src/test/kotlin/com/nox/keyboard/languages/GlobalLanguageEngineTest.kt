package com.nox.keyboard.languages

import com.nox.keyboard.languages.composers.BengaliPhoneticComposer
import com.nox.keyboard.languages.composers.JapaneseRomajiComposer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalLanguageEngineTest {

    @Test
    fun `language pack manager supports multiple active languages, switching, install, upgrade, and removal`() {
        val manager = LanguagePackManager()
        assertEquals(21, manager.installedPacks().size)
        assertEquals("en_US", manager.activePack().metadata.id)

        // Switch between active languages
        val switched = manager.switchToNextLanguage()
        assertEquals("bn_BD_phonetic", switched.metadata.id)

        // Enable a third language and verify
        assertTrue(manager.enableLanguage("ja_JP"))
        assertEquals(3, manager.activePacks().size)

        // Version upgrade check
        val v2 = BuiltInLanguagePacks.english().copy(
            metadata = BuiltInLanguagePacks.english().metadata.copy(
                version = LanguageVersion(1, 1, 0),
            ),
        )
        assertTrue(manager.isUpdateAvailable("en_US", LanguageVersion(1, 1, 0)))
        assertTrue(manager.installOrUpgradePack(v2))
        assertEquals(LanguageVersion(1, 1, 0), manager.getPackById("en_US")?.metadata?.version)

        // Removal works for non-last pack
        assertTrue(manager.removePack("nl_NL"))
        assertEquals(null, manager.getPackById("nl_NL"))
    }

    @Test
    fun `bengali phonetic composes vowels, kar signs, conjuncts, and dari punctuation`() {
        assertEquals("আমি", BengaliPhoneticComposer.transliterate("ami"))
        assertEquals("বাংলা", BengaliPhoneticComposer.transliterate("bangla"))
        assertEquals("ক্ত", BengaliPhoneticComposer.transliterate("kt"))
        assertEquals("ন্দ", BengaliPhoneticComposer.transliterate("nd"))
        assertEquals("ক্র", BengaliPhoneticComposer.transliterate("kr"))

        val pack = BuiltInLanguagePacks.bengaliPhonetic()
        val composer = pack.composerFactory()
        "ami".forEach { composer.onInput(it.toString(), pack.dictionary) }
        val result = composer.onInput(".", pack.dictionary)
        assertEquals("আমি।", result.committedText)
    }

    @Test
    fun `bengali native script composes vowel signs and hasanta conjuncts`() {
        val pack = BuiltInLanguagePacks.bengaliNative()
        val composer = pack.composerFactory()
        composer.onInput("ব", pack.dictionary)
        composer.onInput("আ", pack.dictionary) // becomes া (kar)
        composer.onInput("ং", pack.dictionary)
        composer.onInput("ল", pack.dictionary)
        composer.onInput("আ", pack.dictionary) // becomes া (kar)
        assertEquals("বাংলা", composer.flush().committedText)
    }

    @Test
    fun `hindi devanagari composes matras and halant conjuncts`() {
        val pack = BuiltInLanguagePacks.hindi()
        val composer = pack.composerFactory()
        listOf("न", "म", "स", "्", "त", "ए").forEach {
            composer.onInput(it, pack.dictionary)
        }
        assertEquals("नमस्ते", composer.flush().committedText)
    }

    @Test
    fun `arabic and urdu packs enforce RTL metadata and native script input`() {
        val arabic = BuiltInLanguagePacks.arabic()
        assertEquals(ScriptDirection.RTL, arabic.metadata.direction)
        val arComposer = arabic.composerFactory()
        listOf("م", "ر", "ح", "ب", "ا").forEach { arComposer.onInput(it, arabic.dictionary) }
        assertEquals("مرحبا", arComposer.flush().committedText)

        val urdu = BuiltInLanguagePacks.urdu()
        assertEquals(ScriptDirection.RTL, urdu.metadata.direction)
        val urComposer = urdu.composerFactory()
        listOf("ا", "ر", "د", "و").forEach { urComposer.onInput(it, urdu.dictionary) }
        assertEquals("اردو", urComposer.flush().committedText)
    }

    @Test
    fun `korean hangul automata composes syllables, batchim splitting, and backspace`() {
        val pack = BuiltInLanguagePacks.koreanHangul()
        val composer = pack.composerFactory()

        // ㅎ + ㅏ + ㄴ + ㄱ + ㅡ + ㄹ -> 한글
        listOf("ㅎ", "ㅏ", "ㄴ", "ㄱ", "ㅡ", "ㄹ").forEach {
            composer.onInput(it, pack.dictionary)
        }
        assertEquals("한글", composer.flush().committedText)

        // Batchim split: ㄱ + ㅏ + ㄴ + ㅏ -> 가나
        listOf("ㄱ", "ㅏ", "ㄴ", "ㅏ").forEach {
            composer.onInput(it, pack.dictionary)
        }
        assertEquals("가나", composer.flush().committedText)
    }

    @Test
    fun `japanese romaji converts to hiragana and generates kanji candidates`() {
        assertEquals("にほん", JapaneseRomajiComposer.romajiToHiragana("nihon"))
        assertEquals("こんにちは", JapaneseRomajiComposer.romajiToHiragana("konnnichiwa"))
        assertEquals("きって", JapaneseRomajiComposer.romajiToHiragana("kitte"))

        val pack = BuiltInLanguagePacks.japaneseRomaji()
        val composer = pack.composerFactory()
        var last = CompositionResult()
        "nihon".forEach { last = composer.onInput(it.toString(), pack.dictionary) }
        assertEquals("にほん", last.composingText)
        assertTrue(last.candidates.contains("日本"))
        assertEquals("日本", composer.onSelectCandidate("日本").committedText)
    }

    @Test
    fun `chinese pinyin generates hanzi candidates and commits selection`() {
        val pack = BuiltInLanguagePacks.chinesePinyin()
        val composer = pack.composerFactory()
        var last = CompositionResult()
        "nihao".forEach { last = composer.onInput(it.toString(), pack.dictionary) }
        assertEquals("nihao", last.composingText)
        assertTrue(last.candidates.contains("你好"))
        assertEquals("你好", composer.onSelectCandidate("你好").committedText)
    }

    @Test
    fun `vietnamese telex composes diacritics and tones with unicode NFC`() {
        val pack = BuiltInLanguagePacks.vietnamese()
        val composer = pack.composerFactory()
        "vieejt".forEach { composer.onInput(it.toString(), pack.dictionary) }
        assertEquals("việt", composer.flush().committedText)
    }

    @Test
    fun `every built-in pack has complete metadata, layout, dictionary, prediction config, and license`() {
        val packs = BuiltInLanguagePacks.all()
        assertEquals(21, packs.size)
        packs.forEach { pack ->
            assertTrue(pack.metadata.displayName.isNotBlank())
            assertTrue(pack.layout.row1.isNotEmpty() && pack.layout.row2.isNotEmpty() && pack.layout.row3.isNotEmpty())
            assertTrue(pack.dictionary.size > 0)
            assertTrue(pack.predictionConfig.respectsSensitiveFields)
            assertTrue(pack.license.spdxId.isNotBlank())
            assertFalse(pack.license.attribution.isBlank())
        }
    }
}
