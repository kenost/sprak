package com.kenpat.sprak.data.service

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage

data class TranslationRequest(
    val sourceLanguage: AppLanguage,
    val targetLanguage: AppLanguage,
    val sourceText: String
)

data class TranslationResult(
    val translatedText: String,
    val audioUrl: String? = null
)

interface AzureConversationService {
    suspend fun translateText(request: TranslationRequest): TranslationResult
    suspend fun synthesizeSpeech(text: String, language: AppLanguage): ByteArray
}

class AzureConversationServiceStub(
    private val config: AzureConfig
) : AzureConversationService {
    override suspend fun translateText(request: TranslationRequest): TranslationResult {
        require(config.isReady()) { "Azure config is incomplete" }
        return TranslationResult(
            translatedText = "[stub:${request.targetLanguage.name.lowercase()}] ${request.sourceText}",
            audioUrl = null
        )
    }

    override suspend fun synthesizeSpeech(text: String, language: AppLanguage): ByteArray {
        require(config.isReady()) { "Azure config is incomplete" }
        return "stub-audio:${language.name.lowercase()}:$text".encodeToByteArray()
    }
}
