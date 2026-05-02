package com.kenpat.sprak.data.storage.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TranscriptSegmentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SprakDatabase : RoomDatabase() {
    abstract fun transcriptSegmentDao(): TranscriptSegmentDao

    companion object {
        @Volatile
        private var instance: SprakDatabase? = null

        fun getInstance(context: Context): SprakDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SprakDatabase::class.java,
                    "sprak.db"
                ).build().also { instance = it }
            }
        }
    }
}
