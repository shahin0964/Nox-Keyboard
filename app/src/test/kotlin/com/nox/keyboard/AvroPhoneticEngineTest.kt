package com.nox.keyboard

import com.nox.keyboard.engine.AvroPhoneticEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvroPhoneticEngineTest {

    @Test
    fun commonBengaliWordsTransliterateCorrectly() {
        assertEquals("আমি", AvroPhoneticEngine.transliterate("ami"))
        assertEquals("বাংলা", AvroPhoneticEngine.transliterate("bangla"))
        assertEquals("বাংলাদেশ", AvroPhoneticEngine.transliterate("bangladesh"))
        assertEquals("কেমন", AvroPhoneticEngine.transliterate("kemon"))
        assertEquals("ধন্যবাদ", AvroPhoneticEngine.transliterate("dhonnobad"))
        assertEquals("শিক্ষা", AvroPhoneticEngine.transliterate("shikkha"))
    }

    @Test
    fun conjunctsAndDigitsWork() {
        assertEquals("ক্ষ", AvroPhoneticEngine.transliterate("kkh"))
        assertEquals("জ্ঞ", AvroPhoneticEngine.transliterate("gy"))
        assertEquals("১২৩৪৫", AvroPhoneticEngine.transliterate("12345"))
        assertEquals("।", AvroPhoneticEngine.transliterate("."))
        assertEquals(".", AvroPhoneticEngine.transliterate(".."))
    }

    @Test
    fun multiCandidateReturnsRankedOptions() {
        val cands = AvroPhoneticEngine.getCandidates("valo")
        assertTrue(cands.contains("ভালো"))
        assertTrue(cands.contains("ভাল"))
        assertTrue(cands.contains("valo"))
    }
}
