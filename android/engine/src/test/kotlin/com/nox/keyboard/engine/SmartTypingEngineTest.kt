package com.nox.keyboard.engine

import com.nox.keyboard.languages.BuiltInLanguagePacks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SmartTypingEngineTest {

    private val enDict = BuiltInLanguagePacks.english().dictionary
    private val bnDict = BuiltInLanguagePacks.bengaliPhonetic().dictionary

    @Test
    fun `damerau levenshtein handles transposition, insertion, deletion, and substitution`() {
        assertEquals(1, DamerauLevenshtein.distance("teh", "the"))
        assertEquals(1, DamerauLevenshtein.distance("helo", "hello"))
        assertEquals(1, DamerauLevenshtein.distance("keybaord", "keyboard"))
        assertEquals(0, DamerauLevenshtein.distance("Hello", "hello"))
    }

    @Test
    fun `autocorrects misspellings with confidence scoring and supports undo`() {
        val engine = SmartTypingEngine()
        val ctx = TypingContext(localeTag = "en-US", currentWord = "keybaord")

        val suggestions = engine.suggest(ctx, enDict)
        val top = suggestions.first()
        assertEquals("keyboard", top.text)
        assertEquals(SuggestionSource.SPELL_CORRECTION, top.source)
        assertTrue(top.confidence >= 0.72)

        val boundary = engine.onWordBoundary(ctx, separator = " ", dictionary = enDict)
        assertEquals("keyboard", boundary.replacementText)
        assertNotNull(boundary.autocorrectRecord)

        val undo = engine.consumeUndoCorrection()
        assertEquals("keybaord", undo?.originalWord)
        assertEquals("keyboard", undo?.correctedWord)
        assertNull(engine.consumeUndoCorrection())
    }

    @Test
    fun `supports next-word prediction, phrase suggestions, personal dictionary, and shortcuts`() {
        val engine = SmartTypingEngine()

        // Personal dictionary & shortcut
        engine.stores.addPersonalWord("en-US", "NoxStudios")
        engine.stores.putShortcut("en-US", "omw", "On my way!")

        val shortcutSuggestions = engine.suggest(
            TypingContext(localeTag = "en-US", currentWord = "omw"),
            enDict,
        )
        assertEquals("On my way!", shortcutSuggestions.first().text)
        assertEquals(SuggestionSource.SHORTCUT, shortcutSuggestions.first().source)

        val personalSuggestions = engine.suggest(
            TypingContext(localeTag = "en-US", currentWord = "NoxS"),
            enDict,
        )
        assertTrue(personalSuggestions.any { it.text == "NoxStudios" && it.source == SuggestionSource.PERSONAL_DICTIONARY })

        // Default & learned next-word prediction
        val nextWords = engine.suggest(
            TypingContext(localeTag = "en-US", currentWord = "", previousWords = listOf("good")),
            enDict,
        )
        assertTrue(nextWords.any { it.text == "morning" && it.source == SuggestionSource.BIGRAM_NEXT_WORD })

        // Multilingual next-word prediction (Bengali)
        val bnNextWords = engine.suggest(
            TypingContext(localeTag = "bn-BD", currentWord = "", previousWords = listOf("কেমন")),
            bnDict,
        )
        assertTrue(bnNextWords.any { it.text == "আছেন" })
    }

    @Test
    fun `supports double-space automatic punctuation per locale`() {
        val engine = SmartTypingEngine()

        val enPunct = engine.onWordBoundary(
            context = TypingContext(localeTag = "en-US", currentWord = ""),
            separator = " ",
            dictionary = enDict,
            previousCharWasSpace = true,
        )
        assertTrue(enPunct.insertedAutoPunctuation)
        assertEquals(". ", enPunct.replacementText)

        val bnPunct = engine.onWordBoundary(
            context = TypingContext(localeTag = "bn-BD", currentWord = ""),
            separator = " ",
            dictionary = bnDict,
            previousCharWasSpace = true,
        )
        assertTrue(bnPunct.insertedAutoPunctuation)
        assertEquals("। ", bnPunct.replacementText)
    }

    @Test
    fun `strictly blocks learning and prediction in sensitive fields and allows clearing learned data`() {
        val engine = SmartTypingEngine()
        val sensitiveCtx = TypingContext(
            localeTag = "en-US",
            currentWord = "SecretPass123",
            isSensitiveField = true,
            allowPrediction = false,
        )

        assertTrue(engine.suggest(sensitiveCtx, enDict).isEmpty())
        engine.onWordBoundary(sensitiveCtx, separator = " ", dictionary = enDict)
        assertEquals(0, engine.stores.wordFrequency("en-US", "SecretPass123"))

        // User-controlled learning & clear
        val normalCtx = TypingContext(localeTag = "en-US", currentWord = "customword")
        engine.onWordBoundary(normalCtx, separator = " ", dictionary = enDict)
        assertEquals(1, engine.stores.wordFrequency("en-US", "customword"))

        engine.clearAllLearnedData()
        assertEquals(0, engine.stores.wordFrequency("en-US", "customword"))

        // Personalization disabled
        engine.config = engine.config.copy(personalizationEnabled = false)
        engine.onWordBoundary(normalCtx, separator = " ", dictionary = enDict)
        assertEquals(0, engine.stores.wordFrequency("en-US", "customword"))
    }

    @Test
    fun `async smart typing engine computes suggestions off main thread without blocking`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val asyncEngine = AsyncSmartTypingEngine(
            computeDispatcher = dispatcher,
            mainDispatcher = dispatcher,
        )

        var received: List<ScoredSuggestion> = emptyList()
        asyncEngine.requestSuggestions(
            context = TypingContext(localeTag = "en-US", currentWord = "keyb"),
            dictionary = enDict,
        ) { received = it }

        advanceUntilIdle()
        assertTrue(received.any { it.text == "keyboard" })
        asyncEngine.close()
    }
}
