package com.kenpat.sprak.data.storage

import com.kenpat.sprak.data.model.TranscriptArchive

interface TranscriptArchiveRepository {
    suspend fun loadArchives(): List<TranscriptArchive>
    suspend fun saveArchive(archive: TranscriptArchive)
    suspend fun deleteArchive(id: String)
}
