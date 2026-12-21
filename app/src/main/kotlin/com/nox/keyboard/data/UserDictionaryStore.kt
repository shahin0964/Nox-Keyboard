package com.nox.keyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log

data class UserWordEntry(
    val word: String,
    val shortcut: String,
    val frequency: Int
)

/**
 * Learned words & shortcuts.
 *
 * v1.0.15: shared per-process instance + exception-safe calls. learnWord() no longer uses
 * SQLite UPSERT ("ON CONFLICT ... DO UPDATE"), which needs SQLite 3.24 and crashed the keyboard
 * on Android 7–10 every time a word was committed.
 */
class UserDictionaryStore private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "nox_user_dictionary.db",
    null,
    1
) {
    init {
        runCatching { setWriteAheadLoggingEnabled(true) }
    }

    companion object {
        private const val TAG = "NoxUserDict"

        @Volatile
        private var instance: UserDictionaryStore? = null

        fun get(context: Context): UserDictionaryStore =
            instance ?: synchronized(this) {
                instance ?: UserDictionaryStore(context.applicationContext).also { instance = it }
            }
    }

    private inline fun <T> safe(default: T, block: () -> T): T = try {
        block()
    } catch (t: Throwable) {
        com.nox.keyboard.diag.NoxCrashReporter.recordNonFatal("UserDictionaryStore", t)
        default
    }

    /** Shared instance — kept open for the process lifetime. */
    override fun close() = Unit

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        runCatching { db.execSQL("DROP TABLE IF EXISTS user_words") }
        onCreate(db)
    }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_words (
                word TEXT PRIMARY KEY,
                shortcut TEXT NOT NULL DEFAULT '',
                frequency INTEGER NOT NULL DEFAULT 1,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_user_words_shortcut ON user_words(shortcut)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized
    fun learnWord(word: String) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 48) return
        safe(Unit) {
            val db = writableDatabase
            val now = System.currentTimeMillis()
            // Works on every SQLite version (Android 7+): try UPDATE, INSERT if nothing changed.
            db.execSQL(
                "UPDATE user_words SET frequency = frequency + 1, updated_at = ? WHERE word = ?",
                arrayOf<Any>(now, clean)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO user_words(word, shortcut, frequency, updated_at) VALUES (?, '', 1, ?)",
                arrayOf<Any>(clean, now)
            )
        }
    }

    fun saveWord(word: String, shortcut: String = "") {
        val cleanWord = word.trim()
        val cleanShortcut = shortcut.trim().lowercase()
        if (cleanWord.isEmpty()) return
        val values = ContentValues().apply {
            put("word", cleanWord)
            put("shortcut", cleanShortcut)
            put("frequency", 10)
            put("updated_at", System.currentTimeMillis())
        }
        safe(Unit) {
            writableDatabase.insertWithOnConflict("user_words", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            Unit
        }
    }

    fun deleteWord(word: String) {
        safe(Unit) { writableDatabase.delete("user_words", "word = ?", arrayOf(word)); Unit }
    }

    fun clearAll() {
        safe(Unit) { writableDatabase.delete("user_words", null, null); Unit }
    }

    fun findShortcutExpansion(shortcut: String): String? {
        val clean = shortcut.trim().lowercase()
        if (clean.isEmpty()) return null
        return safe<String?>(null) {
            readableDatabase.rawQuery(
                "SELECT word FROM user_words WHERE shortcut = ? LIMIT 1",
                arrayOf(clean)
            ).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }
    }

    fun searchPrefix(prefix: String, limit: Int = 5): List<String> {
        val clean = prefix.trim()
        if (clean.isEmpty()) return emptyList()
        val results = mutableListOf<String>()
        safe(Unit) { readableDatabase.rawQuery(
            """
            SELECT word FROM user_words
            WHERE word LIKE ? OR shortcut LIKE ?
            ORDER BY frequency DESC, updated_at DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf("$clean%", "$clean%", limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                results.add(c.getString(0))
            }
        } }
        return results
    }

    fun getAllWords(limit: Int = 200): List<UserWordEntry> {
        val results = mutableListOf<UserWordEntry>()
        safe(Unit) { readableDatabase.rawQuery(
            "SELECT word, shortcut, frequency FROM user_words ORDER BY frequency DESC, updated_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                results.add(UserWordEntry(c.getString(0).orEmpty(), c.getString(1).orEmpty(), c.getInt(2)))
            }
        } }
        return results
    }
}
