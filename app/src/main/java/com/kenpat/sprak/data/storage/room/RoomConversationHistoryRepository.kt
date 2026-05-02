package com.kenpat.sprak.data.storage.room

import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.storage.ConversationHistoryRepository

class RoomConversationHistoryRepository(
    private val transcriptSegmentDao: TranscriptSegmentDao
) : ConversationHistoryRepository {
    override suspend fun loadHistory(): List<TranscriptSegment> {
        return transcriptSegmentDao.getAll().map { it.toModel() }
    }

    override suspend fun append(segment: TranscriptSegment) {
        transcriptSegmentDao.insert(segment.toEntity())
    }

    override suspend fun replaceAll(segments: List<TranscriptSegment>) {
        transcriptSegmentDao.clear()
        transcriptSegmentDao.insertAll(segments.map { it.toEntity() })
    }
}
