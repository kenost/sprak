package com.kenpat.sprak.domain

import com.kenpat.sprak.data.model.ConversationUiState
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.LiveTranscript
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SessionMode
import com.kenpat.sprak.data.model.SpeakerEditorMode
import com.kenpat.sprak.data.model.SpeakerEditorState
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptStatus

class ConversationStateMachine {
    fun updateMicrophonePermission(
        state: ConversationUiState,
        granted: Boolean
    ): ConversationUiState {
        val status = when {
            granted && state.statusMessage == "Microphone permission required" -> "Ready"
            granted -> state.statusMessage
            else -> "Microphone permission required"
        }
        return state.copy(
            microphonePermissionGranted = granted,
            isListening = if (granted) state.isListening else false,
            isSpeaking = if (granted) state.isSpeaking else false,
            statusMessage = status
        )
    }

    fun toggleListening(state: ConversationUiState): ConversationUiState {
        if (!state.microphonePermissionGranted) {
            return state.copy(statusMessage = "Microphone permission required")
        }

        val listening = !state.isListening
        return state.copy(
            isListening = listening,
            isSpeaking = false,
            mode = SessionMode.LISTEN,
            liveTranscript = if (listening) state.liveTranscript else null,
            statusMessage = if (listening) "Listening for ${state.activeSpeaker.label}" else "Stopped"
        )
    }

    fun selectSpeaker(state: ConversationUiState, speaker: SpeakerTag): ConversationUiState {
        return state.copy(
            activeSpeaker = speaker,
            liveTranscript = state.liveTranscript?.takeIf { it.speaker.id == speaker.id },
            statusMessage = if (state.isListening) "Listening for ${speaker.label}" else "Speaker: ${speaker.label}"
        )
    }

    fun setOutputMode(state: ConversationUiState, outputMode: OutputMode): ConversationUiState {
        return state.copy(outputMode = outputMode)
    }

    fun setLanguagePair(
        state: ConversationUiState,
        source: AppLanguage = state.languagePair.source,
        target: AppLanguage = state.languagePair.target
    ): ConversationUiState {
        if (source == target) {
            return state.copy(statusMessage = "Choose two different languages")
        }

        return state.copy(
            languagePair = LanguagePair(source, target),
            liveTranscript = null,
            statusMessage = "${source.label} → ${target.label}"
        )
    }

    fun startPushToTalk(state: ConversationUiState): ConversationUiState {
        if (!state.microphonePermissionGranted) {
            return state.copy(statusMessage = "Microphone permission required")
        }

        return state.copy(
            mode = SessionMode.SPEAK,
            isListening = false,
            isSpeaking = true,
            liveTranscript = null,
            statusMessage = "Recording your speech"
        )
    }

    fun stopPushToTalk(state: ConversationUiState): ConversationUiState {
        return state.copy(
            isSpeaking = false,
            statusMessage = if (state.liveTranscript?.sourceText?.isNotBlank() == true) {
                "Processing translation"
            } else {
                "Stopped"
            }
        )
    }

    fun upsertLiveTranscript(
        state: ConversationUiState,
        mode: SessionMode,
        speaker: SpeakerTag,
        sourceText: String,
        status: TranscriptStatus,
        sourceLanguage: AppLanguage = state.languagePair.source,
        targetLanguage: AppLanguage = state.languagePair.target
    ): ConversationUiState {
        if (sourceText.isBlank()) return state

        return state.copy(
            mode = mode,
            liveTranscript = LiveTranscript(
                speaker = speaker,
                sessionMode = mode,
                sourceLanguage = sourceLanguage,
                targetLanguage = targetLanguage,
                sourceText = sourceText,
                status = status
            ),
            statusMessage = when (status) {
                TranscriptStatus.PARTIAL -> "Listening… ${speaker.label}"
                TranscriptStatus.PROCESSING -> "Translating ${speaker.label} transcript"
                TranscriptStatus.FINAL -> "Processing ${speaker.label} transcript"
                TranscriptStatus.FAILED -> "Failed to process ${speaker.label} transcript"
            }
        )
    }

    fun clearLiveTranscript(state: ConversationUiState): ConversationUiState = state.copy(liveTranscript = null)

    fun openCreateSpeaker(state: ConversationUiState): ConversationUiState = state.copy(
        speakerEditor = SpeakerEditorState(
            mode = SpeakerEditorMode.CREATE,
            isVisible = true
        ),
        statusMessage = "Create speaker"
    )

    fun openEditSpeaker(state: ConversationUiState, speaker: SpeakerTag): ConversationUiState = state.copy(
        speakerEditor = SpeakerEditorState(
            mode = SpeakerEditorMode.EDIT,
            speakerId = speaker.id,
            label = speaker.label,
            isVisible = true
        ),
        statusMessage = "Edit ${speaker.label}"
    )

    fun updateSpeakerDraft(state: ConversationUiState, label: String): ConversationUiState = state.copy(
        speakerEditor = state.speakerEditor?.copy(label = label)
    )

    fun dismissSpeakerEditor(state: ConversationUiState): ConversationUiState = state.copy(
        speakerEditor = null,
        statusMessage = if (state.isListening) "Listening for ${state.activeSpeaker.label}" else "Ready"
    )
}
