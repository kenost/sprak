package com.kenpat.sprak.data.model

import java.util.UUID

enum class AppLanguage(val label: String) {
    THAI("Thai"),
    ENGLISH("English"),
    FINNISH("Finnish"),
    SWEDISH("Swedish")
}

enum class SpeakerRole { ME, THAI_A, THAI_B, CUSTOM }

enum class SessionMode { LISTEN, SPEAK }

enum class TranscriptStatus { PARTIAL, PROCESSING, FINAL, FAILED }

enum class OutputMode { TEXT_ONLY, TEXT_AND_SPEECH }

enum class SpeakerEditorMode { CREATE, EDIT }

data class SpeakerTag(
    val id: String,
    val label: String,
    val role: SpeakerRole
)

data class TranscriptSegment(
    val id: String,
    val speaker: SpeakerTag,
    val sourceLanguage: AppLanguage,
    val targetLanguage: AppLanguage,
    val sourceText: String,
    val translatedText: String,
    val status: TranscriptStatus,
    val timestampMillis: Long,
    val audioAvailable: Boolean = false
)

data class LiveTranscript(
    val speaker: SpeakerTag,
    val sessionMode: SessionMode,
    val sourceLanguage: AppLanguage,
    val targetLanguage: AppLanguage,
    val sourceText: String,
    val status: TranscriptStatus
)

data class SpeakerEditorState(
    val mode: SpeakerEditorMode,
    val speakerId: String? = null,
    val label: String = "",
    val isVisible: Boolean = false
)

data class LanguagePair(
    val source: AppLanguage,
    val target: AppLanguage
)

data class ConversationUiState(
    val mode: SessionMode = SessionMode.LISTEN,
    val languagePair: LanguagePair = LanguagePair(AppLanguage.THAI, AppLanguage.ENGLISH),
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val outputMode: OutputMode = OutputMode.TEXT_ONLY,
    val microphonePermissionGranted: Boolean = false,
    val azureConfigReady: Boolean = false,
    val activeSpeaker: SpeakerTag = SpeakerPresets.thaiA,
    val availableSpeakers: List<SpeakerTag> = SpeakerPresets.defaultRemoteSpeakers,
    val speakerEditor: SpeakerEditorState? = null,
    val liveTranscript: LiveTranscript? = null,
    val segments: List<TranscriptSegment> = emptyList(),
    val statusMessage: String = "Ready"
)

object SpeakerPresets {
    val me = SpeakerTag("me", "Me", SpeakerRole.ME)
    val thaiA = SpeakerTag("thai_a", "Thai A", SpeakerRole.THAI_A)
    val thaiB = SpeakerTag("thai_b", "Thai B", SpeakerRole.THAI_B)
    val defaultRemoteSpeakers = listOf(thaiA, thaiB)

    fun createCustom(label: String): SpeakerTag = SpeakerTag(
        id = "custom-${UUID.randomUUID()}",
        label = label,
        role = SpeakerRole.CUSTOM
    )
}
