package com.kenpat.sprak.data.storage.room

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.model.TranscriptStatus

fun TranscriptSegment.toEntity(): TranscriptSegmentEntity {
    return TranscriptSegmentEntity(
        id = id,
        speakerId = speaker.id,
        speakerLabel = speaker.label,
        speakerRole = speaker.role.name,
        sourceLanguage = sourceLanguage.name,
        targetLanguage = targetLanguage.name,
        sourceText = sourceText,
        translatedText = translatedText,
        status = status.name,
        timestampMillis = timestampMillis,
        audioAvailable = audioAvailable
    )
}

fun TranscriptSegmentEntity.toModel(): TranscriptSegment {
    return TranscriptSegment(
        id = id,
        speaker = SpeakerTag(
            id = speakerId,
            label = speakerLabel,
            role = when (speakerRole) {
                "THAI_A" -> SpeakerRole.SPEAKER_1
                "THAI_B" -> SpeakerRole.SPEAKER_2
                else -> SpeakerRole.valueOf(speakerRole)
            }
        ),
        sourceLanguage = AppLanguage.valueOf(sourceLanguage),
        targetLanguage = AppLanguage.valueOf(targetLanguage),
        sourceText = sourceText,
        translatedText = translatedText,
        status = TranscriptStatus.valueOf(status),
        timestampMillis = timestampMillis,
        audioAvailable = audioAvailable
    )
}
