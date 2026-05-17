package com.kenpat.sprak.data.storage.room

import com.kenpat.sprak.data.model.TranscriptArchive
import com.kenpat.sprak.data.storage.TranscriptArchiveRepository

class RoomTranscriptArchiveRepository(
    private val dao: TranscriptArchiveDao
) : TranscriptArchiveRepository {
    override suspend fun loadArchives(): List<TranscriptArchive> = dao.getAll().map { it.toModel() }

    override suspend fun saveArchive(archive: TranscriptArchive) {
        dao.insert(archive.toEntity())
    }

    override suspend fun deleteArchive(id: String) {
        dao.deleteById(id)
    }
}
