package com.kenpat.sprak.domain

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.service.AudioPlaybackController
import com.kenpat.sprak.data.service.AzureConversationService
import com.kenpat.sprak.data.service.AzureConversationServiceStub
import com.kenpat.sprak.data.service.TranslationRequest
import com.kenpat.sprak.data.service.TranslationResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessConversationTurnUseCaseTest {
    private val service = AzureConversationServiceStub(
        AzureConfig(
            speechKey = "speech",
            speechRegion = "westeurope",
            translatorKey = "translator",
            translatorRegion = "global"
        )
    )

    @Test
    fun execute_returnsTranslatedSegmentWithoutAudio() = runTest {
        val useCase = ProcessConversationTurnUseCase(service)
        val segment = useCase.execute(
            speaker = SpeakerPresets.thaiA,
            sourceText = "Sawatdee",
            sourceLanguage = AppLanguage.THAI,
            targetLanguage = AppLanguage.ENGLISH,
            synthesizeAudio = false
        )

        assertEquals("[stub:english] Sawatdee", segment.translatedText)
        assertFalse(segment.audioAvailable)
    }

    @Test
    fun execute_marksAudioAvailableWhenRequested() = runTest {
        val playback = RecordingAudioPlaybackController()
        val useCase = ProcessConversationTurnUseCase(service, playback)
        val segment = useCase.execute(
            speaker = SpeakerPresets.me,
            sourceText = "Hello",
            sourceLanguage = AppLanguage.ENGLISH,
            targetLanguage = AppLanguage.THAI,
            synthesizeAudio = true
        )

        assertEquals("[stub:thai] Hello", segment.translatedText)
        assertTrue(segment.audioAvailable)
        assertTrue(playback.playInvoked)
    }

    @Test
    fun execute_leavesAudioUnavailableWhenSynthesisReturnsNoBytes() = runTest {
        val playback = RecordingAudioPlaybackController()
        val useCase = ProcessConversationTurnUseCase(EmptyAudioConversationService, playback)

        val segment = useCase.execute(
            speaker = SpeakerPresets.me,
            sourceText = "Hello",
            sourceLanguage = AppLanguage.ENGLISH,
            targetLanguage = AppLanguage.THAI,
            synthesizeAudio = true
        )

        assertEquals("translated:Hello", segment.translatedText)
        assertFalse(segment.audioAvailable)
        assertFalse(playback.playInvoked)
    }
}

private class RecordingAudioPlaybackController : AudioPlaybackController {
    var playInvoked: Boolean = false

    override suspend fun play(audioBytes: ByteArray, fileExtension: String) {
        playInvoked = audioBytes.isNotEmpty() && fileExtension == "mp3"
    }

    override suspend fun stop() = Unit
}

private object EmptyAudioConversationService : AzureConversationService {
    override suspend fun translateText(request: TranslationRequest): TranslationResult {
        return TranslationResult("translated:${request.sourceText}")
    }

    override suspend fun synthesizeSpeech(text: String, language: AppLanguage): ByteArray {
        return ByteArray(0)
    }
}
