package com.kenpat.sprak.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.config.AzureConfigRepository
import com.kenpat.sprak.data.config.BuildConfigAzureConfigRepository
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SpeakerPresets
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "sprak_settings")

/** Encodes and decodes enabled language lists for persistence. */
object LanguageListCodec {
    fun encode(languages: List<AppLanguage>): String = languages.joinToString(",") { it.code }

    fun decode(encoded: String?): List<AppLanguage> {
        if (encoded.isNullOrBlank()) return AppLanguage.defaults
        return encoded.split(',')
            .map { AppLanguage.fromCode(it) }
            .distinctBy { it.code }
            .ifEmpty { AppLanguage.defaults }
    }
}

/**
 * DataStore-backed settings store used on device so app preferences survive restarts.
 */
class DataStoreSettingsPersistence(
    private val dataStore: DataStore<Preferences>,
    private val defaultsRepository: AzureConfigRepository = BuildConfigAzureConfigRepository()
) : SettingsPersistence {
    /** Loads the persisted settings snapshot from DataStore. */
    override fun load(): PersistedSettings = runBlocking {
        dataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { prefs ->
                PersistedSettings(
                    azureConfig = AzureConfig(
                        speechKey = prefs[Keys.speechKey].orEmpty(),
                        speechRegion = prefs[Keys.speechRegion].orEmpty(),
                        translatorKey = prefs[Keys.translatorKey].orEmpty(),
                        translatorRegion = prefs[Keys.translatorRegion].orEmpty()
                    ).withFallbacks(defaultsRepository.load()),
                    microphonePermissionGranted = prefs[Keys.microphonePermissionGranted] ?: false,
                    preferredOutputMode = prefs[Keys.preferredOutputMode]
                        ?.let(OutputMode::valueOf)
                        ?: OutputMode.TEXT_ONLY,
                    languagePair = LanguagePair(
                        source = AppLanguage.fromCode(prefs[Keys.sourceLanguage]),
                        target = AppLanguage.fromCode(prefs[Keys.targetLanguage])
                    ),
                    enabledLanguages = LanguageListCodec.decode(prefs[Keys.enabledLanguages]),
                    speakers = SpeakerListCodec.decode(prefs[Keys.speakers]),
                    activeSpeakerId = prefs[Keys.activeSpeakerId] ?: SpeakerPresets.speaker1.id,
                    speakerLabelingEnabled = prefs[Keys.speakerLabelingEnabled] ?: false,
                    transcriptionFontScale = prefs[Keys.transcriptionFontScale] ?: 1f,
                    developerOptionsEnabled = prefs[Keys.developerOptionsEnabled] ?: false
                )
            }
            .first()
    }

    /** Writes the full settings snapshot back to DataStore. */
    override fun save(settings: PersistedSettings) {
        runBlocking {
            dataStore.edit { prefs ->
                prefs[Keys.speechKey] = settings.azureConfig.speechKey
                prefs[Keys.speechRegion] = settings.azureConfig.speechRegion
                prefs[Keys.translatorKey] = settings.azureConfig.translatorKey
                prefs[Keys.translatorRegion] = settings.azureConfig.translatorRegion
                prefs[Keys.microphonePermissionGranted] = settings.microphonePermissionGranted
                prefs[Keys.preferredOutputMode] = settings.preferredOutputMode.name
                prefs[Keys.sourceLanguage] = settings.languagePair.source.code
                prefs[Keys.targetLanguage] = settings.languagePair.target.code
                prefs[Keys.enabledLanguages] = LanguageListCodec.encode(settings.enabledLanguages)
                prefs[Keys.speakers] = SpeakerListCodec.encode(settings.speakers)
                prefs[Keys.activeSpeakerId] = settings.activeSpeakerId
                prefs[Keys.speakerLabelingEnabled] = settings.speakerLabelingEnabled
                prefs[Keys.transcriptionFontScale] = settings.transcriptionFontScale
                prefs[Keys.developerOptionsEnabled] = settings.developerOptionsEnabled
            }
        }
    }

    private object Keys {
        val speechKey = stringPreferencesKey("speech_key")
        val speechRegion = stringPreferencesKey("speech_region")
        val translatorKey = stringPreferencesKey("translator_key")
        val translatorRegion = stringPreferencesKey("translator_region")
        val microphonePermissionGranted = booleanPreferencesKey("microphone_permission_granted")
        val preferredOutputMode = stringPreferencesKey("preferred_output_mode")
        val sourceLanguage = stringPreferencesKey("source_language")
        val targetLanguage = stringPreferencesKey("target_language")
        val enabledLanguages = stringPreferencesKey("enabled_languages")
        val speakers = stringPreferencesKey("speakers")
        val activeSpeakerId = stringPreferencesKey("active_speaker_id")
        val speakerLabelingEnabled = booleanPreferencesKey("speaker_labeling_enabled")
        val transcriptionFontScale = floatPreferencesKey("transcription_font_scale")
        val developerOptionsEnabled = booleanPreferencesKey("developer_options_enabled")
    }

    companion object {
        fun fromContext(context: Context): DataStoreSettingsPersistence {
            return DataStoreSettingsPersistence(context.settingsDataStore)
        }
    }
}
