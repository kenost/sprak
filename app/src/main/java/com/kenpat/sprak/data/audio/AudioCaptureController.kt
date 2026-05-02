package com.kenpat.sprak.data.audio

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SessionMode
import com.kenpat.sprak.data.model.SpeakerTag

sealed interface AudioCaptureEvent {
    data class PartialTranscript(
        val sessionMode: SessionMode,
        val speaker: SpeakerTag,
        val sourceLanguage: AppLanguage,
        val text: String
    ) : AudioCaptureEvent

    data class FinalTranscript(
        val sessionMode: SessionMode,
        val speaker: SpeakerTag,
        val sourceLanguage: AppLanguage,
        val text: String
    ) : AudioCaptureEvent

    data class CaptureState(
        val sessionMode: SessionMode,
        val isCapturing: Boolean
    ) : AudioCaptureEvent

    data class Error(val message: String) : AudioCaptureEvent
}

data class AudioCaptureRequest(
    val sessionMode: SessionMode,
    val speaker: SpeakerTag,
    val sourceLanguage: AppLanguage
)

interface AudioCaptureController {
    fun startCapture(request: AudioCaptureRequest, onEvent: (AudioCaptureEvent) -> Unit)
    fun stopCapture(sessionMode: SessionMode)
}

class StubAudioCaptureController : AudioCaptureController {
    override fun startCapture(
        request: AudioCaptureRequest,
        onEvent: (AudioCaptureEvent) -> Unit
    ) {
        onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, true))
    }

    override fun stopCapture(sessionMode: SessionMode) = Unit
}
