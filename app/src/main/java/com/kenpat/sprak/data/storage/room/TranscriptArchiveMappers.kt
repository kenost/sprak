package com.kenpat.sprak.data.storage.room

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptArchive
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.model.TranscriptStatus

private const val FIELD_SEPARATOR = "\u001F"
private const val RECORD_SEPARATOR = "\u001E"

fun TranscriptArchive.toEntity(): TranscriptArchiveEntity {
    return TranscriptArchiveEntity(
        id = id,
        name = name,
        archivedAtMillis = archivedAtMillis,
        sourceLanguage = languagePair.source.name,
        targetLanguage = languagePair.target.name,
        jsonPayload = encodeSegments(segments)
    )
}

fun TranscriptArchiveEntity.toModel(): TranscriptArchive {
    return TranscriptArchive(
        id = id,
        name = name,
        archivedAtMillis = archivedAtMillis,
        languagePair = LanguagePair(
            source = AppLanguage.valueOf(sourceLanguage),
            target = AppLanguage.valueOf(targetLanguage)
        ),
        segments = decodeSegments(jsonPayload)
    )
}

private fun encodeSegments(segments: List<TranscriptSegment>): String {
    return segments.joinToString(RECORD_SEPARATOR) { segment ->
        listOf(
            segment.id,
            segment.speaker.id,
            segment.speaker.label,
            segment.speaker.role.name,
            segment.sourceLanguage.name,
            segment.targetLanguage.name,
            segment.sourceText,
            segment.translatedText,
            segment.status.name,
            segment.timestampMillis.toString(),
            segment.endedTimestampMillis.toString(),
            segment.audioAvailable.toString()
        ).joinToString(FIELD_SEPARATOR) { field -> field.escapeArchiveField() }
    }
}

private fun decodeSegments(payload: String): List<TranscriptSegment> {
    if (payload.isBlank()) return emptyList()
    return payload.split(RECORD_SEPARATOR)
        .filter { it.isNotBlank() }
        .mapNotNull { record ->
            val fields = record.split(FIELD_SEPARATOR)
            if (fields.size != 12) return@mapNotNull null
            runCatching {
                TranscriptSegment(
                    id = fields[0].unescapeArchiveField(),
                    speaker = SpeakerTag(
                        id = fields[1].unescapeArchiveField(),
                        label = fields[2].unescapeArchiveField(),
                        role = when (fields[3].unescapeArchiveField()) {
                            "THAI_A" -> SpeakerRole.SPEAKER_1
                            "THAI_B" -> SpeakerRole.SPEAKER_2
                            else -> SpeakerRole.valueOf(fields[3].unescapeArchiveField())
                        }
                    ),
                    sourceLanguage = AppLanguage.valueOf(fields[4].unescapeArchiveField()),
                    targetLanguage = AppLanguage.valueOf(fields[5].unescapeArchiveField()),
                    sourceText = fields[6].unescapeArchiveField(),
                    translatedText = fields[7].unescapeArchiveField(),
                    status = TranscriptStatus.valueOf(fields[8].unescapeArchiveField()),
                    timestampMillis = fields[9].unescapeArchiveField().toLong(),
                    endedTimestampMillis = fields[10].unescapeArchiveField().toLong(),
                    audioAvailable = fields[11].unescapeArchiveField().toBoolean()
                )
            }.getOrNull()
        }
}

private fun String.escapeArchiveField(): String {
    return replace("\\", "\\\\")
        .replace(FIELD_SEPARATOR, "\\u001F")
        .replace(RECORD_SEPARATOR, "\\u001E")
}

private fun String.unescapeArchiveField(): String {
    val restored = StringBuilder(length)
    var index = 0
    while (index < length) {
        if (this[index] == '\\' && index + 1 < length) {
            when {
                this[index + 1] == '\\' -> {
                    restored.append('\\')
                    index += 2
                }
                startsWith("\\u001E", startIndex = index) -> {
                    restored.append(RECORD_SEPARATOR)
                    index += 6
                }
                startsWith("\\u001F", startIndex = index) -> {
                    restored.append(FIELD_SEPARATOR)
                    index += 6
                }
                else -> {
                    restored.append(this[index])
                    index += 1
                }
            }
        } else {
            restored.append(this[index])
            index += 1
        }
    }
    return restored.toString()
}
