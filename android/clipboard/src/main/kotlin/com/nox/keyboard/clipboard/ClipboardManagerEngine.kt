package com.nox.keyboard.clipboard

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class ClipboardRetentionConfig(
    /**
     * Explicit user opt-in for clipboard history capture (disabled by default for privacy).
     */
    val historyEnabled: Boolean = false,
    val maxUnpinnedEntries: Int = 30,
    val retentionHours: Int = 24,
) {
    val safeMaxEntries: Int get() = maxUnpinnedEntries.coerceIn(5, 200)
    val safeRetentionHours: Int get() = retentionHours.coerceIn(1, 720)
}

data class ClipboardItem(
    val id: String,
    val text: String,
    val title: String? = null,
    val category: ClipboardCategory = ClipboardCategory.RECENT,
    val isPinned: Boolean = false,
    val isSnippet: Boolean = false,
    val createdAtEpochMs: Long,
    val lastUsedAtEpochMs: Long,
)

/**
 * Storage abstraction backed by Room ([RoomClipboardStorage]) on Android
 * or in-memory storage for deterministic JVM unit tests.
 */
interface ClipboardStorage {
    suspend fun loadAll(): List<ClipboardItem>
    suspend fun save(item: ClipboardItem)
    suspend fun updatePinned(id: String, pinned: Boolean)
    suspend fun updateLastUsed(id: String, timestampMs: Long)
    suspend fun delete(id: String)
    suspend fun clearUnpinned()
    suspend fun pruneOlderThan(cutoffEpochMs: Long)
}

class RoomClipboardStorage(
    private val dao: ClipboardEntryDao,
) : ClipboardStorage {
    override suspend fun loadAll(): List<ClipboardItem> =
        dao.getAllEntries().map { it.toDomain() }

    override suspend fun save(item: ClipboardItem) =
        dao.upsert(item.toEntity())

    override suspend fun updatePinned(id: String, pinned: Boolean) =
        dao.setPinned(id, pinned)

    override suspend fun updateLastUsed(id: String, timestampMs: Long) =
        dao.markUsed(id, timestampMs)

    override suspend fun delete(id: String) =
        dao.deleteById(id)

    override suspend fun clearUnpinned() =
        dao.clearUnpinnedHistory()

    override suspend fun pruneOlderThan(cutoffEpochMs: Long) =
        dao.pruneOlderThan(cutoffEpochMs)

    private fun ClipboardEntryEntity.toDomain() = ClipboardItem(
        id = id,
        text = text,
        title = title,
        category = runCatching { ClipboardCategory.valueOf(category) }.getOrDefault(ClipboardCategory.RECENT),
        isPinned = isPinned,
        isSnippet = isSnippet,
        createdAtEpochMs = createdAtEpochMs,
        lastUsedAtEpochMs = lastUsedAtEpochMs,
    )

    private fun ClipboardItem.toEntity() = ClipboardEntryEntity(
        id = id,
        text = text,
        title = title,
        category = category.name,
        isPinned = isPinned,
        isSnippet = isSnippet,
        createdAtEpochMs = createdAtEpochMs,
        lastUsedAtEpochMs = lastUsedAtEpochMs,
    )
}

class InMemoryClipboardStorage : ClipboardStorage {
    private val items = LinkedHashMap<String, ClipboardItem>()

    override suspend fun loadAll(): List<ClipboardItem> = items.values.toList()
    override suspend fun save(item: ClipboardItem) { items[item.id] = item }
    override suspend fun updatePinned(id: String, pinned: Boolean) {
        items[id]?.let { items[id] = it.copy(isPinned = pinned) }
    }
    override suspend fun updateLastUsed(id: String, timestampMs: Long) {
        items[id]?.let { items[id] = it.copy(lastUsedAtEpochMs = timestampMs) }
    }
    override suspend fun delete(id: String) { items.remove(id) }
    override suspend fun clearUnpinned() {
        val toRemove = items.values.filter { !it.isPinned && !it.isSnippet }.map { it.id }
        toRemove.forEach { items.remove(it) }
    }
    override suspend fun pruneOlderThan(cutoffEpochMs: Long) {
        val toRemove = items.values
            .filter { !it.isPinned && !it.isSnippet && it.createdAtEpochMs < cutoffEpochMs }
            .map { it.id }
        toRemove.forEach { items.remove(it) }
    }
}

/**
 * Privacy-first Clipboard Manager Engine (Patch 08).
 *
 * - Strictly respects user opt-in ([ClipboardRetentionConfig.historyEnabled]).
 * - Automatically rejects sensitive content (Android EXTRA_IS_SENSITIVE, payment cards, tokens, OTPs).
 * - Supports pin/unpin, snippets, categories, search, recently used, and configurable retention.
 */
class ClipboardManagerEngine(
    private val storage: ClipboardStorage,
    var config: ClipboardRetentionConfig = ClipboardRetentionConfig(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : ClipboardRepository {

    private val _items = MutableStateFlow<List<ClipboardItem>>(emptyList())

    suspend fun initialize() {
        pruneExpired()
        refresh()
    }

    /**
     * Captures a text clipboard entry ONLY when history is enabled, not marked sensitive
     * by Android, not detected as sensitive text, and not captured inside a sensitive input field.
     */
    suspend fun captureText(
        rawText: String,
        isMarkedSensitiveByOs: Boolean = false,
        isActiveFieldSensitive: Boolean = false,
    ): ClipboardItem? {
        if (!config.historyEnabled || isMarkedSensitiveByOs || isActiveFieldSensitive) {
            return null
        }
        val clean = rawText.trim()
        if (clean.isEmpty() || ClipboardSensitivityDetector.isSensitiveText(clean)) {
            return null
        }

        val now = clockMs()
        val existing = storage.loadAll().firstOrNull { !it.isSnippet && it.text == clean }
        val item = if (existing != null) {
            existing.copy(lastUsedAtEpochMs = now)
        } else {
            ClipboardItem(
                id = UUID.randomUUID().toString(),
                text = clean,
                category = classifyCategory(clean),
                isPinned = false,
                isSnippet = false,
                createdAtEpochMs = now,
                lastUsedAtEpochMs = now,
            )
        }

        storage.save(item)
        pruneExpired()
        enforceMaxUnpinnedLimit()
        refresh()
        return item
    }

    suspend fun addSnippet(title: String, body: String): ClipboardItem? {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return null
        val now = clockMs()
        val item = ClipboardItem(
            id = UUID.randomUUID().toString(),
            text = cleanBody,
            title = cleanTitle,
            category = ClipboardCategory.SNIPPETS,
            isPinned = true,
            isSnippet = true,
            createdAtEpochMs = now,
            lastUsedAtEpochMs = now,
        )
        storage.save(item)
        refresh()
        return item
    }

    suspend fun setPinned(id: String, pinned: Boolean) {
        storage.updatePinned(id, pinned)
        refresh()
    }

    suspend fun markUsed(id: String) {
        storage.updateLastUsed(id, clockMs())
        refresh()
    }

    suspend fun deleteEntry(id: String) {
        storage.delete(id)
        refresh()
    }

    override suspend fun clearUnpinned() {
        storage.clearUnpinned()
        refresh()
    }

    suspend fun search(
        query: String = "",
        category: ClipboardCategory = ClipboardCategory.ALL,
    ): List<ClipboardItem> {
        val all = sortedItems(storage.loadAll())
        val q = query.trim().lowercase()
        return all.filter { item ->
            val categoryMatch = when (category) {
                ClipboardCategory.ALL -> true
                ClipboardCategory.PINNED -> item.isPinned
                ClipboardCategory.RECENT -> !item.isSnippet
                ClipboardCategory.SNIPPETS -> item.isSnippet
                else -> item.category == category
            }
            val queryMatch = q.isEmpty() ||
                item.text.lowercase().contains(q) ||
                (item.title?.lowercase()?.contains(q) == true)
            categoryMatch && queryMatch
        }
    }

    suspend fun recentlyUsed(limit: Int = 10): List<ClipboardItem> =
        storage.loadAll()
            .sortedByDescending { it.lastUsedAtEpochMs }
            .take(limit)

    override fun observeRecent(limit: Int): Flow<List<ClipboardRecord>> =
        _items.map { list ->
            list.take(limit).map { item ->
                ClipboardRecord(
                    id = item.id,
                    text = item.text,
                    isPinned = item.isPinned,
                    createdAtEpochMs = item.createdAtEpochMs,
                )
            }
        }

    private suspend fun pruneExpired() {
        val cutoff = clockMs() - (config.safeRetentionHours * 3_600_000L)
        storage.pruneOlderThan(cutoff)
    }

    private suspend fun enforceMaxUnpinnedLimit() {
        val unpinned = storage.loadAll()
            .filter { !it.isPinned && !it.isSnippet }
            .sortedByDescending { it.lastUsedAtEpochMs }
        if (unpinned.size > config.safeMaxEntries) {
            unpinned.drop(config.safeMaxEntries).forEach { storage.delete(it.id) }
        }
    }

    private suspend fun refresh() {
        _items.value = sortedItems(storage.loadAll())
    }

    private fun sortedItems(items: List<ClipboardItem>): List<ClipboardItem> =
        items.sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }
                .thenByDescending { it.lastUsedAtEpochMs },
        )

    companion object {
        private val urlRegex = Regex("^https?://\\S+", RegexOption.IGNORE_CASE)
        private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun classifyCategory(text: String): ClipboardCategory = when {
            urlRegex.matches(text) -> ClipboardCategory.LINKS
            emailRegex.matches(text) -> ClipboardCategory.EMAILS
            else -> ClipboardCategory.RECENT
        }
    }
}
