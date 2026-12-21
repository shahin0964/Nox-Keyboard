package com.nox.keyboard

import com.nox.keyboard.engine.BanglaSpellFixer
import com.nox.keyboard.engine.EmojiSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellAndEmojiTest {

    @Test
    fun commonBanglaMistakesAreFixed() {
        assertEquals("পরীক্ষা", BanglaSpellFixer.fix("পরিক্ষা"))
        assertEquals("জ্ঞান", BanglaSpellFixer.fix("গ্যান"))
        assertEquals("জাতীয়", BanglaSpellFixer.fix("জাতিয\u09BC"))
        assertNull(BanglaSpellFixer.fix("আমি"))
    }

    @Test
    fun emojiSearchUnderstandsEnglishAndBangla() {
        assertEquals("😂", EmojiSearchEngine.search("haha").first())
        assertTrue(EmojiSearchEngine.search("হাসি").contains("😂"))
        assertTrue(EmojiSearchEngine.search("love").take(3).contains("❤️"))
        assertTrue(EmojiSearchEngine.search("zzzqqq").isEmpty())
    }
}
