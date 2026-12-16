package com.nox.keyboard.core.storage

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

/**
 * Foundation metadata table verifying Room schema setup.
 * Feature tables (user dictionary, clipboard items, language metadata) will be added in subsequent patches.
 */
@Entity(tableName = "nox_schema_metadata")
data class SchemaMetadataEntity(
    @PrimaryKey
    val key: String,
    val value: String,
    val updatedAtEpochMs: Long,
)

@Dao
interface SchemaMetadataDao {
    @Query("SELECT * FROM nox_schema_metadata WHERE key = :key LIMIT 1")
    suspend fun findByKey(key: String): SchemaMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SchemaMetadataEntity)
}

@Database(
    entities = [SchemaMetadataEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NoxDatabase : RoomDatabase() {
    abstract fun schemaMetadataDao(): SchemaMetadataDao

    companion object {
        const val DATABASE_NAME: String = "nox_keyboard.db"

        fun create(context: Context): NoxDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                NoxDatabase::class.java,
                DATABASE_NAME,
            ).build()
    }
}
