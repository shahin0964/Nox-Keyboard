package com.nox.keyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

enum class ClipItemType(val key: String) {
    TEXT("TEXT"),
    URL("URL"),
    CODE("CODE"),
    IMAGE("IMAGE");

    companion object {
        fun fromKey(key: String?): ClipItemType =
            entries.firstOrNull { it.key == key } ?: TEXT
    }
}

data class ClipboardItem(
    val id: Long,
    val text: String,
    val pinned: Boolean,
    val createdAt: Long,
    val clipType: ClipItemType = ClipItemType.TEXT,
    val imageUri: String = ""
)

class ClipboardStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "nox_clipboard.db",
    null,
    2
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS clips (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                text TEXT NOT NULL UNIQUE,
                pinned INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                clip_type TEXT NOT NULL DEFAULT 'TEXT',
                image_uri TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE clips ADD COLUMN clip_type TEXT NOT NULL DEFAULT 'TEXT'") }
            runCatching { db.execSQL("ALTER TABLE clips ADD COLUMN image_uri TEXT NOT NULL DEFAULT ''") }
        }
    }

    fun addClip(text: String): ClipboardItem? {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 4000) return null

        val type = detectClipType(clean)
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
            put("clip_type", type.key)
            put("image_uri", "")
        }
        val rowId = db.insertWithOnConflict("clips", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        trimUnpinned(db)
        return ClipboardItem(
            id = rowId,
            text = clean,
            pinned = existingPinned == 1,
            createdAt = now,
            clipType = type,
            imageUri = ""
        )
    }

    fun addImageClip(uriString: String, label: String = "Screenshot"): ClipboardItem? {
        val cleanUri = uriString.trim()
        if (cleanUri.isEmpty()) return null
        val uniqueText = "$label • ${cleanUri.takeLast(12)}"
        val db = writableDatabase
        val now = System.currentTimeMillis()
        val existingPinned = readableDatabase.rawQuery(
            "SELECT pinned FROM clips WHERE image_uri = ?",
            arrayOf(cleanUri)
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

        // Remove older duplicate of same URI
        db.delete("clips", "image_uri = ?", arrayOf(cleanUri))

        val values = ContentValues().apply {
            put("text", uniqueText)
            put("pinned", existingPinned)
            put("created_at", now)
            put("clip_type", ClipItemType.IMAGE.key)
            put("image_uri", cleanUri)
        }
        val rowId = db.insertWithOnConflict("clips", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        trimUnpinned(db)
        return ClipboardItem(
            id = rowId,
            text = label,
            pinned = existingPinned == 1,
            createdAt = now,
            clipType = ClipItemType.IMAGE,
            imageUri = cleanUri
        )
    }

    private fun trimUnpinned(db: SQLiteDatabase) {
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
            "SELECT id, text, pinned, created_at, clip_type, image_uri FROM clips ORDER BY pinned DESC, created_at DESC LIMIT 50",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val clipType = ClipItemType.fromKey(c.getString(4))
                val rawText = c.getString(1)
                items.add(
                    ClipboardItem(
                        id = c.getLong(0),
                        text = if (clipType == ClipItemType.IMAGE) "Screenshot" else rawText,
                        pinned = c.getInt(2) == 1,
                        createdAt = c.getLong(3),
                        clipType = clipType,
                        imageUri = c.getString(5).orEmpty()
                    )
                )
            }
        }
        return items
    }

    companion object {
        fun detectClipType(text: String): ClipItemType {
            val trimmed = text.trim()
            val lower = trimmed.lowercase()
            if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.")) {
                return ClipItemType.URL
            }
            val digits = trimmed.count { it.isDigit() }
            if (digits in 4..19 && trimmed.all { it.isDigit() || it == '-' || it == ' ' }) {
                return ClipItemType.CODE
            }
            return ClipItemType.TEXT
        }
    }
}
