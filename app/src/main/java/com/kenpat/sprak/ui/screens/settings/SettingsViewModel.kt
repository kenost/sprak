package com.kenpat.sprak.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val availableLanguages: List<AppLanguage> = AppLanguage.defaults,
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
            _uiState.value = persistence.load().toUiState()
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
        languagePair = languagePair,
        availableLanguages = AppLanguage.defaults,
        developerOptionsEnabled = developerOptionsEnabled
    )
}

private fun AzureConfig.missingFields(): List<String> {
    return buildList {
        if (speechKey.isBlank()) add("Speech key")
        if (speechRegion.isBlank()) add("Speech region")
        if (translatorKey.isBlank()) add("Translator key")
        if (translatorRegion.isBlank()) add("Translator region")
    }
}
