package com.nox.keyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ClipboardItem(
    val id: Long,
    val text: String,
    val pinned: Boolean,
    val createdAt: Long
)

class ClipboardStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "nox_clipboard.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS clips (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                text TEXT NOT NULL UNIQUE,
                pinned INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun addClip(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 4000) return
        if (looksSensitive(clean)) return

        val db = writableDatabase
        val now = System.currentTimeMillis()
        val existingPinned = readableDatabase.rawQuery(
            "SELECT pinned FROM clips WHERE text = ?",
            arrayOf(clean)
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

        val values = ContentValues().apply {
            put("text", clean)
            put("pinned", existingPinned)
            put("created_at", now)
        }
        db.insertWithOnConflict("clips", null, values, SQLiteDatabase.CONFLICT_REPLACE)

        // Keep at most 40 unpinned entries
        db.execSQL(
            """
            DELETE FROM clips WHERE pinned = 0 AND id NOT IN (
                SELECT id FROM clips WHERE pinned = 0 ORDER BY created_at DESC LIMIT 40
            )
            """.trimIndent()
        )
    }

    fun pruneExpired(retentionHours: Int) {
        if (retentionHours <= 0) return
        val cutoff = System.currentTimeMillis() - retentionHours * 3600_000L
        writableDatabase.delete("clips", "pinned = 0 AND created_at < ?", arrayOf(cutoff.toString()))
    }

    fun togglePin(id: Long) {
        writableDatabase.execSQL(
            "UPDATE clips SET pinned = CASE WHEN pinned = 1 THEN 0 ELSE 1 END WHERE id = ?",
            arrayOf(id)
        )
    }

    fun deleteClip(id: Long) {
        writableDatabase.delete("clips", "id = ?", arrayOf(id.toString()))
    }

    fun clearUnpinned() {
        writableDatabase.delete("clips", "pinned = 0", null)
    }

    fun clearAll() {
        writableDatabase.delete("clips", null, null)
    }

    fun getAllClips(retentionHours: Int = 24): List<ClipboardItem> {
        pruneExpired(retentionHours)
        val items = mutableListOf<ClipboardItem>()
        readableDatabase.rawQuery(
            "SELECT id, text, pinned, created_at FROM clips ORDER BY pinned DESC, created_at DESC LIMIT 50",
            null
        ).use { c ->
            while (c.moveToNext()) {
                items.add(
                    ClipboardItem(
                        id = c.getLong(0),
                        text = c.getString(1),
                        pinned = c.getInt(2) == 1,
                        createdAt = c.getLong(3)
                    )
                )
            }
        }
        return items
    }

    private fun looksSensitive(text: String): Boolean {
        val digitsOnly = text.filter { it.isDigit() }
        // Skip likely credit cards (13-19 digits) or 4-6 digit OTPs alone
        if (digitsOnly.length in 13..19 && text.length <= 24) return true
        if (text.length in 4..6 && text.all { it.isDigit() }) return true
        return false
    }
}
