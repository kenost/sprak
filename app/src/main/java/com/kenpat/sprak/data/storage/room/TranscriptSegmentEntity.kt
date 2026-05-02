package com.kenpat.sprak.data.storage.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transcript_segments")
data class TranscriptSegmentEntity(
    @PrimaryKey val id: String,
    val speakerId: String,
    val speakerLabel: String,
    val speakerRole: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val sourceText: String,
    val translatedText: String,
    val status: String,
    val timestampMillis: Long,
    val audioAvailable: Boolean
)
