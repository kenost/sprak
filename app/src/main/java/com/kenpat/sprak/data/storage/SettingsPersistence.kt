package com.kenpat.sprak.data.storage

import android.content.Context
import android.content.SharedPreferences
import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.config.AzureConfigRepository
import com.kenpat.sprak.data.config.BuildConfigAzureConfigRepository
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import java.util.Base64

/**
 * Serialized settings snapshot shared by the app's persistence backends.
 */
data class PersistedSettings(
    val azureConfig: AzureConfig = AzureConfig(),
    val microphonePermissionGranted: Boolean = false,
    val preferredOutputMode: OutputMode = OutputMode.TEXT_ONLY,
    val languagePair: LanguagePair = LanguagePair(AppLanguage.THAI, AppLanguage.ENGLISH),
    val enabledLanguages: List<AppLanguage> = AppLanguage.defaults,
    val speakers: List<SpeakerTag> = SpeakerPresets.defaultRemoteSpeakers,
    val activeSpeakerId: String = SpeakerPresets.speaker1.id,
    val speakerLabelingEnabled: Boolean = false,
    val transcriptionFontScale: Float = 1f,
    val developerOptionsEnabled: Boolean = false
)

/**
 * Abstraction for loading and storing the app's persisted settings.
 */
interface SettingsPersistence {
    fun load(): PersistedSettings
    fun save(settings: PersistedSettings)
}

/** Lightweight in-memory settings store used for tests and previews. */
class InMemorySettingsPersistence(
    initial: PersistedSettings = PersistedSettings()
) : SettingsPersistence {
    private var current: PersistedSettings = initial

    override fun load(): PersistedSettings = current

    override fun save(settings: PersistedSettings) {
        current = settings
    }
}

/** SharedPreferences-backed settings store for older Android persistence paths. */
class AndroidSettingsPersistence(
    context: Context,
    private val defaultsRepository: AzureConfigRepository = BuildConfigAzureConfigRepository()
) : SettingsPersistence {
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override fun load(): PersistedSettings {
        val persistedConfig = AzureConfig(
            speechKey = sharedPreferences.getString(KEY_SPEECH_KEY, "").orEmpty(),
            speechRegion = sharedPreferences.getString(KEY_SPEECH_REGION, "").orEmpty(),
            translatorKey = sharedPreferences.getString(KEY_TRANSLATOR_KEY, "").orEmpty(),
            translatorRegion = sharedPreferences.getString(KEY_TRANSLATOR_REGION, "").orEmpty()
        )

        return PersistedSettings(
            azureConfig = persistedConfig.withFallbacks(defaultsRepository.load()),
            microphonePermissionGranted = sharedPreferences.getBoolean(KEY_MIC_PERMISSION, false),
            preferredOutputMode = sharedPreferences.getString(KEY_PREFERRED_OUTPUT_MODE, OutputMode.TEXT_ONLY.name)
                ?.let(OutputMode::valueOf)
                ?: OutputMode.TEXT_ONLY,
            languagePair = LanguagePair(
                source = AppLanguage.fromCode(sharedPreferences.getString(KEY_SOURCE_LANGUAGE, AppLanguage.THAI.code)),
                target = AppLanguage.fromCode(sharedPreferences.getString(KEY_TARGET_LANGUAGE, AppLanguage.ENGLISH.code))
            ),
            enabledLanguages = LanguageListCodec.decode(
                sharedPreferences.getString(KEY_ENABLED_LANGUAGES, null)
            ),
            speakers = SpeakerListCodec.decode(
                sharedPreferences.getString(KEY_SPEAKERS, null)
            ),
            activeSpeakerId = sharedPreferences.getString(KEY_ACTIVE_SPEAKER_ID, SpeakerPresets.speaker1.id)
                ?: SpeakerPresets.speaker1.id,
            speakerLabelingEnabled = sharedPreferences.getBoolean(KEY_SPEAKER_LABELING_ENABLED, false),
            transcriptionFontScale = sharedPreferences.getFloat(KEY_TRANSCRIPTION_FONT_SCALE, 1f).coerceIn(0.85f, 1.5f),
            developerOptionsEnabled = sharedPreferences.getBoolean(KEY_DEVELOPER_OPTIONS_ENABLED, false)
        )
    }

    override fun save(settings: PersistedSettings) {
        val normalizedSpeakers = settings.speakers.map { speaker ->
            if (speaker.id == settings.activeSpeakerId) speaker.copy(label = speaker.label) else speaker
        }
        sharedPreferences.edit()
            .putString(KEY_SPEECH_KEY, settings.azureConfig.speechKey)
            .putString(KEY_SPEECH_REGION, settings.azureConfig.speechRegion)
            .putString(KEY_TRANSLATOR_KEY, settings.azureConfig.translatorKey)
            .putString(KEY_TRANSLATOR_REGION, settings.azureConfig.translatorRegion)
            .putBoolean(KEY_MIC_PERMISSION, settings.microphonePermissionGranted)
            .putString(KEY_PREFERRED_OUTPUT_MODE, settings.preferredOutputMode.name)
            .putString(KEY_SOURCE_LANGUAGE, settings.languagePair.source.code)
            .putString(KEY_TARGET_LANGUAGE, settings.languagePair.target.code)
            .putString(KEY_ENABLED_LANGUAGES, LanguageListCodec.encode(settings.enabledLanguages))
            .putString(KEY_SPEAKERS, SpeakerListCodec.encode(normalizedSpeakers))
            .putString(KEY_ACTIVE_SPEAKER_ID, settings.activeSpeakerId)
            .putBoolean(KEY_SPEAKER_LABELING_ENABLED, settings.speakerLabelingEnabled)
            .putFloat(KEY_TRANSCRIPTION_FONT_SCALE, settings.transcriptionFontScale.coerceIn(0.85f, 1.5f))
            .putBoolean(KEY_DEVELOPER_OPTIONS_ENABLED, settings.developerOptionsEnabled)
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "sprak.settings"
        const val KEY_SPEECH_KEY = "azure.speechKey"
        const val KEY_SPEECH_REGION = "azure.speechRegion"
        const val KEY_TRANSLATOR_KEY = "azure.translatorKey"
        const val KEY_TRANSLATOR_REGION = "azure.translatorRegion"
        const val KEY_MIC_PERMISSION = "permissions.microphone"
        const val KEY_PREFERRED_OUTPUT_MODE = "conversation.outputMode"
        const val KEY_SOURCE_LANGUAGE = "conversation.sourceLanguage"
        const val KEY_TARGET_LANGUAGE = "conversation.targetLanguage"
        const val KEY_ENABLED_LANGUAGES = "conversation.enabledLanguages"
        const val KEY_SPEAKERS = "conversation.speakers"
        const val KEY_ACTIVE_SPEAKER_ID = "conversation.activeSpeakerId"
        const val KEY_SPEAKER_LABELING_ENABLED = "conversation.speakerLabelingEnabled"
        const val KEY_TRANSCRIPTION_FONT_SCALE = "ui.transcriptionFontScale"
        const val KEY_DEVELOPER_OPTIONS_ENABLED = "ui.developerOptionsEnabled"
    }
}

/** Encodes and decodes speaker lists for persistence. */
object SpeakerListCodec {
    fun encode(speakers: List<SpeakerTag>): String {
        return speakers.joinToString("\n") { speaker ->
            listOf(speaker.id, speaker.label, speaker.role.name).joinToString("\t") { field ->
                Base64.getUrlEncoder().withoutPadding().encodeToString(field.toByteArray(Charsets.UTF_8))
            }
        }
    }

    fun decode(encoded: String?): List<SpeakerTag> {
        if (encoded.isNullOrBlank()) return SpeakerPresets.defaultRemoteSpeakers

        val speakers = encoded.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("\t")
                if (parts.size != 3) return@mapNotNull null
                runCatching {
                    SpeakerTag(
                        id = parts[0].decodeBase64Field(),
                        label = parts[1].decodeBase64Field(),
                        role = SpeakerRole.fromName(parts[2].decodeBase64Field())
                    )
                }.getOrNull()
            }
            .toList()

        return speakers.ifEmpty { SpeakerPresets.defaultRemoteSpeakers }
    }

    private fun String.decodeBase64Field(): String {
        return String(Base64.getUrlDecoder().decode(this), Charsets.UTF_8)
    }
}
