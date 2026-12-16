package com.nox.keyboard.clipboard

import kotlinx.coroutines.flow.Flow

/**
 * Architectural contract for Nox Keyboard's local clipboard history subsystem.
 */
data class ClipboardRecord(
    val id: String,
    val text: String,
    val isPinned: Boolean,
    val createdAtEpochMs: Long,
)

interface ClipboardRepository {
    fun observeRecent(limit: Int): Flow<List<ClipboardRecord>>
    suspend fun clearUnpinned()
}
