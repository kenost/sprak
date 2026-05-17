package com.kenpat.sprak.data.model

/**
 * A persisted transcript archive containing the captured conversation turns.
 */
data class TranscriptArchive(
    val id: String,
    val name: String,
    val archivedAtMillis: Long,
    val languagePair: LanguagePair,
    val segments: List<TranscriptSegment>
)
