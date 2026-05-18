package com.kenpat.sprak.data.storage

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptArchive
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.model.TranscriptStatus
import com.kenpat.sprak.data.storage.room.toEntity
import com.kenpat.sprak.data.storage.room.toModel
import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptArchiveMappersTest {
    @Test
    fun archiveWithEscapedCharacters_roundTripsThroughEntityMapping() {
        val archive = TranscriptArchive(
            id = "archive-1",
            name = "Lunch conversation",
            archivedAtMillis = 987L,
            languagePair = LanguagePair(
                source = AppLanguage.THAI,
                target = AppLanguage.SWEDISH
            ),
            segments = listOf(
                TranscriptSegment(
                    id = "seg-1",
                    speaker = SpeakerTag(
                        id = "custom-1",
                        label = "Guide\\u001FName",
                        role = SpeakerRole.CUSTOM
                    ),
                    sourceLanguage = AppLanguage.THAI,
                    targetLanguage = AppLanguage.SWEDISH,
                    sourceText = "literal \\u001F text and separator \u001F inside",
                    translatedText = "row separator \u001E plus slash \\",
                    status = TranscriptStatus.FINAL,
                    timestampMillis = 123L,
                    audioAvailable = true
                )
            )
        )

        val restored = archive.toEntity().toModel()

        assertEquals(archive, restored)
    }
}
