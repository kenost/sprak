package com.kenpat.sprak.domain

import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.model.TranscriptStatus
import com.kenpat.sprak.data.service.AudioPlaybackController
import com.kenpat.sprak.data.service.AzureConversationService
import com.kenpat.sprak.data.service.NoOpAudioPlaybackController
import com.kenpat.sprak.data.service.TranslationRequest
import java.util.UUID

/**
 * Executes one translated conversation turn and optionally synthesizes audio
 * for the translated result.
 */
class ProcessConversationTurnUseCase(
    private val service: AzureConversationService,
    private val audioPlaybackController: AudioPlaybackController = NoOpAudioPlaybackController()
) {
    /**
     * Translates the input text and, when requested, plays back synthesized speech.
     */
    suspend fun execute(
        speaker: SpeakerTag,
        sourceText: String,
        sourceLanguage: com.kenpat.sprak.data.model.AppLanguage,
        targetLanguage: com.kenpat.sprak.data.model.AppLanguage,
        synthesizeAudio: Boolean,
        beforeAudioPlayback: suspend () -> Unit = {},
        afterAudioPlayback: suspend () -> Unit = {}
    ): TranscriptSegment {
        val translation = service.translateText(
            TranslationRequest(
                sourceLanguage = sourceLanguage,
                targetLanguage = targetLanguage,
                sourceText = sourceText
            )
        )

        var audioAvailable = false
        if (synthesizeAudio) {
            val audioBytes = service.synthesizeSpeech(translation.translatedText, targetLanguage)
            if (audioBytes.isNotEmpty()) {
                beforeAudioPlayback()
                try {
                    audioPlaybackController.play(audioBytes)
                } finally {
                    afterAudioPlayback()
                }
                audioAvailable = true
            }
        }

        return TranscriptSegment(
            id = UUID.randomUUID().toString(),
            speaker = speaker,
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage,
            sourceText = sourceText,
            translatedText = translation.translatedText,
            status = TranscriptStatus.FINAL,
            timestampMillis = System.currentTimeMillis(),
            audioAvailable = audioAvailable
        )
    }
}
