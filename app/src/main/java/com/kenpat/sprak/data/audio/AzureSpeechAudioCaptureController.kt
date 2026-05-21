package com.kenpat.sprak.data.audio

import com.kenpat.sprak.data.config.AzureConfigRepository
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SessionMode
import com.microsoft.cognitiveservices.speech.CancellationReason
import com.microsoft.cognitiveservices.speech.PropertyId
import com.microsoft.cognitiveservices.speech.ResultReason
import com.microsoft.cognitiveservices.speech.SpeechConfig
import com.microsoft.cognitiveservices.speech.SpeechRecognizer
import com.microsoft.cognitiveservices.speech.audio.AudioConfig
import java.util.concurrent.ConcurrentHashMap

class AzureSpeechAudioCaptureController(
    private val configRepository: AzureConfigRepository
) : AudioCaptureController {
    private val recognizers = ConcurrentHashMap<SessionMode, SpeechRecognizer>()

    override fun startCapture(
        request: AudioCaptureRequest,
        onEvent: (AudioCaptureEvent) -> Unit
    ) {
        stopCapture(request.sessionMode)

        runCatching {
            val azureConfig = configRepository.load()
            require(azureConfig.speechKey.isNotBlank() && azureConfig.speechRegion.isNotBlank()) {
                "Azure speech config is incomplete"
            }

            val speechConfig = SpeechConfig.fromSubscription(
                azureConfig.speechKey,
                azureConfig.speechRegion
            ).apply {
                speechRecognitionLanguage = request.sourceLanguage.speechLocale
                setProperty(PropertyId.SpeechServiceConnection_EndSilenceTimeoutMs, "1200")
            }
            val audioConfig = AudioConfig.fromDefaultMicrophoneInput()
            val recognizer = SpeechRecognizer(speechConfig, audioConfig)
            recognizers[request.sessionMode] = recognizer

            recognizer.recognizing.addEventListener { _, event ->
                val text = event.result?.text.orEmpty()
                if (text.isNotBlank()) {
                    onEvent(
                        AudioCaptureEvent.PartialTranscript(
                            sessionMode = request.sessionMode,
                            speaker = request.speaker,
                            sourceLanguage = request.sourceLanguage,
                            text = text
                        )
                    )
                }
            }

            recognizer.recognized.addEventListener { _, event ->
                val result = event.result ?: return@addEventListener
                val text = result.text.orEmpty()
                if (result.reason == ResultReason.RecognizedSpeech && text.isNotBlank()) {
                    onEvent(
                        AudioCaptureEvent.FinalTranscript(
                            sessionMode = request.sessionMode,
                            speaker = request.speaker,
                            sourceLanguage = request.sourceLanguage,
                            text = text
                        )
                    )
                }
            }

            recognizer.canceled.addEventListener { _, event ->
                if (event.reason == CancellationReason.Error) {
                    onEvent(AudioCaptureEvent.Error(event.errorDetails ?: "Azure speech recognition failed"))
                }
                onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, false))
            }

            recognizer.sessionStopped.addEventListener { _, _ ->
                onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, false))
            }

            recognizer.startContinuousRecognitionAsync().get()
            onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, true))
        }.onFailure { error ->
            onEvent(AudioCaptureEvent.Error(error.message ?: "Failed to start audio capture"))
            onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, false))
        }
    }

    override fun stopCapture(sessionMode: SessionMode) {
        val recognizer = recognizers.remove(sessionMode) ?: return
        runCatching { recognizer.stopContinuousRecognitionAsync().get() }
        recognizer.close()
    }
}

private val AppLanguage.speechLocale: String
    get() = when (this) {
        AppLanguage.THAI -> "th-TH"
        AppLanguage.ENGLISH -> "en-US"
        AppLanguage.FINNISH -> "fi-FI"
        AppLanguage.SWEDISH -> "sv-SE"
        else -> "en-US"
    }
