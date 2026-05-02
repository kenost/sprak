package com.kenpat.sprak.data.config

data class AzureConfig(
    val speechKey: String = "",
    val speechRegion: String = "",
    val translatorKey: String = "",
    val translatorRegion: String = ""
) {
    fun isReady(): Boolean {
        return speechKey.isNotBlank() &&
            speechRegion.isNotBlank() &&
            translatorKey.isNotBlank() &&
            translatorRegion.isNotBlank()
    }

    fun withFallbacks(defaults: AzureConfig): AzureConfig {
        return AzureConfig(
            speechKey = speechKey.ifBlank { defaults.speechKey },
            speechRegion = speechRegion.ifBlank { defaults.speechRegion },
            translatorKey = translatorKey.ifBlank { defaults.translatorKey },
            translatorRegion = translatorRegion.ifBlank { defaults.translatorRegion }
        )
    }
}
