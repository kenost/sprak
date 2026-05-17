package com.kenpat.sprak.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.storage.InMemorySettingsPersistence
import com.kenpat.sprak.data.storage.PersistedSettings
import com.kenpat.sprak.data.storage.SettingsPersistence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val azureConfig: AzureConfig = AzureConfig(),
    val isAzureConfigured: Boolean = false,
    val missingAzureFields: List<String> = AzureConfig().missingFields(),
    val microphonePermissionGranted: Boolean = false,
    val developerOptionsEnabled: Boolean = false,
    val saveStatusMessage: String = ""
)

class SettingsViewModel(
    private val persistence: SettingsPersistence = InMemorySettingsPersistence()
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = persistence.load().toUiState()
        }
    }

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
