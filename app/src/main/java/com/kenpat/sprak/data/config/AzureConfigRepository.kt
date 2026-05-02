package com.kenpat.sprak.data.config

import com.kenpat.sprak.BuildConfig
import com.kenpat.sprak.data.storage.SettingsPersistence

interface AzureConfigRepository {
    fun load(): AzureConfig
}

class InMemoryAzureConfigRepository(
    private var config: AzureConfig = AzureConfig()
) : AzureConfigRepository {
    override fun load(): AzureConfig = config

    fun save(updated: AzureConfig) {
        config = updated
    }
}

class BuildConfigAzureConfigRepository : AzureConfigRepository {
    override fun load(): AzureConfig {
        return AzureConfig(
            speechKey = BuildConfig.AZURE_SPEECH_KEY,
            speechRegion = BuildConfig.AZURE_SPEECH_REGION,
            translatorKey = BuildConfig.AZURE_TRANSLATOR_KEY,
            translatorRegion = BuildConfig.AZURE_TRANSLATOR_REGION
        )
    }
}

class SettingsBackedAzureConfigRepository(
    private val persistence: SettingsPersistence,
    private val defaultsRepository: AzureConfigRepository = BuildConfigAzureConfigRepository()
) : AzureConfigRepository {
    override fun load(): AzureConfig = persistence.load().azureConfig.withFallbacks(defaultsRepository.load())
}
