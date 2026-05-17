package com.kenpat.sprak.data.model

import java.util.UUID

/** Supported UI and speech languages. */
enum class AppLanguage(val label: String) {
    THAI("Thai"),
    ENGLISH("English"),
    FINNISH("Finnish"),
    SWEDISH("Swedish")
}

/** Speaker categories used to seed the default speaker list. */
enum class SpeakerRole { ME, THAI_A, THAI_B, CUSTOM }

/** Distinguishes live listening from push-to-talk capture. */
enum class SessionMode { LISTEN, SPEAK }

/** Progress state for a transcript segment. */
enum class TranscriptStatus { PARTIAL, PROCESSING, FINAL, FAILED }

/** Controls whether translated results are spoken aloud. */
enum class OutputMode { TEXT_ONLY, TEXT_AND_SPEECH }

/** Indicates whether the speaker editor is creating or editing a speaker. */
enum class SpeakerEditorMode { CREATE, EDIT }

/** Identifies a speaker chip shown in the conversation screen. */
data class SpeakerTag(
    val id: String,
    val label: String,
    val role: SpeakerRole
)

/** A finalized transcript row with source text, translation, and metadata. */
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

/** In-progress transcript shown while capture is still running. */
data class LiveTranscript(
    val speaker: SpeakerTag,
    val sessionMode: SessionMode,
    val sourceLanguage: AppLanguage,
    val targetLanguage: AppLanguage,
    val sourceText: String,
    val status: TranscriptStatus
)

/** UI state for the add/edit speaker dialog. */
data class SpeakerEditorState(
    val mode: SpeakerEditorMode,
    val speakerId: String? = null,
    val label: String = "",
    val isVisible: Boolean = false
)

/** Source and target language pair used for conversation turns. */
data class LanguagePair(
    val source: AppLanguage,
    val target: AppLanguage
)

/** Complete UI state for the conversation screen. */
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

/** Built-in speaker presets and helpers for custom speaker creation. */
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
