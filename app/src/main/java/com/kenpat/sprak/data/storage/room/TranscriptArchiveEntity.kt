package com.kenpat.sprak.data.storage.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transcript_archives")
data class TranscriptArchiveEntity(
    @PrimaryKey val id: String,
    val name: String,
    val archivedAtMillis: Long,
    val sourceLanguage: String,
    val targetLanguage: String,
    val jsonPayload: String
)
