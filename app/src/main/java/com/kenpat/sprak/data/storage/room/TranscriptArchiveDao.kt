package com.kenpat.sprak.data.storage.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TranscriptArchiveDao {
    @Query("SELECT * FROM transcript_archives ORDER BY archivedAtMillis DESC")
    suspend fun getAll(): List<TranscriptArchiveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(archive: TranscriptArchiveEntity)

    @Query("DELETE FROM transcript_archives WHERE id = :id")
    suspend fun deleteById(id: String)
}
