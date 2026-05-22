package com.kenpat.sprak.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.storage.InMemorySettingsPersistence
import com.kenpat.sprak.data.storage.PersistedSettings
import com.kenpat.sprak.data.storage.SettingsPersistence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State exposed to the settings screen. */
data class SettingsUiState(
    val azureConfig: AzureConfig = AzureConfig(),
    val isAzureConfigured: Boolean = false,
    val missingAzureFields: List<String> = AzureConfig().missingFields(),
    val microphonePermissionGranted: Boolean = false,
    val languagePair: LanguagePair = LanguagePair(AppLanguage.THAI, AppLanguage.ENGLISH),
    val enabledLanguages: Set<AppLanguage> = AppLanguage.defaults.toSet(),
    val availableLanguages: List<AppLanguage> = AppLanguage.supported,
    val speakerLabelingEnabled: Boolean = false,
    val transcriptionFontScale: Float = 1f,
    val developerOptionsEnabled: Boolean = false,
    val saveStatusMessage: String = ""
)

/**
 * Coordinates persisted settings for Azure configuration, permissions, and
 * developer options.
 */
class SettingsViewModel(
    private val persistence: SettingsPersistence = InMemorySettingsPersistence()
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** Loads the persisted settings into the screen state. */
    init {
        viewModelScope.launch {
            runCatching {
                _uiState.value = persistence.load().toUiState()
            }.onFailure { error ->
                Log.e("SprakSettingsVM", "settings load failed", error)
                _uiState.value = _uiState.value.copy(saveStatusMessage = "Settings load failed")
            }
        }
    }

    /** Persists microphone permission changes. */
    fun setMicrophonePermission(granted: Boolean) {
        val next = _uiState.value.copy(
            microphonePermissionGranted = granted,
            saveStatusMessage = ""
        )
        _uiState.value = next
        viewModelScope.launch {
            val existing = persistence.load()
            persistence.save(existing.copy(microphonePermissionGranted = granted))
        }
    }

    /** Persists the Azure configuration fields. */
    fun updateAzureConfig(config: AzureConfig) {
        val next = _uiState.value.copy(
            azureConfig = config,
            isAzureConfigured = config.isReady(),
            missingAzureFields = config.missingFields(),
            saveStatusMessage = "Azure configuration saved"
        )
        _uiState.value = next
        viewModelScope.launch {
            val existing = persistence.load()
            persistence.save(existing.copy(azureConfig = config))
        }
    }

    /** Persists the developer-options toggle. */
    fun setLanguagePair(source: AppLanguage, target: AppLanguage) {
        val next = _uiState.value.copy(languagePair = LanguagePair(source, target), saveStatusMessage = "Language pair saved")
        _uiState.value = next
        viewModelScope.launch {
            val existing = persistence.load()
            persistence.save(existing.copy(languagePair = next.languagePair))
        }
    }

    fun toggleEnabledLanguage(language: AppLanguage, enabled: Boolean) {
        val nextEnabled = if (enabled) _uiState.value.enabledLanguages + language else _uiState.value.enabledLanguages - language
        val normalizedEnabled = nextEnabled.ifEmpty { setOf(AppLanguage.THAI, AppLanguage.ENGLISH) }
        val adjustedPair = adjustLanguagePair(_uiState.value.languagePair, normalizedEnabled)
        val currentState = _uiState.value.copy(
            enabledLanguages = normalizedEnabled,
            languagePair = adjustedPair,
            saveStatusMessage = "Language list saved"
        )
        _uiState.value = currentState
        viewModelScope.launch {
            persistence.save(
                persistence.load().copy(
                    enabledLanguages = currentState.enabledLanguages.toList(),
                    languagePair = currentState.languagePair
                )
            )
        }
    }

    fun setTranscriptionFontScale(scale: Float) {
        val normalized = scale.coerceIn(0.85f, 1.5f)
        val next = _uiState.value.copy(
            transcriptionFontScale = normalized,
            saveStatusMessage = "Transcription font size saved"
        )
        _uiState.value = next
        viewModelScope.launch {
            val existing = persistence.load()
            persistence.save(existing.copy(transcriptionFontScale = normalized))
        }
    }

    fun setSpeakerLabelingEnabled(enabled: Boolean) {
        val next = _uiState.value.copy(
            speakerLabelingEnabled = enabled,
            saveStatusMessage = "Speaker labeling ${if (enabled) "enabled" else "disabled"}"
        )
        _uiState.value = next
        viewModelScope.launch {
            val existing = persistence.load()
            persistence.save(existing.copy(speakerLabelingEnabled = enabled))
        }
    }

    fun setDeveloperOptionsEnabled(enabled: Boolean) {
        val next = _uiState.value.copy(
            developerOptionsEnabled = enabled,
            saveStatusMessage = "Developer options ${if (enabled) "enabled" else "disabled"}"
        )
        _uiState.value = next
        viewModelScope.launch {
            val existing = persistence.load()
            persistence.save(existing.copy(developerOptionsEnabled = enabled))
        }
    }
}

private fun PersistedSettings.toUiState(): SettingsUiState {
    return SettingsUiState(
        azureConfig = azureConfig,
        isAzureConfigured = azureConfig.isReady(),
        missingAzureFields = azureConfig.missingFields(),
        microphonePermissionGranted = microphonePermissionGranted,
        languagePair = adjustLanguagePair(languagePair, enabledLanguages.toSet()),
        enabledLanguages = enabledLanguages.toSet(),
        availableLanguages = AppLanguage.supported,
        speakerLabelingEnabled = speakerLabelingEnabled,
        transcriptionFontScale = transcriptionFontScale,
        developerOptionsEnabled = developerOptionsEnabled
    )
}

private fun adjustLanguagePair(pair: LanguagePair, enabledLanguages: Set<AppLanguage>): LanguagePair {
    if (enabledLanguages.isEmpty()) return pair
    val source = if (pair.source in enabledLanguages) pair.source else enabledLanguages.firstOrNull() ?: AppLanguage.THAI
    val target = if (pair.target in enabledLanguages && pair.target != source) pair.target else enabledLanguages.firstOrNull { it != source } ?: source
    return LanguagePair(source, target)
}

private fun AzureConfig.missingFields(): List<String> {
    return buildList {
        if (speechKey.isBlank()) add("Speech key")
        if (speechRegion.isBlank()) add("Speech region")
        if (translatorKey.isBlank()) add("Translator key")
        if (translatorRegion.isBlank()) add("Translator region")
    }
}
