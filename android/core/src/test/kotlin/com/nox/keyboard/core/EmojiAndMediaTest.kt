package com.nox.keyboard.core

import com.nox.keyboard.core.media.EmojiCatalog
import com.nox.keyboard.core.media.EmojiCategory
import com.nox.keyboard.core.media.EmojiHistoryStore
import com.nox.keyboard.core.media.KaomojiCatalog
import com.nox.keyboard.core.media.MediaHistoryStore
import com.nox.keyboard.core.media.MediaItem
import com.nox.keyboard.core.media.MediaKind
import com.nox.keyboard.core.media.MediaPrivacyConfig
import com.nox.keyboard.core.media.MediaResult
import com.nox.keyboard.core.media.SkinToneModifier
import com.nox.keyboard.core.media.TenorMediaProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiAndMediaTest {

    @Test
    fun `emoji catalog supports categories, search, suggestions, skin tones, and combined unicode sequences`() {
        assertTrue(EmojiCatalog.byCategory(EmojiCategory.SMILEYS).isNotEmpty())
        assertTrue(EmojiCatalog.search("heart").any { it.unicode == "❤️" })
        assertTrue(EmojiCatalog.suggestForWord("fire").any { it.unicode == "🔥" })

        // Combined Unicode ZWJ & flag sequences
        assertTrue(EmojiCatalog.search("family").any { it.unicode == "👨‍👩‍👧‍👦" })
        assertTrue(EmojiCatalog.search("bangladesh").any { it.unicode == "🇧🇩" })

        // Skin tone modifier applied only where supported
        val thumbs = EmojiCatalog.entries.first { it.unicode == "👍" }
        assertEquals("👍🏽", thumbs.withSkinTone(SkinToneModifier.MEDIUM))

        val victory = EmojiCatalog.entries.first { it.unicode == "✌️" }
        assertEquals("✌🏻", victory.withSkinTone(SkinToneModifier.LIGHT))

        val smile = EmojiCatalog.entries.first { it.unicode == "😀" }
        assertEquals("😀", smile.withSkinTone(SkinToneModifier.DARK))
    }

    @Test
    fun `emoji recents, favorites, and offline kaomoji work cleanly`() {
        val history = EmojiHistoryStore(maxRecent = 3)
        history.recordUsed("😀")
        history.recordUsed("🔥")
        history.recordUsed("🚀")
        history.recordUsed("😀")
        assertEquals(listOf("😀", "🚀", "🔥"), history.recentEmojis())

        assertTrue(history.toggleFavorite("❤️"))
        assertTrue(history.isFavorite("❤️"))
        assertFalse(history.toggleFavorite("❤️"))

        assertTrue(KaomojiCatalog.entries.any { it.text == "¯\\_(ツ)_/¯" })
    }

    @Test
    fun `tenor media provider strictly respects privacy opt-in and missing API key without fake media`() = runTest {
        val provider = TenorMediaProvider()

        val disabledResult = provider.search(
            query = "happy",
            kind = MediaKind.GIF,
            config = MediaPrivacyConfig(onlineMediaEnabled = false),
        )
        assertEquals(MediaResult.DisabledByPrivacy, disabledResult)

        val unconfiguredResult = provider.search(
            query = "happy",
            kind = MediaKind.STICKER,
            config = MediaPrivacyConfig(onlineMediaEnabled = true, apiKey = ""),
        )
        assertEquals(MediaResult.ProviderNotConfigured, unconfiguredResult)

        val mediaHistory = MediaHistoryStore()
        val item = MediaItem(
            id = "gif_1",
            title = "Celebrate",
            kind = MediaKind.GIF,
            previewUrl = "https://example.com/p.gif",
            contentUrl = "https://example.com/c.gif",
            providerName = "Tenor",
        )
        mediaHistory.recordUsed(item)
        assertEquals(1, mediaHistory.recentByKind(MediaKind.GIF).size)
    }
}
