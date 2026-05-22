package com.kenpat.sprak.domain

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.ConversationUiState
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.LiveTranscript
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SessionMode
import com.kenpat.sprak.data.model.SpeakerEditorMode
import com.kenpat.sprak.data.model.SpeakerEditorState
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptStatus

/**
 * Pure UI/state transition logic for the conversation screen.
 *
 * Keeps the view model focused on orchestration, persistence, and I/O.
 */
class ConversationStateMachine {
    /** Updates UI state after microphone permission changes. */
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

    /** Toggles the listening mode on or off. */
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

    /** Selects the active speaker and updates the visible status text. */
    fun selectSpeaker(state: ConversationUiState, speaker: SpeakerTag): ConversationUiState {
        return state.copy(
            activeSpeaker = speaker,
            liveTranscript = state.liveTranscript?.takeIf { it.speaker.id == speaker.id },
            statusMessage = if (state.isListening) "Listening for ${speaker.label}" else "Speaker: ${speaker.label}"
        )
    }

    /** Sets the current output mode. */
    fun setOutputMode(state: ConversationUiState, outputMode: OutputMode): ConversationUiState {
        return state.copy(outputMode = outputMode)
    }

    /** Updates the source/target language pair. */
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

    /** Enters push-to-talk recording mode. */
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

    /** Leaves push-to-talk recording mode. */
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

    /** Stores the current live transcript fragment for the active mode. */
    fun upsertLiveTranscript(
        state: ConversationUiState,
        mode: SessionMode,
        speaker: SpeakerTag,
        sourceText: String,
        status: TranscriptStatus,
        sourceLanguage: AppLanguage = state.languagePair.source,
        targetLanguage: AppLanguage = state.languagePair.target,
        startedTimestampMillis: Long = System.currentTimeMillis()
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
                status = status,
                startedTimestampMillis = startedTimestampMillis
            ),
            statusMessage = when (status) {
                TranscriptStatus.PARTIAL -> "Listening… ${speaker.label}"
                TranscriptStatus.PROCESSING -> "Translating ${speaker.label} transcript"
                TranscriptStatus.FINAL -> "Processing ${speaker.label} transcript"
                TranscriptStatus.FAILED -> "Failed to process ${speaker.label} transcript"
            }
        )
    }

    /** Clears any in-progress live transcript. */
    fun clearLiveTranscript(state: ConversationUiState): ConversationUiState = state.copy(liveTranscript = null)

    /** Opens the speaker editor in create mode. */
    fun openCreateSpeaker(state: ConversationUiState): ConversationUiState = state.copy(
        speakerEditor = SpeakerEditorState(
            mode = SpeakerEditorMode.CREATE,
            isVisible = true
        ),
        statusMessage = "Create speaker"
    )

    /** Opens the speaker editor for the selected speaker. */
    fun openEditSpeaker(state: ConversationUiState, speaker: SpeakerTag): ConversationUiState = state.copy(
        speakerEditor = SpeakerEditorState(
            mode = SpeakerEditorMode.EDIT,
            speakerId = speaker.id,
            label = speaker.label,
            isVisible = true
        ),
        statusMessage = "Edit ${speaker.label}"
    )

    /** Updates the draft speaker name while editing. */
    fun updateSpeakerDraft(state: ConversationUiState, label: String): ConversationUiState = state.copy(
        speakerEditor = state.speakerEditor?.copy(label = label)
    )

    /** Closes the speaker editor and restores the normal status text. */
    fun dismissSpeakerEditor(state: ConversationUiState): ConversationUiState = state.copy(
        speakerEditor = null,
        statusMessage = if (state.isListening) "Listening for ${state.activeSpeaker.label}" else "Ready"
    )
}
