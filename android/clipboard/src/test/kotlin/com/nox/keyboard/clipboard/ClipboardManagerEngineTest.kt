package com.nox.keyboard.clipboard

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardManagerEngineTest {

    @Test
    fun `disabled history by default never silently collects clipboard content`() = runTest {
        val engine = ClipboardManagerEngine(InMemoryClipboardStorage())
        assertFalse(engine.config.historyEnabled)
        val captured = engine.captureText("Hello world")
        assertNull(captured)
        assertTrue(engine.search().isEmpty())
    }

    @Test
    fun `supports capture, categories, pin, unpin, search, delete, and clear unpinned`() = runTest {
        var now = 1_000_000L
        val engine = ClipboardManagerEngine(
            storage = InMemoryClipboardStorage(),
            config = ClipboardRetentionConfig(historyEnabled = true, maxUnpinnedEntries = 10, retentionHours = 24),
            clockMs = { now },
        )

        val link = engine.captureText("https://noxstudios.io")
        now += 1000
        val email = engine.captureText("hello@noxstudios.io")
        now += 1000
        val note = engine.captureText("Meeting at 5pm")
        val snippet = engine.addSnippet("Address", "Dhaka, Bangladesh")

        assertNotNull(link)
        assertEquals(ClipboardCategory.LINKS, link!!.category)
        assertEquals(ClipboardCategory.EMAILS, email!!.category)
        assertEquals(ClipboardCategory.SNIPPETS, snippet!!.category)

        // Pin note, verify clearUnpinned keeps pinned + snippets
        engine.setPinned(note!!.id, true)
        engine.clearUnpinned()

        val remaining = engine.search()
        assertEquals(2, remaining.size)
        assertTrue(remaining.any { it.id == note.id && it.isPinned })
        assertTrue(remaining.any { it.id == snippet.id && it.isSnippet })

        // Search by snippet title
        val found = engine.search(query = "address", category = ClipboardCategory.SNIPPETS)
        assertEquals(1, found.size)
        assertEquals("Dhaka, Bangladesh", found.first().text)

        // Delete individual entry
        engine.deleteEntry(note.id)
        assertEquals(1, engine.search().size)
    }

    @Test
    fun `rejects sensitive content including OS sensitive flag, OTPs, JWTs, private keys, and payment cards`() = runTest {
        val engine = ClipboardManagerEngine(
            storage = InMemoryClipboardStorage(),
            config = ClipboardRetentionConfig(historyEnabled = true),
        )

        assertNull(engine.captureText("Normal text", isMarkedSensitiveByOs = true))
        assertNull(engine.captureText("Normal text", isActiveFieldSensitive = true))
        assertNull(engine.captureText("Your verification code is 482910"))
        assertNull(engine.captureText("-----BEGIN RSA PRIVATE KEY-----\nabc"))
        assertNull(engine.captureText("eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.abc123def456"))
        assertNull(engine.captureText("4532 0151 1283 0366")) // Luhn-valid test card
        assertTrue(engine.search().isEmpty())
    }

    @Test
    fun `prunes expired unpinned entries based on configurable retention while keeping pinned items`() = runTest {
        var now = 10_000_000L
        val engine = ClipboardManagerEngine(
            storage = InMemoryClipboardStorage(),
            config = ClipboardRetentionConfig(historyEnabled = true, retentionHours = 1),
            clockMs = { now },
        )

        val oldItem = engine.captureText("Old temporary text")!!
        val pinnedItem = engine.captureText("Keep forever")!!
        engine.setPinned(pinnedItem.id, true)

        // Advance 2 hours
        now += 2 * 3_600_000L
        engine.initialize()

        val remaining = engine.search()
        assertEquals(1, remaining.size)
        assertEquals(pinnedItem.id, remaining.first().id)
        assertFalse(remaining.any { it.id == oldItem.id })
    }
}
