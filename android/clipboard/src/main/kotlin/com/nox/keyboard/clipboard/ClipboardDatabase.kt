package com.nox.keyboard.clipboard

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

enum class ClipboardCategory {
    ALL,
    PINNED,
    RECENT,
    LINKS,
    EMAILS,
    SNIPPETS,
}

@Entity(tableName = "clipboard_entries")
data class ClipboardEntryEntity(
    @PrimaryKey
    val id: String,
    val text: String,
    val title: String? = null,
    val category: String = ClipboardCategory.RECENT.name,
    val isPinned: Boolean = false,
    val isSnippet: Boolean = false,
    val createdAtEpochMs: Long,
    val lastUsedAtEpochMs: Long,
)

@Dao
interface ClipboardEntryDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, lastUsedAtEpochMs DESC LIMIT :limit")
    fun observeEntries(limit: Int): Flow<List<ClipboardEntryEntity>>

    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, lastUsedAtEpochMs DESC")
    suspend fun getAllEntries(): List<ClipboardEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ClipboardEntryEntity)

    @Query("UPDATE clipboard_entries SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE clipboard_entries SET lastUsedAtEpochMs = :timestampMs WHERE id = :id")
    suspend fun markUsed(id: String, timestampMs: Long)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM clipboard_entries WHERE isPinned = 0 AND isSnippet = 0")
    suspend fun clearUnpinnedHistory()

    @Query("DELETE FROM clipboard_entries WHERE isPinned = 0 AND isSnippet = 0 AND createdAtEpochMs < :cutoffEpochMs")
    suspend fun pruneOlderThan(cutoffEpochMs: Long)
}

@Database(
    entities = [ClipboardEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ClipboardDatabase : RoomDatabase() {
    abstract fun clipboardEntryDao(): ClipboardEntryDao

    companion object {
        const val DATABASE_NAME: String = "nox_clipboard.db"

        fun create(context: Context): ClipboardDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ClipboardDatabase::class.java,
                DATABASE_NAME,
            ).build()
    }
}
