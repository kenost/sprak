package com.kenpat.sprak.data.service

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage

/** Request payload for translating a source text from one language to another. */
data class TranslationRequest(
    val sourceLanguage: AppLanguage,
    val targetLanguage: AppLanguage,
    val sourceText: String
)

/** Result payload from Azure translation, with the translated text and optional audio URL. */
data class TranslationResult(
    val translatedText: String,
    val audioUrl: String? = null
)

/**
 * Conversation-service abstraction that provides both translation and speech synthesis.
 */
interface AzureConversationService {
    suspend fun translateText(request: TranslationRequest): TranslationResult
    suspend fun synthesizeSpeech(text: String, language: AppLanguage): ByteArray
}

/**
 * Lightweight stub implementation used when real Azure credentials are not wired in.
 */
class AzureConversationServiceStub(
    private val config: AzureConfig
) : AzureConversationService {
    /** Returns a deterministic stub translation for local/dev usage. */
    override suspend fun translateText(request: TranslationRequest): TranslationResult {
        require(config.isReady()) { "Azure config is incomplete" }
        return TranslationResult(
            translatedText = "[stub:${request.targetLanguage.name.lowercase()}] ${request.sourceText}",
            audioUrl = null
        )
    }

    /** Returns deterministic stub audio bytes for local/dev usage. */
    override suspend fun synthesizeSpeech(text: String, language: AppLanguage): ByteArray {
        require(config.isReady()) { "Azure config is incomplete" }
        return "stub-audio:${language.name.lowercase()}:$text".encodeToByteArray()
    }
}
