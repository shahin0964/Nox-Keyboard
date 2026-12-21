package com.nox.keyboard

import com.nox.keyboard.engine.AvroPhoneticEngine
import com.nox.keyboard.engine.EnglishBanglaLexicon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnglishBanglaLexiconTest {

    @Test
    fun englishWordsGetRealBanglaSpelling() {
        assertEquals("কম্পিউটার", EnglishBanglaLexicon.lookup("computer"))
        assertEquals("ফেসবুক", EnglishBanglaLexicon.lookup("Facebook"))
        assertEquals("ইউনিভার্সিটি", EnglishBanglaLexicon.lookup("university"))
    }

    @Test
    fun banglishSuffixesAreUnderstood() {
        assertEquals("ফেসবুকে", EnglishBanglaLexicon.lookup("facebooke"))
        assertEquals("মোবাইলের", EnglishBanglaLexicon.lookup("mobiler"))
        assertEquals("ফোনটা", EnglishBanglaLexicon.lookup("phoneta"))
        assertEquals("ভিডিওতে", EnglishBanglaLexicon.lookup("videote"))
        assertEquals("অ্যাপগুলো", EnglishBanglaLexicon.lookup("appgulo"))
    }

    @Test
    fun everydayBanglishIsNotHijacked() {
        assertNull(EnglishBanglaLexicon.lookup("pare"))
        assertNull(EnglishBanglaLexicon.lookup("take"))
        assertNull(EnglishBanglaLexicon.lookup("kore"))
        assertNull(EnglishBanglaLexicon.lookup("mone"))
    }

    @Test
    fun avroUsesLexiconFirst() {
        assertEquals("কম্পিউটার", AvroPhoneticEngine.transliterate("computer"))
        assertEquals("আমি", AvroPhoneticEngine.transliterate("ami"))
    }
}
