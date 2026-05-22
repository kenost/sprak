package com.kenpat.sprak.data.storage

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.model.TranscriptStatus
import com.kenpat.sprak.data.storage.room.TranscriptSegmentEntity
import com.kenpat.sprak.data.storage.room.toEntity
import com.kenpat.sprak.data.storage.room.toModel
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomMappersTest {
    @Test
    fun finalTranscriptSegment_roundTripsThroughEntityMapping() {
        val segment = TranscriptSegment(
            id = "seg-1",
            speaker = SpeakerPresets.speaker1,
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

    @Test
    fun failedCustomSpeakerTranscriptSegment_roundTripsThroughEntityMapping() {
        val segment = TranscriptSegment(
            id = "seg-failed",
            speaker = SpeakerTag(
                id = "custom-guide",
                label = "Guide",
                role = SpeakerRole.CUSTOM
            ),
            sourceLanguage = AppLanguage.FINNISH,
            targetLanguage = AppLanguage.SWEDISH,
            sourceText = "Hei",
            translatedText = "Translation failed: network unavailable",
            status = TranscriptStatus.FAILED,
            timestampMillis = 123L,
            audioAvailable = false
        )

        val restored = segment.toEntity().toModel()

        assertEquals(segment, restored)
    }

    @Test
    fun legacyEnumLanguageNames_restoreFromExistingRoomRows() {
        val restored = TranscriptSegmentEntity(
            id = "seg-legacy-language",
            speakerId = "speaker_1",
            speakerLabel = "Speaker 1",
            speakerRole = SpeakerRole.SPEAKER_1.name,
            sourceLanguage = "FINNISH",
            targetLanguage = "SWEDISH",
            sourceText = "Hei",
            translatedText = "Hej",
            status = TranscriptStatus.FINAL.name,
            timestampMillis = 456L,
            audioAvailable = true
        ).toModel()

        assertEquals(AppLanguage.FINNISH, restored.sourceLanguage)
        assertEquals(AppLanguage.SWEDISH, restored.targetLanguage)
    }
}
