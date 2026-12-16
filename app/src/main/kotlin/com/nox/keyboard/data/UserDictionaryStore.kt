package com.nox.keyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class UserWordEntry(
    val word: String,
    val shortcut: String,
    val frequency: Int
)

class UserDictionaryStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "nox_user_dictionary.db",
    null,
    1
) {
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

    fun learnWord(word: String) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 48) return
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.execSQL(
            """
            INSERT INTO user_words(word, shortcut, frequency, updated_at)
            VALUES (?, '', 1, ?)
            ON CONFLICT(word) DO UPDATE SET
                frequency = frequency + 1,
                updated_at = excluded.updated_at
            """.trimIndent(),
            arrayOf(clean, now)
        )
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
        writableDatabase.insertWithOnConflict("user_words", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteWord(word: String) {
        writableDatabase.delete("user_words", "word = ?", arrayOf(word))
    }

    fun clearAll() {
        writableDatabase.delete("user_words", null, null)
    }

    fun findShortcutExpansion(shortcut: String): String? {
        val clean = shortcut.trim().lowercase()
        if (clean.isEmpty()) return null
        readableDatabase.rawQuery(
            "SELECT word FROM user_words WHERE shortcut = ? LIMIT 1",
            arrayOf(clean)
        ).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun searchPrefix(prefix: String, limit: Int = 5): List<String> {
        val clean = prefix.trim()
        if (clean.isEmpty()) return emptyList()
        val results = mutableListOf<String>()
        readableDatabase.rawQuery(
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
        }
        return results
    }

    fun getAllWords(limit: Int = 200): List<UserWordEntry> {
        val results = mutableListOf<UserWordEntry>()
        readableDatabase.rawQuery(
            "SELECT word, shortcut, frequency FROM user_words ORDER BY frequency DESC, updated_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                results.add(UserWordEntry(c.getString(0), c.getString(1), c.getInt(2)))
            }
        }
        return results
    }
}
