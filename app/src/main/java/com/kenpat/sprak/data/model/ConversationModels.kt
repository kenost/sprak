package com.kenpat.sprak.data.model

import java.util.UUID

/**
 * Language descriptor used throughout the app.
 *
 * Kept as a data class for flexible catalog handling, but exposes enum-like
 * compatibility helpers so existing `name`/`valueOf` style code keeps working.
 */
data class AppLanguage(val code: String, val label: String, val legacyName: String) {
    val name: String get() = code

    companion object {
        private val catalog = listOf(
            AppLanguage("ar", "Arabic", "ARABIC"),
            AppLanguage("bg", "Bulgarian", "BULGARIAN"),
            AppLanguage("ca", "Catalan", "CATALAN"),
            AppLanguage("zh-Hans", "Chinese (Simplified)", "CHINESE_SIMPLIFIED"),
            AppLanguage("zh-Hant", "Chinese (Traditional)", "CHINESE_TRADITIONAL"),
            AppLanguage("cs", "Czech", "CZECH"),
            AppLanguage("da", "Danish", "DANISH"),
            AppLanguage("nl", "Dutch", "DUTCH"),
            AppLanguage("en", "English", "ENGLISH"),
            AppLanguage("et", "Estonian", "ESTONIAN"),
            AppLanguage("fi", "Finnish", "FINNISH"),
            AppLanguage("fr", "French", "FRENCH"),
            AppLanguage("de", "German", "GERMAN"),
            AppLanguage("el", "Greek", "GREEK"),
            AppLanguage("he", "Hebrew", "HEBREW"),
            AppLanguage("hi", "Hindi", "HINDI"),
            AppLanguage("hu", "Hungarian", "HUNGARIAN"),
            AppLanguage("id", "Indonesian", "INDONESIAN"),
            AppLanguage("it", "Italian", "ITALIAN"),
            AppLanguage("ja", "Japanese", "JAPANESE"),
            AppLanguage("ko", "Korean", "KOREAN"),
            AppLanguage("lv", "Latvian", "LATVIAN"),
            AppLanguage("lt", "Lithuanian", "LITHUANIAN"),
            AppLanguage("ms", "Malay", "MALAY"),
            AppLanguage("nb", "Norwegian Bokmål", "NORWEGIAN_BOKMAL"),
            AppLanguage("pl", "Polish", "POLISH"),
            AppLanguage("pt", "Portuguese", "PORTUGUESE"),
            AppLanguage("ro", "Romanian", "ROMANIAN"),
            AppLanguage("ru", "Russian", "RUSSIAN"),
            AppLanguage("sk", "Slovak", "SLOVAK"),
            AppLanguage("sl", "Slovenian", "SLOVENIAN"),
            AppLanguage("es", "Spanish", "SPANISH"),
            AppLanguage("sv", "Swedish", "SWEDISH"),
            AppLanguage("th", "Thai", "THAI"),
            AppLanguage("tr", "Turkish", "TURKISH"),
            AppLanguage("uk", "Ukrainian", "UKRAINIAN"),
            AppLanguage("vi", "Vietnamese", "VIETNAMESE")
        )
        val supported = catalog
        val defaults = listOf(
            supported.first { it.code == "th" },
            supported.first { it.code == "en" },
            supported.first { it.code == "fi" },
            supported.first { it.code == "sv" }
        )
        val THAI = supported.first { it.code == "th" }
        val ENGLISH = supported.first { it.code == "en" }
        val FINNISH = supported.first { it.code == "fi" }
        val SWEDISH = supported.first { it.code == "sv" }
        fun fromCode(code: String?): AppLanguage {
            val normalized = code?.trim() ?: return THAI
            return supported.firstOrNull {
                it.code.equals(normalized, ignoreCase = true) ||
                    it.legacyName.equals(normalized, ignoreCase = true)
            } ?: THAI
        }

        fun valueOf(name: String): AppLanguage = fromCode(name)
    }
}

enum class SpeakerRole { ME, SPEAKER_1, SPEAKER_2, CUSTOM;
    companion object {
        fun fromName(name: String?): SpeakerRole {
            val normalized = name?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(normalized, ignoreCase = true) }
                ?: when (normalized.uppercase()) {
                    "THAI_A" -> SPEAKER_1
                    "THAI_B" -> SPEAKER_2
                    else -> SPEAKER_1
                }
        }
    }
}
enum class SessionMode { LISTEN, SPEAK }
enum class TranscriptStatus { PARTIAL, PROCESSING, FINAL, FAILED }
enum class OutputMode { TEXT_ONLY, TEXT_AND_SPEECH }
enum class SpeakerEditorMode { CREATE, EDIT }

data class SpeakerTag(val id: String, val label: String, val role: SpeakerRole)

data class TranscriptSegment(
    val id: String,
    val speaker: SpeakerTag,
    val sourceLanguage: AppLanguage,
    val targetLanguage: AppLanguage,
    val sourceText: String,
    val translatedText: String,
    val status: TranscriptStatus,
    val timestampMillis: Long,
    val endedTimestampMillis: Long = timestampMillis,
    val audioAvailable: Boolean = false,
    val headingSpeakerLabel: String = speaker.label
) {
    val spansMultipleMinutes: Boolean
        get() = (endedTimestampMillis - timestampMillis) >= 60_000L
}

data class LiveTranscript(
    val speaker: SpeakerTag,
    val sessionMode: SessionMode,
    val sourceLanguage: AppLanguage,
    val targetLanguage: AppLanguage,
    val sourceText: String,
    val status: TranscriptStatus,
    val startedTimestampMillis: Long = System.currentTimeMillis(),
    val headingSpeakerLabel: String = speaker.label
)

data class SpeakerEditorState(
    val mode: SpeakerEditorMode,
    val speakerId: String? = null,
    val label: String = "",
    val isVisible: Boolean = false
)

data class LanguagePair(val source: AppLanguage, val target: AppLanguage)

data class ConversationUiState(
    val mode: SessionMode = SessionMode.LISTEN,
    val languagePair: LanguagePair = LanguagePair(AppLanguage.THAI, AppLanguage.ENGLISH),
    val availableSourceLanguages: List<AppLanguage> = AppLanguage.defaults,
    val availableTargetLanguages: List<AppLanguage> = AppLanguage.defaults,
    val enabledLanguages: List<AppLanguage> = AppLanguage.defaults,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val outputMode: OutputMode = OutputMode.TEXT_ONLY,
    val microphonePermissionGranted: Boolean = false,
    val azureConfigReady: Boolean = false,
    val activeSpeaker: SpeakerTag = SpeakerPresets.speaker1,
    val availableSpeakers: List<SpeakerTag> = SpeakerPresets.defaultRemoteSpeakers,
    val speakerLabelingEnabled: Boolean = false,
    val speakerEditor: SpeakerEditorState? = null,
    val liveTranscript: LiveTranscript? = null,
    val segments: List<TranscriptSegment> = emptyList(),
    val statusMessage: String = "Ready"
)

object SpeakerPresets {
    val me = SpeakerTag("me", "Me", SpeakerRole.ME)
    val speaker1 = SpeakerTag("speaker_1", "Spkr 1", SpeakerRole.SPEAKER_1)
    val speaker2 = SpeakerTag("speaker_2", "Spkr 2", SpeakerRole.SPEAKER_2)
    val defaultRemoteSpeakers = listOf(speaker1, speaker2)

    fun createCustom(label: String): SpeakerTag = SpeakerTag(
        id = "custom-${UUID.randomUUID()}",
        label = label,
        role = SpeakerRole.CUSTOM
    )
}
