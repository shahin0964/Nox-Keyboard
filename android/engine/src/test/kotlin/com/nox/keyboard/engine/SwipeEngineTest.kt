package com.nox.keyboard.engine

import com.nox.keyboard.engine.swipe.GesturePathProcessor
import com.nox.keyboard.engine.swipe.KeyCenter
import com.nox.keyboard.engine.swipe.SwipeConfig
import com.nox.keyboard.engine.swipe.SwipeLanguageSupport
import com.nox.keyboard.engine.swipe.SwipePoint
import com.nox.keyboard.engine.swipe.SwipeWordRecognizer
import com.nox.keyboard.languages.BuiltInLanguagePacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeEngineTest {

    private fun buildLayoutCenters(
        rows: List<List<String>>,
        keyWidth: Float = 100f,
        keyHeight: Float = 120f,
    ): List<KeyCenter> {
        val centers = mutableListOf<KeyCenter>()
        rows.forEachIndexed { r, row ->
            val xOffset = if (row.size == 9) keyWidth * 0.5f else 0f
            row.forEachIndexed { c, ch ->
                centers.add(
                    KeyCenter(
                        keyChar = ch,
                        centerX = xOffset + c * keyWidth + keyWidth * 0.5f,
                        centerY = r * keyHeight + keyHeight * 0.5f,
                        width = keyWidth,
                        height = keyHeight,
                    ),
                )
            }
        }
        return centers
    }

    private fun simulateSwipeForWord(word: String, centers: List<KeyCenter>): List<SwipePoint> {
        val map = centers.associateBy { it.keyChar }
        val waypoints = word.mapNotNull { map[it.toString()] }
        val points = mutableListOf<SwipePoint>()
        var t = 0L
        for (i in 0 until waypoints.size - 1) {
            val a = waypoints[i]
            val b = waypoints[i + 1]
            for (step in 0..4) {
                val frac = step / 4f
                points.add(
                    SwipePoint(
                        x = a.centerX + (b.centerX - a.centerX) * frac,
                        y = a.centerY + (b.centerY - a.centerY) * frac,
                        timestampMs = t,
                    ),
                )
                t += 12L
            }
        }
        return points
    }

    @Test
    fun `recognizes english swipe gestures accurately across different screen sizes`() {
        val enPack = BuiltInLanguagePacks.english()
        val rows = listOf(enPack.layout.row1, enPack.layout.row2, enPack.layout.row3)
        val recognizer = SwipeWordRecognizer()

        // Standard phone scale (keyWidth=100) and tablet scale (keyWidth=160)
        for (keyWidth in listOf(72f, 100f, 160f)) {
            val centers = buildLayoutCenters(rows, keyWidth = keyWidth, keyHeight = keyWidth * 1.1f)
            val points = simulateSwipeForWord("hello", centers)
            val results = recognizer.recognize(
                rawPoints = points,
                keyCenters = centers,
                dictionary = enPack.dictionary,
                packId = enPack.metadata.id,
                localeTag = enPack.metadata.localeTag,
            )
            assertTrue("Expected candidates at keyWidth=$keyWidth", results.isNotEmpty())
            assertEquals("hello", results.first().word)
        }
    }

    @Test
    fun `recognizes multilingual swipes for supported direct-layout languages`() {
        val recognizer = SwipeWordRecognizer()

        val dePack = BuiltInLanguagePacks.german()
        val deCenters = buildLayoutCenters(listOf(dePack.layout.row1, dePack.layout.row2, dePack.layout.row3))
        val deResults = recognizer.recognize(
            rawPoints = simulateSwipeForWord("danke", deCenters),
            keyCenters = deCenters,
            dictionary = dePack.dictionary,
            packId = dePack.metadata.id,
            localeTag = dePack.metadata.localeTag,
        )
        assertEquals("danke", deResults.first().word)

        val ruPack = BuiltInLanguagePacks.russian()
        val ruCenters = buildLayoutCenters(listOf(ruPack.layout.row1, ruPack.layout.row2, ruPack.layout.row3))
        val ruResults = recognizer.recognize(
            rawPoints = simulateSwipeForWord("привет", ruCenters),
            keyCenters = ruCenters,
            dictionary = ruPack.dictionary,
            packId = ruPack.metadata.id,
            localeTag = ruPack.metadata.localeTag,
        )
        assertEquals("привет", ruResults.first().word)
    }

    @Test
    fun `rejects normal taps, disabled swipe config, and unsupported language packs`() {
        val enPack = BuiltInLanguagePacks.english()
        val centers = buildLayoutCenters(listOf(enPack.layout.row1, enPack.layout.row2, enPack.layout.row3))
        val recognizer = SwipeWordRecognizer()

        // Short jittery tap must NOT trigger accidental swipe
        val shortTap = listOf(
            SwipePoint(50f, 50f, 0L),
            SwipePoint(58f, 52f, 10L),
            SwipePoint(62f, 54f, 20L),
        )
        assertFalse(GesturePathProcessor.isValidSwipe(shortTap, 100f, SwipeConfig()))
        assertTrue(
            recognizer.recognize(
                shortTap,
                centers,
                enPack.dictionary,
                enPack.metadata.id,
                enPack.metadata.localeTag,
            ).isEmpty(),
        )

        // Disabled setting returns empty
        val validPoints = simulateSwipeForWord("world", centers)
        assertTrue(
            recognizer.recognize(
                validPoints,
                centers,
                enPack.dictionary,
                enPack.metadata.id,
                enPack.metadata.localeTag,
                config = SwipeConfig(enabled = false),
            ).isEmpty(),
        )

        // Unsupported pack (e.g. Chinese Pinyin) is honestly declined
        assertFalse(SwipeLanguageSupport.isSupported("zh_CN"))
        assertTrue(
            recognizer.recognize(
                validPoints,
                centers,
                enPack.dictionary,
                packId = "zh_CN",
                localeTag = "zh-CN",
            ).isEmpty(),
        )
    }

    @Test
    fun `resamples paths to fixed count and boosts candidates using user frequency`() {
        val enPack = BuiltInLanguagePacks.english()
        val centers = buildLayoutCenters(listOf(enPack.layout.row1, enPack.layout.row2, enPack.layout.row3))
        val points = simulateSwipeForWord("keyboard", centers)
        val resampled = GesturePathProcessor.resample(points, 24)
        assertEquals(24, resampled.size)

        val stores = LocalTypingStores()
        stores.recordWordUsage("en-US", "keyboard", previousWord = "nox")
        val recognizer = SwipeWordRecognizer(stores)
        val ranked = recognizer.recognize(
            rawPoints = points,
            keyCenters = centers,
            dictionary = enPack.dictionary,
            packId = "en_US",
            localeTag = "en-US",
            previousWord = "nox",
        )
        assertEquals("keyboard", ranked.first().word)
        assertTrue(ranked.first().score > 0.7)
    }
}
