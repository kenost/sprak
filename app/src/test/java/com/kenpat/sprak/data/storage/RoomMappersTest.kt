package com.kenpat.sprak.data.storage

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.model.TranscriptStatus
import com.kenpat.sprak.data.storage.room.toEntity
import com.kenpat.sprak.data.storage.room.toModel
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomMappersTest {
    @Test
    fun transcriptSegment_roundTripsThroughEntityMapping() {
        val segment = TranscriptSegment(
            id = "seg-1",
            speaker = SpeakerPresets.thaiA,
            sourceLanguage = AppLanguage.THAI,
            targetLanguage = AppLanguage.ENGLISH,
            sourceText = "สวัสดี",
            translatedText = "Hello",
            status = TranscriptStatus.FINAL,
            timestampMillis = 42L,
            audioAvailable = true
        )

        val restored = segment.toEntity().toModel()

        assertEquals(segment, restored)
    }
}
