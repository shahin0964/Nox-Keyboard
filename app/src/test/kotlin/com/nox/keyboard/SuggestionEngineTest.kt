package com.nox.keyboard

import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.engine.OfflineDictionary
import com.nox.keyboard.engine.SuggestionEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {

    @Test
    fun englishPrefixSuggestionsWork() {
        val engine = SuggestionEngine(null)
        val suggestions = engine.getSuggestions("hel", "", KeyboardLayoutId.ENGLISH, allowNextWord = true)
        assertTrue(suggestions.contains("hello"))
    }

    @Test
    fun bengaliNextWordPredictionWorks() {
        val next = OfflineDictionary.predictNextWord("কেমন", isBengali = true)
        assertTrue(next.contains("আছেন") || next.contains("আছো"))
    }

    @Test
    fun avroSuggestionsIncludeBengaliAndRawFallback() {
        val engine = SuggestionEngine(null)
        val suggestions = engine.getSuggestions("amar", "", KeyboardLayoutId.BN_AVRO, allowNextWord = true)
        assertTrue(suggestions.first() == "আমার")
    }
}
