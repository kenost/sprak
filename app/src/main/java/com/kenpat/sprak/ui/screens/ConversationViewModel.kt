package com.kenpat.sprak.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenpat.sprak.data.audio.AudioCaptureController
import com.kenpat.sprak.data.audio.AudioCaptureEvent
import com.kenpat.sprak.data.audio.AudioCaptureRequest
import com.kenpat.sprak.data.audio.StubAudioCaptureController
import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.ConversationUiState
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SessionMode
import com.kenpat.sprak.data.model.SpeakerEditorMode
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.model.TranscriptStatus
import com.kenpat.sprak.data.service.AudioPlaybackController
import com.kenpat.sprak.data.service.AzureConversationService
import com.kenpat.sprak.data.service.AzureConversationServiceStub
import com.kenpat.sprak.data.service.NoOpAudioPlaybackController
import com.kenpat.sprak.data.storage.ConversationHistoryRepository
import com.kenpat.sprak.data.storage.InMemoryConversationHistoryRepository
import com.kenpat.sprak.data.storage.InMemorySettingsPersistence
import com.kenpat.sprak.data.storage.PersistedSettings
import com.kenpat.sprak.data.storage.SettingsPersistence
import com.kenpat.sprak.domain.ConversationStateMachine
import com.kenpat.sprak.domain.ProcessConversationTurnUseCase
import android.util.Log
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Coordinates conversation UI state, persistence, audio capture, and turn processing.
 */
class ConversationViewModel(
    private val stateMachine: ConversationStateMachine = ConversationStateMachine(),
    private val processTurnUseCase: ProcessConversationTurnUseCase = ProcessConversationTurnUseCase(
        AzureConversationServiceStub(
            AzureConfig(
                speechKey = "speech",
                speechRegion = "westeurope",
                translatorKey = "translator",
                translatorRegion = "global"
            )
        )
    ),
    private val speechService: AzureConversationService = AzureConversationServiceStub(
        AzureConfig(
            speechKey = "speech",
            speechRegion = "westeurope",
            translatorKey = "translator",
            translatorRegion = "global"
        )
    ),
    private val audioPlaybackController: AudioPlaybackController = NoOpAudioPlaybackController(),
    private val audioCaptureController: AudioCaptureController = StubAudioCaptureController(),
    private val historyRepository: ConversationHistoryRepository = InMemoryConversationHistoryRepository(),
    private val settingsPersistence: SettingsPersistence = InMemorySettingsPersistence()
) : ViewModel() {
    private val _uiState = MutableStateFlow(ConversationUiState())
    val uiState: StateFlow<ConversationUiState> = _uiState.asStateFlow()
    private var activeListeningSegmentId: String? = null

    /**
     * Loads persisted settings and history so the screen starts from the last
     * known good state.
     */
    init {
        viewModelScope.launch {
            runCatching { loadPersistedState() }.onFailure { error ->
                logError("startup initialization failed", error)
                _uiState.value = _uiState.value.copy(statusMessage = "Startup initialization failed")
            }
        }
    }

    /** Reapplies settings saved outside this view model, such as the settings screen. */
    fun reloadPersistedSettings() {
        viewModelScope.launch {
            runCatching { loadPersistedState() }.onFailure { error ->
                logError("settings reload failed", error)
                _uiState.value = _uiState.value.copy(statusMessage = "Settings reload failed")
            }
        }
    }

    /** Keeps microphone permission state in sync with the UI and persistence. */
    fun syncMicrophonePermission(granted: Boolean) {
        if (!granted) {
            audioCaptureController.stopCapture(SessionMode.LISTEN)
            audioCaptureController.stopCapture(SessionMode.SPEAK)
            activeListeningSegmentId = null
        }
        _uiState.value = stateMachine.updateMicrophonePermission(_uiState.value, granted)
        persistCurrentSettings()
    }

    /** Updates whether Azure services are available for live capture and playback. */
    fun syncAzureConfigReady(isReady: Boolean) {
        if (!isReady) {
            audioCaptureController.stopCapture(SessionMode.LISTEN)
            audioCaptureController.stopCapture(SessionMode.SPEAK)
            activeListeningSegmentId = null
        }
        _uiState.value = _uiState.value.copy(
            azureConfigReady = isReady,
            isListening = if (isReady) _uiState.value.isListening else false,
            isSpeaking = if (isReady) _uiState.value.isSpeaking else false,
            statusMessage = if (isReady && _uiState.value.statusMessage == "Azure configuration required") {
                "Ready"
            } else if (!isReady) {
                "Azure configuration required"
            } else {
                _uiState.value.statusMessage
            }
        )
    }

    /** Starts or stops the listen mode. */
    fun onToggleListening() {
        if (!_uiState.value.azureConfigReady) {
            _uiState.value = _uiState.value.copy(statusMessage = "Azure configuration required")
            return
        }
        val wasListening = _uiState.value.isListening
        _uiState.value = stateMachine.toggleListening(_uiState.value)
        if (wasListening) {
            audioCaptureController.stopCapture(SessionMode.LISTEN)
            activeListeningSegmentId = null
        } else if (_uiState.value.isListening) {
            startAudioCapture(SessionMode.LISTEN)
        }
    }

    /** Selects the active speaker and persists the choice. */
    fun onSpeakerSelected(speaker: SpeakerTag) {
        _uiState.value = stateMachine.selectSpeaker(_uiState.value, speaker)
        persistCurrentSettings()
    }

    /** Changes the transcript output mode. */
    fun onOutputModeChanged(outputMode: OutputMode) {
        _uiState.value = stateMachine.setOutputMode(_uiState.value, outputMode)
        persistCurrentSettings()
    }

    /** Changes the source language for conversation turns. */
    fun onSourceLanguageChanged(language: AppLanguage) {
        _uiState.value = stateMachine.setLanguagePair(_uiState.value, source = language)
        persistCurrentSettings()
    }

    /** Changes the target language for conversation turns. */
    fun onTargetLanguageChanged(language: AppLanguage) {
        _uiState.value = stateMachine.setLanguagePair(_uiState.value, target = language)
        persistCurrentSettings()
    }

    /** Starts push-to-talk capture if the app is ready. */
    fun onPushToTalkStart() {
        if (!_uiState.value.azureConfigReady) {
            _uiState.value = _uiState.value.copy(statusMessage = "Azure configuration required")
            return
        }
        _uiState.value = stateMachine.startPushToTalk(_uiState.value)
        if (_uiState.value.isSpeaking) {
            startAudioCapture(SessionMode.SPEAK)
        }
    }

    /** Stops push-to-talk capture. */
    fun onPushToTalkStop() {
        _uiState.value = stateMachine.stopPushToTalk(_uiState.value)
        audioCaptureController.stopCapture(SessionMode.SPEAK)
    }

    /** Opens the speaker editor to create a new custom speaker. */
    fun openCreateSpeaker() {
        _uiState.value = stateMachine.openCreateSpeaker(_uiState.value)
    }

    /** Enables or disables visible speaker labeling in the conversation UI and transcript chips. */
    fun setSpeakerLabelingEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(speakerLabelingEnabled = enabled)
        persistCurrentSettings()
    }

    /** Opens the speaker editor for the active speaker. */
    fun openEditSpeaker() {
        _uiState.value = stateMachine.openEditSpeaker(_uiState.value, _uiState.value.activeSpeaker)
    }

    /** Deletes the active custom speaker and falls back to a preset speaker. */
    fun deleteSelectedSpeaker() {
        val current = _uiState.value
        if (current.activeSpeaker.role != SpeakerRole.CUSTOM) {
            _uiState.value = current.copy(statusMessage = "Default speakers cannot be deleted")
            return
        }

        val updatedSpeakers = current.availableSpeakers.filterNot { it.id == current.activeSpeaker.id }
        val nextActiveSpeaker = updatedSpeakers.firstOrNull() ?: SpeakerPresets.speaker1
        _uiState.value = current.copy(
            availableSpeakers = updatedSpeakers,
            activeSpeaker = nextActiveSpeaker,
            liveTranscript = null,
            speakerEditor = null,
            statusMessage = "Deleted speaker"
        )
        persistCurrentSettings()
    }

    /** Updates the in-progress speaker label in the editor. */
    fun updateSpeakerDraft(label: String) {
        _uiState.value = stateMachine.updateSpeakerDraft(_uiState.value, label)
    }

    /** Closes the speaker editor without saving changes. */
    fun dismissSpeakerEditor() {
        _uiState.value = stateMachine.dismissSpeakerEditor(_uiState.value)
    }

    /** Saves the speaker editor draft into the active speaker list. */
    fun saveSpeakerDraft() {
        val current = _uiState.value
        val draft = current.speakerEditor ?: return
        val label = draft.label.trim()
        if (label.isBlank()) {
            _uiState.value = current.copy(statusMessage = "Speaker name is required")
            return
        }
        val duplicateSpeaker = current.availableSpeakers.any { speaker ->
            speaker.label.equals(label, ignoreCase = true) && speaker.id != draft.speakerId
        }
        if (duplicateSpeaker) {
            _uiState.value = current.copy(statusMessage = "Speaker name already exists")
            return
        }

        val updatedSpeakers = when (draft.mode) {
            SpeakerEditorMode.CREATE -> current.availableSpeakers + SpeakerPresets.createCustom(label)
            SpeakerEditorMode.EDIT -> current.availableSpeakers.map { speaker ->
                if (speaker.id == draft.speakerId) speaker.copy(label = label) else speaker
            }
        }
        val nextActiveSpeaker = updatedSpeakers.firstOrNull {
            when (draft.mode) {
                SpeakerEditorMode.CREATE -> it.label == label
                SpeakerEditorMode.EDIT -> it.id == draft.speakerId
            }
        } ?: current.activeSpeaker

        val resolvedActiveSpeaker = updatedSpeakers.firstOrNull { it.id == nextActiveSpeaker.id }
            ?: updatedSpeakers.firstOrNull { it.label == label }
            ?: nextActiveSpeaker

        val updatedState = current.copy(
            availableSpeakers = updatedSpeakers.map { speaker ->
                if (speaker.id == resolvedActiveSpeaker.id) resolvedActiveSpeaker else speaker
            },
            activeSpeaker = resolvedActiveSpeaker,
            speakerEditor = null,
            statusMessage = if (current.speakerLabelingEnabled) "Speaker: ${resolvedActiveSpeaker.label}" else "Speaker saved"
        )
        _uiState.value = updatedState
        persistCurrentSettings(updatedState)
    }

    /** Injects a partial transcript for the developer simulator. */
    fun simulateTranscriptPartial(text: String) {
        val current = _uiState.value
        val speaker = if (current.mode == SessionMode.SPEAK) SpeakerPresets.me else current.activeSpeaker
        _uiState.value = stateMachine.upsertLiveTranscript(
            state = current,
            mode = current.mode,
            speaker = speaker,
            sourceText = text,
            status = TranscriptStatus.PARTIAL,
            startedTimestampMillis = current.liveTranscript?.startedTimestampMillis ?: System.currentTimeMillis()
        )
    }

    /** Submits a completed transcript turn from either live capture or the simulator. */
    fun submitDemoTurn(text: String) {
        val current = _uiState.value
        if (text.isBlank()) return

        val (speaker, sourceLanguage, targetLanguage) = if (current.mode == SessionMode.SPEAK) {
            Triple(SpeakerPresets.me, current.languagePair.target, current.languagePair.source)
        } else {
            Triple(current.activeSpeaker, current.languagePair.source, current.languagePair.target)
        }

        processFinalTranscript(current.mode, speaker, sourceLanguage, targetLanguage, text)
    }

    /**
     * Routes text playback through the normal conversation turn pipeline.
     *
     * If listen mode is active, capture is paused while TTS plays and resumed
     * afterward without starting a new transcript chip.
     */
    fun speakText(text: String, language: AppLanguage) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val current = _uiState.value
            val wasListening = current.isListening
            val speakSpeaker = SpeakerTag("playback", "Playback", SpeakerRole.CUSTOM)
            val sourceLanguage = language
            val targetLanguage = language

            if (wasListening) {
                audioCaptureController.stopCapture(SessionMode.LISTEN)
                _uiState.value = _uiState.value.copy(
                    isListening = false,
                    statusMessage = "Playback paused listening"
                )
            } else {
                _uiState.value = current.copy(statusMessage = "Playing ${language.label} text")
            }

            runCatching {
                processTurnUseCase.execute(
                    speaker = speakSpeaker,
                    sourceText = text,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    synthesizeAudio = true
                )
            }.onSuccess { segment ->
                val statusMessage = if (segment.audioAvailable) {
                    "Playback finished"
                } else {
                    "No audio available"
                }
                finishPlayback(wasListening, statusMessage)
            }.onFailure { error ->
                finishPlayback(wasListening, "[playback] ${error.message ?: "failed"}")
            }
        }
    }

    /** Clears the saved transcript history from memory and storage. */
    fun clearTranscriptHistory() {
        _uiState.value = _uiState.value.copy(
            segments = emptyList(),
            liveTranscript = null,
            statusMessage = "Transcript cleared"
        )
        activeListeningSegmentId = null
        viewModelScope.launch {
            historyRepository.replaceAll(emptyList())
        }
    }

    /** Serializes the current transcript history for share/export. */
    fun transcriptExportText(): String {
        val segments = _uiState.value.segments
        if (segments.isEmpty()) return ""

        return buildString {
            appendLine("Språk transcript")
            appendLine("${_uiState.value.languagePair.source.label} → ${_uiState.value.languagePair.target.label}")
            appendLine()
            segments.forEach { segment ->
                val metadata = if (_uiState.value.speakerLabelingEnabled && segment.headingSpeakerLabel.isNotBlank()) {
                    "${segment.headingSpeakerLabel} · ${segment.sourceLanguage.label} → ${segment.targetLanguage.label} · ${segment.status.name.lowercase()}"
                } else {
                    "${segment.sourceLanguage.label} → ${segment.targetLanguage.label} · ${segment.status.name.lowercase()}"
                }
                appendLine(metadata)
                appendLine(segment.sourceText)
                appendLine(segment.translatedText)
                appendLine()
            }
        }.trimEnd()
    }

    private fun startAudioCapture(
        sessionMode: SessionMode,
        resetListeningSegment: Boolean = true
    ) {
        val current = _uiState.value
        val speaker = if (sessionMode == SessionMode.SPEAK) SpeakerPresets.me else current.activeSpeaker
        val sourceLanguage = if (sessionMode == SessionMode.SPEAK) {
            current.languagePair.target
        } else {
            current.languagePair.source
        }

        if (sessionMode == SessionMode.LISTEN && resetListeningSegment) {
            activeListeningSegmentId = null
        }
        _uiState.value = _uiState.value.copy(liveTranscript = null)

        audioCaptureController.startCapture(
            AudioCaptureRequest(
                sessionMode = sessionMode,
                speaker = speaker,
                sourceLanguage = sourceLanguage
            ),
            ::handleAudioCaptureEvent
        )
    }

    private fun finishPlayback(wasListening: Boolean, statusMessage: String) {
        _uiState.value = _uiState.value.copy(
            isListening = false,
            isSpeaking = false,
            statusMessage = statusMessage
        )
        if (
            wasListening &&
            _uiState.value.azureConfigReady &&
            _uiState.value.microphonePermissionGranted
        ) {
            startAudioCapture(SessionMode.LISTEN, resetListeningSegment = false)
        }
    }

    private fun pauseListeningForPlayback(sessionMode: SessionMode) {
        if (sessionMode == SessionMode.LISTEN && _uiState.value.isListening) {
            audioCaptureController.stopCapture(SessionMode.LISTEN)
            _uiState.value = _uiState.value.copy(
                isListening = false,
                statusMessage = "Playback paused listening"
            )
        }
    }

    private fun resumeListeningAfterPlayback(sessionMode: SessionMode) {
        if (
            sessionMode == SessionMode.LISTEN &&
            _uiState.value.azureConfigReady &&
            _uiState.value.microphonePermissionGranted
        ) {
            startAudioCapture(SessionMode.LISTEN, resetListeningSegment = false)
        }
    }

    private fun handleAudioCaptureEvent(event: AudioCaptureEvent) {
        when (event) {
            is AudioCaptureEvent.CaptureState -> {
                _uiState.value = when (event.sessionMode) {
                    SessionMode.LISTEN -> _uiState.value.copy(isListening = event.isCapturing)
                    SessionMode.SPEAK -> _uiState.value.copy(isSpeaking = event.isCapturing)
                }
            }
            is AudioCaptureEvent.Error -> {
                _uiState.value = _uiState.value.copy(statusMessage = event.message)
            }
            is AudioCaptureEvent.PartialTranscript -> {
                val targetLanguage = targetLanguageFor(event.sessionMode)
                _uiState.value = stateMachine.upsertLiveTranscript(
                    state = _uiState.value,
                    mode = event.sessionMode,
                    speaker = event.speaker,
                    sourceText = event.text,
                    status = TranscriptStatus.PARTIAL,
                    sourceLanguage = event.sourceLanguage,
                    targetLanguage = targetLanguage,
                    startedTimestampMillis = _uiState.value.liveTranscript?.startedTimestampMillis ?: System.currentTimeMillis()
                )
            }
            is AudioCaptureEvent.FinalTranscript -> {
                val targetLanguage = targetLanguageFor(event.sessionMode)
                _uiState.value = stateMachine.upsertLiveTranscript(
                    state = _uiState.value,
                    mode = event.sessionMode,
                    speaker = event.speaker,
                    sourceText = event.text,
                    status = TranscriptStatus.FINAL,
                    sourceLanguage = event.sourceLanguage,
                    targetLanguage = targetLanguage,
                    startedTimestampMillis = _uiState.value.liveTranscript?.startedTimestampMillis ?: System.currentTimeMillis()
                )
                processFinalTranscript(event.sessionMode, event.speaker, event.sourceLanguage, targetLanguage, event.text)
            }
        }
    }

    private fun targetLanguageFor(sessionMode: SessionMode): AppLanguage {
        val pair = _uiState.value.languagePair
        return if (sessionMode == SessionMode.SPEAK) pair.source else pair.target
    }

    private fun processFinalTranscript(
        sessionMode: SessionMode,
        speaker: SpeakerTag,
        sourceLanguage: AppLanguage,
        targetLanguage: AppLanguage,
        text: String
    ) {
        val now = System.currentTimeMillis()
        val pendingUpdate = appendPendingTranscript(
            sessionMode = sessionMode,
            speaker = speaker,
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage,
            sourceText = text,
            now = now
        )
        val synthesizeAudio = _uiState.value.outputMode == OutputMode.TEXT_AND_SPEECH

        viewModelScope.launch {
            runCatching {
                processTurnUseCase.execute(
                    speaker = speaker,
                    sourceText = text,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    synthesizeAudio = synthesizeAudio,
                    beforeAudioPlayback = {
                        pauseListeningForPlayback(sessionMode)
                    },
                    afterAudioPlayback = {
                        resumeListeningAfterPlayback(sessionMode)
                    }
                )
            }.onSuccess { segment ->
                val statusMessage = "Processed ${segment.speaker.label} turn"
                val updatedSegments = updatePendingTranscriptLine(
                    segmentId = pendingUpdate.segmentId,
                    lineIndex = pendingUpdate.lineIndex,
                    translatedText = segment.translatedText,
                    status = TranscriptStatus.FINAL,
                    audioAvailable = segment.audioAvailable,
                    endedTimestampMillis = maxOf(segment.endedTimestampMillis, pendingUpdate.timestampMillis)
                )
                historyRepository.replaceAll(updatedSegments)
                _uiState.value = _uiState.value.copy(
                    liveTranscript = null,
                    statusMessage = statusMessage
                )
            }.onFailure { error ->
                val failureText = error.message ?: "Failed to process turn"
                val updatedSegments = updatePendingTranscriptLine(
                    segmentId = pendingUpdate.segmentId,
                    lineIndex = pendingUpdate.lineIndex,
                    translatedText = failureText,
                    status = TranscriptStatus.FAILED,
                    audioAvailable = false,
                    endedTimestampMillis = now
                )
                historyRepository.replaceAll(updatedSegments)
                _uiState.value = _uiState.value.copy(
                    statusMessage = failureText
                )
            }
        }
    }

    private fun appendPendingTranscript(
        sessionMode: SessionMode,
        speaker: SpeakerTag,
        sourceLanguage: AppLanguage,
        targetLanguage: AppLanguage,
        sourceText: String,
        now: Long
    ): PendingTranscriptUpdate {
        val current = _uiState.value
        val shouldReuseListeningSegment = sessionMode == SessionMode.LISTEN && current.isListening
        val activeSegment = activeListeningSegmentId
            ?.let { segmentId -> current.segments.firstOrNull { it.id == segmentId } }
            ?.takeIf { shouldReuseListeningSegment }

        val pendingSegment = if (activeSegment == null) {
            TranscriptSegment(
                id = UUID.randomUUID().toString(),
                speaker = speaker,
                sourceLanguage = sourceLanguage,
                targetLanguage = targetLanguage,
                sourceText = sourceText,
                translatedText = TRANSLATING_LINE,
                status = TranscriptStatus.PROCESSING,
                timestampMillis = now,
                endedTimestampMillis = now,
                audioAvailable = false,
                headingSpeakerLabel = if (current.speakerLabelingEnabled) speaker.label else ""
            )
        } else {
            activeSegment.copy(
                sourceText = appendTranscriptLine(activeSegment.sourceText, sourceText),
                translatedText = appendTranscriptLine(activeSegment.translatedText, TRANSLATING_LINE),
                status = TranscriptStatus.PROCESSING,
                endedTimestampMillis = now
            )
        }
        val lineIndex = pendingSegment.sourceText.lineSequence().count() - 1
        val updatedSegments = if (activeSegment == null) {
            current.segments + pendingSegment
        } else {
            replaceSegment(current.segments, pendingSegment)
        }

        if (shouldReuseListeningSegment) {
            activeListeningSegmentId = pendingSegment.id
        }
        _uiState.value = current.copy(
            segments = updatedSegments,
            liveTranscript = null,
            statusMessage = "Translating ${speaker.label} turn"
        )
        return PendingTranscriptUpdate(
            segmentId = pendingSegment.id,
            lineIndex = lineIndex,
            timestampMillis = now
        )
    }

    private fun updatePendingTranscriptLine(
        segmentId: String,
        lineIndex: Int,
        translatedText: String,
        status: TranscriptStatus,
        audioAvailable: Boolean,
        endedTimestampMillis: Long
    ): List<TranscriptSegment> {
        val updatedSegments = _uiState.value.segments.map { segment ->
            if (segment.id != segmentId) {
                segment
            } else {
                val translatedLines = segment.translatedText.lines().toMutableList()
                if (lineIndex in translatedLines.indices) {
                    translatedLines[lineIndex] = translatedText
                }
                val hasPendingLines = translatedLines.any { it == TRANSLATING_LINE }
                segment.copy(
                    translatedText = translatedLines.joinToString("\n"),
                    status = if (hasPendingLines) TranscriptStatus.PROCESSING else status,
                    endedTimestampMillis = maxOf(segment.endedTimestampMillis, endedTimestampMillis),
                    audioAvailable = segment.audioAvailable || audioAvailable
                )
            }
        }
        _uiState.value = _uiState.value.copy(segments = updatedSegments)
        return updatedSegments
    }

    private fun replaceSegment(
        segments: List<TranscriptSegment>,
        replacement: TranscriptSegment
    ): List<TranscriptSegment> {
        return segments.map { segment ->
            if (segment.id == replacement.id) replacement else segment
        }
    }

    private fun appendTranscriptLine(existing: String, next: String): String {
        return if (existing.isBlank()) next else "$existing\n$next"
    }

    private data class PendingTranscriptUpdate(
        val segmentId: String,
        val lineIndex: Int,
        val timestampMillis: Long
    )

    private companion object {
        const val TRANSLATING_LINE = "Translating…"
    }

    private fun persistCurrentSettings(state: ConversationUiState = _uiState.value) {
        viewModelScope.launch {
            settingsPersistence.save(state.toPersistedSettings())
        }
    }

    private fun ConversationUiState.toPersistedSettings(): PersistedSettings {
        val existing = settingsPersistence.load()
        return PersistedSettings(
            azureConfig = existing.azureConfig,
            microphonePermissionGranted = microphonePermissionGranted,
            preferredOutputMode = outputMode,
            languagePair = languagePair,
            enabledLanguages = enabledLanguages,
            speakers = availableSpeakers,
            activeSpeakerId = activeSpeaker.id,
            speakerLabelingEnabled = speakerLabelingEnabled,
            transcriptionFontScale = existing.transcriptionFontScale,
            developerOptionsEnabled = existing.developerOptionsEnabled
        )
    }

    private suspend fun loadPersistedState() {
        val settings = settingsPersistence.load()
        val history = historyRepository.loadHistory()
        val enabledLanguages = settings.enabledLanguages.ifEmpty { AppLanguage.defaults }
        val languagePair = adjustLanguagePair(settings.languagePair, enabledLanguages)
        val activeSpeaker = resolveSpeaker(settings.activeSpeakerId, settings.speakers)
        val availableSpeakers = settings.speakers.map { speaker ->
            when {
                speaker.id == activeSpeaker.id -> activeSpeaker
                speaker.label == activeSpeaker.label -> activeSpeaker
                else -> speaker
            }
        }
        _uiState.value = _uiState.value.copy(
            outputMode = settings.preferredOutputMode,
            languagePair = languagePair,
            availableSourceLanguages = enabledLanguages,
            availableTargetLanguages = enabledLanguages,
            enabledLanguages = enabledLanguages,
            microphonePermissionGranted = settings.microphonePermissionGranted,
            azureConfigReady = settings.azureConfig.isReady(),
            activeSpeaker = activeSpeaker,
            availableSpeakers = availableSpeakers,
            speakerLabelingEnabled = settings.speakerLabelingEnabled,
            segments = history,
            statusMessage = initialStatusMessage(settings)
        )
    }

    private fun adjustLanguagePair(pair: LanguagePair, enabledLanguages: List<AppLanguage>): LanguagePair {
        val languages = enabledLanguages.ifEmpty { AppLanguage.defaults }
        val source = if (pair.source in languages) pair.source else languages.first()
        val target = if (pair.target in languages && pair.target != source) {
            pair.target
        } else {
            languages.firstOrNull { it != source } ?: source
        }
        return LanguagePair(source, target)
    }

    private fun resolveSpeaker(activeSpeakerId: String, speakers: List<SpeakerTag>): SpeakerTag {
        return speakers.firstOrNull { it.id == activeSpeakerId }
            ?: speakers.firstOrNull()
            ?: SpeakerPresets.speaker1
    }

    private fun logError(message: String, error: Throwable) {
        Log.e("SprakConversationVM", message, error)
    }

    private fun initialStatusMessage(settings: PersistedSettings): String {
        return when {
            !settings.azureConfig.isReady() -> "Azure configuration required"
            !settings.microphonePermissionGranted -> "Microphone permission required"
            else -> "Ready"
        }
    }
}
