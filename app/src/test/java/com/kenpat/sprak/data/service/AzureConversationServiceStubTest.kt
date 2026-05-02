package com.kenpat.sprak.data.service

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AzureConversationServiceStubTest {
    private val config = AzureConfig(
        speechKey = "speech",
        speechRegion = "westeurope",
        translatorKey = "translator",
        translatorRegion = "global"
    )

    @Test
    fun translateText_returnsStubbedTranslation() = runTest {
        val service = AzureConversationServiceStub(config)
        val result = service.translateText(
            TranslationRequest(
                sourceLanguage = AppLanguage.ENGLISH,
                targetLanguage = AppLanguage.THAI,
                sourceText = "Hello"
            )
        )

        assertEquals("[stub:thai] Hello", result.translatedText)
    }

    @Test
    fun synthesizeSpeech_returnsStubbedAudioBytes() = runTest {
        val service = AzureConversationServiceStub(config)
        val bytes = service.synthesizeSpeech("Hi", AppLanguage.THAI)
        assertTrue(bytes.decodeToString().contains("stub-audio:thai:Hi"))
    }
}
