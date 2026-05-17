package com.kenpat.sprak.data.storage.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TranscriptSegmentEntity::class, TranscriptArchiveEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SprakDatabase : RoomDatabase() {
    abstract fun transcriptSegmentDao(): TranscriptSegmentDao
    abstract fun transcriptArchiveDao(): TranscriptArchiveDao

    companion object {
        @Volatile
        private var instance: SprakDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transcript_archives (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        archivedAtMillis INTEGER NOT NULL,
                        sourceLanguage TEXT NOT NULL,
                        targetLanguage TEXT NOT NULL,
                        jsonPayload TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SprakDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SprakDatabase::class.java,
                    "sprak.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
