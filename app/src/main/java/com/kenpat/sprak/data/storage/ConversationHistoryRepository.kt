package com.kenpat.sprak.data.storage

import com.kenpat.sprak.data.model.TranscriptSegment

interface ConversationHistoryRepository {
    suspend fun loadHistory(): List<TranscriptSegment>
    suspend fun append(segment: TranscriptSegment)
    suspend fun replaceAll(segments: List<TranscriptSegment>)
}

class InMemoryConversationHistoryRepository(
    initialSegments: List<TranscriptSegment> = emptyList()
) : ConversationHistoryRepository {
    private val segments = initialSegments.toMutableList()

    override suspend fun loadHistory(): List<TranscriptSegment> = segments.toList()

    override suspend fun append(segment: TranscriptSegment) {
        segments += segment
    }

    override suspend fun replaceAll(segments: List<TranscriptSegment>) {
        this.segments.clear()
        this.segments += segments
    }
}
