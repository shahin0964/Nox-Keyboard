package com.nox.keyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log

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

/**
 * Local clipboard history.
 *
 * Crash-hardening (v1.0.15):
 * - ONE shared instance per process ([get]). Before, the keyboard service and the companion
 *   app each opened their own SQLiteOpenHelper on the same file, which can throw
 *   "database is locked" on some phones when both write at the same time.
 * - Self-healing schema: phones that had an older/dev build installed could have a table
 *   without `clip_type` / `image_uri` (or a higher DB version). Opening the clipboard panel then
 *   crashed with "no such column" or "Can't downgrade database". The table is now repaired
 *   or rebuilt automatically.
 * - Every public method is exception-safe and returns a harmless default instead of crashing
 *   the keyboard.
 */
class ClipboardStore private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {

    init {
        // WAL lets the keyboard write while the app reads (and vice versa) without lock errors.
        runCatching { setWriteAheadLoggingEnabled(true) }
    }

    override fun onCreate(db: SQLiteDatabase) {
        createTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        ensureSchema(db)
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Never crash because an older build is installed over a newer one.
        rebuildTable(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        if (!db.isReadOnly) ensureSchema(db)
    }

    private fun createTable(db: SQLiteDatabase) {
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

    private fun rebuildTable(db: SQLiteDatabase) {
        runCatching { db.execSQL("DROP TABLE IF EXISTS clips") }
        createTable(db)
    }

    /** Adds any missing columns; rebuilds the table if it is unusable. */
    private fun ensureSchema(db: SQLiteDatabase) {
        try {
            createTable(db)
            val cols = HashSet<String>()
            db.rawQuery("PRAGMA table_info(clips)", null).use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIdx >= 0) cols.add(c.getString(nameIdx).orEmpty())
                }
            }
            val required = listOf("id", "text", "pinned", "created_at")
            if (!cols.containsAll(required)) {
                rebuildTable(db)
                return
            }
            if ("clip_type" !in cols) {
                db.execSQL("ALTER TABLE clips ADD COLUMN clip_type TEXT NOT NULL DEFAULT 'TEXT'")
            }
            if ("image_uri" !in cols) {
                db.execSQL("ALTER TABLE clips ADD COLUMN image_uri TEXT NOT NULL DEFAULT ''")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Clipboard schema repair failed, rebuilding", t)
            runCatching { rebuildTable(db) }
        }
    }

    private fun db(): SQLiteDatabase? = try {
        writableDatabase
    } catch (t: Throwable) {
        Log.w(TAG, "Clipboard DB unavailable", t)
        null
    }

    private inline fun <T> safe(default: T, block: (SQLiteDatabase) -> T): T {
        val db = db() ?: return default
        return try {
            block(db)
        } catch (t: Throwable) {
            com.nox.keyboard.diag.NoxCrashReporter.recordNonFatal("ClipboardStore", t)
            default
        }
    }

    @Synchronized
    fun addClip(text: String): ClipboardItem? {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > MAX_TEXT_LEN) return null
        return safe(null) { db ->
            val type = detectClipType(clean)
            val now = System.currentTimeMillis()
            val existingPinned = db.rawQuery(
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
            ClipboardItem(
                id = rowId,
                text = clean,
                pinned = existingPinned == 1,
                createdAt = now,
                clipType = type,
                imageUri = ""
            )
        }
    }

    @Synchronized
    fun addImageClip(uriString: String, label: String = "Screenshot"): ClipboardItem? {
        val cleanUri = uriString.trim()
        if (cleanUri.isEmpty()) return null
        return safe(null) { db ->
            // Full URI keeps the UNIQUE text column collision-free between different images
            val uniqueText = "$label • $cleanUri"
            val now = System.currentTimeMillis()
            val existingPinned = db.rawQuery(
                "SELECT pinned FROM clips WHERE image_uri = ?",
                arrayOf(cleanUri)
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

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
            ClipboardItem(
                id = rowId,
                text = label,
                pinned = existingPinned == 1,
                createdAt = now,
                clipType = ClipItemType.IMAGE,
                imageUri = cleanUri
            )
        }
    }

    private fun trimUnpinned(db: SQLiteDatabase) {
        runCatching {
            db.execSQL(
                """
                DELETE FROM clips WHERE pinned = 0 AND id NOT IN (
                    SELECT id FROM clips WHERE pinned = 0 ORDER BY created_at DESC LIMIT $MAX_UNPINNED
                )
                """.trimIndent()
            )
        }
    }

    @Synchronized
    fun pruneExpired(retentionHours: Int) {
        if (retentionHours <= 0) return
        safe(Unit) { db ->
            val cutoff = System.currentTimeMillis() - retentionHours * 3_600_000L
            db.delete("clips", "pinned = 0 AND created_at < ?", arrayOf(cutoff.toString()))
            Unit
        }
    }

    @Synchronized
    fun togglePin(id: Long) {
        safe(Unit) { db ->
            db.execSQL(
                "UPDATE clips SET pinned = CASE WHEN pinned = 1 THEN 0 ELSE 1 END WHERE id = ?",
                arrayOf<Any>(id)
            )
        }
    }

    @Synchronized
    fun deleteClip(id: Long) {
        safe(Unit) { db ->
            db.delete("clips", "id = ?", arrayOf(id.toString()))
            Unit
        }
    }

    @Synchronized
    fun clearUnpinned() {
        safe(Unit) { db ->
            db.delete("clips", "pinned = 0", null)
            Unit
        }
    }

    @Synchronized
    fun clearAll() {
        safe(Unit) { db ->
            db.delete("clips", null, null)
            Unit
        }
    }

    @Synchronized
    fun getAllClips(retentionHours: Int = 24): List<ClipboardItem> {
        pruneExpired(retentionHours)
        return safe(emptyList()) { db ->
            val items = mutableListOf<ClipboardItem>()
            db.rawQuery(
                "SELECT id, text, pinned, created_at, clip_type, image_uri FROM clips ORDER BY pinned DESC, created_at DESC LIMIT 60",
                null
            ).use { c ->
                while (c.moveToNext()) {
                    val clipType = ClipItemType.fromKey(c.getString(4))
                    val rawText = c.getString(1).orEmpty()
                    val imageUri = c.getString(5).orEmpty()
                    // An "image" row without a URI is unusable — skip it instead of crashing on paste
                    if (clipType == ClipItemType.IMAGE && imageUri.isBlank()) continue
                    items.add(
                        ClipboardItem(
                            id = c.getLong(0),
                            text = if (clipType == ClipItemType.IMAGE) "Screenshot" else rawText,
                            pinned = c.getInt(2) == 1,
                            createdAt = c.getLong(3),
                            clipType = clipType,
                            imageUri = imageUri
                        )
                    )
                }
            }
            items
        }
    }

    /** Shared instance — never close it from an Activity or the keyboard service. */
    override fun close() {
        // Intentionally kept open for the whole process lifetime (shared by IME + app).
    }

    companion object {
        private const val TAG = "NoxClipboard"
        private const val DB_NAME = "nox_clipboard.db"
        private const val DB_VERSION = 3
        private const val MAX_TEXT_LEN = 8000
        private const val MAX_UNPINNED = 40

        @Volatile
        private var instance: ClipboardStore? = null

        fun get(context: Context): ClipboardStore =
            instance ?: synchronized(this) {
                instance ?: ClipboardStore(context.applicationContext).also { instance = it }
            }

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
