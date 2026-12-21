package com.nox.keyboard

import com.nox.keyboard.engine.BanglaConverter
import com.nox.keyboard.engine.BanglaSearchTranslator
import com.nox.keyboard.engine.CalcEngine
import com.nox.keyboard.engine.EnglishGrammarFixer
import com.nox.keyboard.engine.StylishFontEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProToolsEngineTest {

    @Test
    fun calculatorFollowsOperatorOrder() {
        assertEquals("21", CalcEngine.evaluate("12+3×(4−1)"))
        assertEquals("20", CalcEngine.evaluate("200*10%"))
        assertEquals("3.5", CalcEngine.evaluate("7/2"))
        assertEquals("4", CalcEngine.evaluate("২+২"))
        assertNull(CalcEngine.evaluate("1÷0"))
        assertNull(CalcEngine.evaluate("5+"))
    }

    @Test
    fun banglaConverterWorks() {
        assertEquals("২০২৬", BanglaConverter.toBanglaDigits("2026"))
        assertEquals("21", BanglaConverter.convertNumber("২১"))
        assertEquals("২১", BanglaConverter.convertNumber("21"))
        assertEquals("ডিসেম্বর", BanglaConverter.wordToBangla("december"))
        assertEquals("সোমবার", BanglaConverter.wordToBangla("Monday"))
        assertEquals("250", BanglaConverter.trailingNumber("price 250"))
        assertNull(BanglaConverter.trailingNumber("mp3"))
        assertTrue(BanglaConverter.suggestionsFor("date").isNotEmpty())
    }

    @Test
    fun englishFixesAreSafe() {
        assertEquals("don't", EnglishGrammarFixer.autoCorrect("dont"))
        assertEquals("Don't", EnglishGrammarFixer.autoCorrect("Dont"))
        assertEquals("I", EnglishGrammarFixer.autoCorrect("i"))
        assertEquals("the", EnglishGrammarFixer.autoCorrect("teh"))
        // Banglish words are never touched
        assertNull(EnglishGrammarFixer.autoCorrect("ami"))
        assertNull(EnglishGrammarFixer.autoCorrect("valo"))
        assertEquals("an", EnglishGrammarFixer.articleFix("a", "apple"))
        assertEquals("a", EnglishGrammarFixer.articleFix("an", "book"))
        assertEquals("an", EnglishGrammarFixer.articleFix("a", "hour"))
        assertNull(EnglishGrammarFixer.articleFix("a", "university"))
        assertNull(EnglishGrammarFixer.articleFix("an", "apple"))
    }

    @Test
    fun banglaGifSearchIsTranslated() {
        assertEquals("laugh", BanglaSearchTranslator.toEnglish("হাসি"))
        assertEquals("happy birthday", BanglaSearchTranslator.toEnglish("jonmodin"))
        assertEquals("dance", BanglaSearchTranslator.toEnglish("dance"))
    }

    @Test
    fun newFontsTransform() {
        assertEquals("N̶o̶", StylishFontEngine.transform("No", "strike"))
        assertEquals("ᴺᵒ", StylishFontEngine.transform("No", "superscript"))
        assertTrue(StylishFontEngine.fonts.size >= 37)
    }
}
