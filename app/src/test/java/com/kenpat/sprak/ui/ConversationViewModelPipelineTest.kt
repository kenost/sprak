package com.kenpat.sprak.ui

import com.kenpat.sprak.data.audio.AudioCaptureController
import com.kenpat.sprak.data.audio.AudioCaptureEvent
import com.kenpat.sprak.data.audio.AudioCaptureRequest
import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SessionMode
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptStatus
import com.kenpat.sprak.data.service.AzureConversationService
import com.kenpat.sprak.data.service.TranslationRequest
import com.kenpat.sprak.data.service.TranslationResult
import com.kenpat.sprak.data.storage.InMemoryConversationHistoryRepository
import com.kenpat.sprak.data.storage.InMemorySettingsPersistence
import com.kenpat.sprak.data.storage.PersistedSettings
import com.kenpat.sprak.domain.ProcessConversationTurnUseCase
import com.kenpat.sprak.ui.screens.ConversationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationViewModelPipelineTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun submitDemoTurn_appendsTranslatedSegment() = runTest {
        val historyRepository = InMemoryConversationHistoryRepository()
        val vm = ConversationViewModel(historyRepository = historyRepository)
        advanceUntilIdle()

        vm.simulateTranscriptPartial("Hello")
        vm.submitDemoTurn("Hello")

        assertEquals(TranscriptStatus.PROCESSING, vm.uiState.value.segments.first().status)
        assertEquals("Translating…", vm.uiState.value.segments.first().translatedText)

        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.segments.size)
        assertEquals(TranscriptStatus.FINAL, vm.uiState.value.segments.first().status)
        assertEquals("[stub:en] Hello", vm.uiState.value.segments.first().translatedText)
        assertNull(vm.uiState.value.liveTranscript)
        assertEquals(1, historyRepository.loadHistory().size)
    }

    @Test
    fun pushToTalk_finalizesIntoReverseLanguageDirection() = runTest {
        val vm = ConversationViewModel(
            settingsPersistence = InMemorySettingsPersistence(
                readySettings().copy(preferredOutputMode = OutputMode.TEXT_ONLY)
            )
        )
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onPushToTalkStart()
        vm.simulateTranscriptPartial("Hello")
        vm.onPushToTalkStop()
        vm.submitDemoTurn("Hello")
        advanceUntilIdle()

        assertEquals(SpeakerPresets.me, vm.uiState.value.segments.first().speaker)
        assertEquals("[stub:th] Hello", vm.uiState.value.segments.first().translatedText)
    }

    @Test
    fun audioCaptureFinalTranscript_processesTurn() = runTest {
        val audioCapture = ScriptedAudioCaptureController("สวัสดี")
        val vm = ConversationViewModel(
            audioCaptureController = audioCapture,
            settingsPersistence = InMemorySettingsPersistence(readySettings())
        )
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.segments.size)
        assertEquals(SessionMode.LISTEN, audioCapture.lastStartedMode)
        assertEquals("[stub:en] สวัสดี", vm.uiState.value.segments.first().translatedText)
    }

    @Test
    fun listeningSession_keepsFinalTranscriptsInOneSegmentUntilStopped() = runTest {
        val historyRepository = InMemoryConversationHistoryRepository()
        val audioCapture = MultiFinalAudioCaptureController(listOf("สวัสดี", "ขอบคุณ"))
        val vm = ConversationViewModel(
            audioCaptureController = audioCapture,
            historyRepository = historyRepository,
            settingsPersistence = InMemorySettingsPersistence(readySettings())
        )
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.segments.size)
        assertEquals("สวัสดี\nขอบคุณ", vm.uiState.value.segments.first().sourceText)
        assertEquals("[stub:en] สวัสดี\n[stub:en] ขอบคุณ", vm.uiState.value.segments.first().translatedText)
        assertEquals(TranscriptStatus.FINAL, vm.uiState.value.segments.first().status)
        assertEquals(1, historyRepository.loadHistory().size)

        vm.onToggleListening()
        vm.onToggleListening()
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.segments.size)
    }

    @Test
    fun revokingMicrophonePermission_stopsActiveCaptureModes() = runTest {
        val audioCapture = RecordingAudioCaptureController()
        val vm = ConversationViewModel(
            audioCaptureController = audioCapture,
            settingsPersistence = InMemorySettingsPersistence(readySettings())
        )
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()
        vm.syncMicrophonePermission(false)
        advanceUntilIdle()

        assertEquals(listOf(SessionMode.LISTEN, SessionMode.SPEAK), audioCapture.stoppedModes)
        assertEquals(false, vm.uiState.value.isListening)
        assertEquals(false, vm.uiState.value.isSpeaking)
    }

    @Test
    fun listening_requiresAzureConfigReady() = runTest {
        val audioCapture = RecordingAudioCaptureController()
        val vm = ConversationViewModel(audioCaptureController = audioCapture)
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()

        assertEquals(false, vm.uiState.value.isListening)
        assertEquals("Azure configuration required", vm.uiState.value.statusMessage)
        assertEquals(null, audioCapture.lastStartedMode)
    }

    @Test
    fun clearingAzureConfig_stopsActiveCaptureModes() = runTest {
        val audioCapture = RecordingAudioCaptureController()
        val vm = ConversationViewModel(
            audioCaptureController = audioCapture,
            settingsPersistence = InMemorySettingsPersistence(readySettings())
        )
        advanceUntilIdle()

        vm.onToggleListening()
        vm.syncAzureConfigReady(false)

        assertEquals(false, vm.uiState.value.isListening)
        assertEquals(false, vm.uiState.value.isSpeaking)
        assertEquals("Azure configuration required", vm.uiState.value.statusMessage)
        assertEquals(listOf(SessionMode.LISTEN, SessionMode.SPEAK), audioCapture.stoppedModes)
    }

    @Test
    fun changingTargetLanguage_affectsListenTranslationDirection() = runTest {
        val vm = ConversationViewModel()
        advanceUntilIdle()

        vm.onTargetLanguageChanged(AppLanguage.SWEDISH)
        vm.submitDemoTurn("สวัสดี")
        advanceUntilIdle()

        assertEquals(AppLanguage.SWEDISH, vm.uiState.value.languagePair.target)
        assertEquals("[stub:sv] สวัสดี", vm.uiState.value.segments.first().translatedText)
    }

    @Test
    fun failedProcessingTurn_persistsFailedSegment() = runTest {
        val historyRepository = InMemoryConversationHistoryRepository()
        val vm = ConversationViewModel(
            processTurnUseCase = ProcessConversationTurnUseCase(FailingConversationService()),
            historyRepository = historyRepository
        )
        advanceUntilIdle()

        vm.submitDemoTurn("Hello")
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.segments.size)
        assertEquals(TranscriptStatus.FAILED, vm.uiState.value.segments.first().status)
        assertEquals("translator unavailable", vm.uiState.value.segments.first().translatedText)
        assertEquals("translator unavailable", vm.uiState.value.statusMessage)
        assertEquals(1, historyRepository.loadHistory().size)
        assertEquals(TranscriptStatus.FAILED, historyRepository.loadHistory().first().status)
    }

    @Test
    fun clearTranscriptHistory_removesUiAndPersistedSegments() = runTest {
        val historyRepository = InMemoryConversationHistoryRepository()
        val vm = ConversationViewModel(historyRepository = historyRepository)
        advanceUntilIdle()

        vm.submitDemoTurn("Hello")
        advanceUntilIdle()
        vm.clearTranscriptHistory()
        advanceUntilIdle()

        assertEquals(emptyList<com.kenpat.sprak.data.model.TranscriptSegment>(), vm.uiState.value.segments)
        assertEquals(emptyList<com.kenpat.sprak.data.model.TranscriptSegment>(), historyRepository.loadHistory())
        assertEquals("Transcript cleared", vm.uiState.value.statusMessage)
    }

    @Test
    fun transcriptExportText_formatsCompletedSegments() = runTest {
        val vm = ConversationViewModel()
        advanceUntilIdle()

        vm.submitDemoTurn("Hello")
        advanceUntilIdle()

        val exportText = vm.transcriptExportText()

        assertEquals(true, exportText.contains("Språk transcript"))
        assertEquals(true, exportText.contains("Thai → English"))
        assertEquals(false, exportText.contains("Spkr 1 · Thai → English · final"))
        assertEquals(true, exportText.contains("[stub:en] Hello"))
        assertEquals("", vm.uiState.value.segments.first().headingSpeakerLabel)
    }

    @Test
    fun transcriptExportText_includesSpeakerWhenLabelingEnabled() = runTest {
        val vm = ConversationViewModel(
            settingsPersistence = InMemorySettingsPersistence(
                readySettings().copy(speakerLabelingEnabled = true)
            )
        )
        advanceUntilIdle()

        vm.submitDemoTurn("Hello")
        advanceUntilIdle()

        val exportText = vm.transcriptExportText()

        assertEquals(true, exportText.contains("Spkr 1 · Thai → English · final"))
        assertEquals("Spkr 1", vm.uiState.value.segments.first().headingSpeakerLabel)
    }

    @Test
    fun speakText_pausesListeningAndResumesCapture() = runTest {
        val audioCapture = RecordingAudioCaptureController()
        val vm = ConversationViewModel(
            audioCaptureController = audioCapture,
            settingsPersistence = InMemorySettingsPersistence(readySettings())
        )
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()
        advanceUntilIdle()

        vm.speakText("Hello", AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(listOf(SessionMode.LISTEN), audioCapture.stoppedModes)
        assertEquals(listOf(SessionMode.LISTEN, SessionMode.LISTEN), audioCapture.startedModes)
        assertEquals(true, vm.uiState.value.isListening)
        assertEquals(true, vm.uiState.value.statusMessage.isNotBlank())
    }

    @Test
    fun playbackResume_keepsListeningTranscriptsInSameSegment() = runTest {
        val historyRepository = InMemoryConversationHistoryRepository()
        val audioCapture = SequentialFinalAudioCaptureController(listOf("สวัสดี", "ขอบคุณ"))
        val vm = ConversationViewModel(
            audioCaptureController = audioCapture,
            historyRepository = historyRepository,
            settingsPersistence = InMemorySettingsPersistence(readySettings())
        )
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()
        advanceUntilIdle()

        vm.speakText("Hello", AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(listOf(SessionMode.LISTEN), audioCapture.stoppedModes)
        assertEquals(listOf(SessionMode.LISTEN, SessionMode.LISTEN), audioCapture.startedModes)
        assertEquals(1, vm.uiState.value.segments.size)
        assertEquals("สวัสดี\nขอบคุณ", vm.uiState.value.segments.first().sourceText)
        assertEquals("[stub:en] สวัสดี\n[stub:en] ขอบคุณ", vm.uiState.value.segments.first().translatedText)
        assertEquals(1, historyRepository.loadHistory().size)
    }

    @Test
    fun textAndSpeechTurn_pausesListeningDuringAutomaticPlayback() = runTest {
        val historyRepository = InMemoryConversationHistoryRepository()
        val audioCapture = SequentialFinalAudioCaptureController(listOf("สวัสดี", "ขอบคุณ"))
        val vm = ConversationViewModel(
            audioCaptureController = audioCapture,
            historyRepository = historyRepository,
            settingsPersistence = InMemorySettingsPersistence(
                readySettings().copy(preferredOutputMode = OutputMode.TEXT_AND_SPEECH)
            )
        )
        advanceUntilIdle()

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()
        advanceUntilIdle()

        assertEquals(listOf(SessionMode.LISTEN, SessionMode.LISTEN), audioCapture.stoppedModes)
        assertEquals(listOf(SessionMode.LISTEN, SessionMode.LISTEN, SessionMode.LISTEN), audioCapture.startedModes)
        assertEquals(true, vm.uiState.value.isListening)
        assertEquals(1, vm.uiState.value.segments.size)
        assertEquals("สวัสดี\nขอบคุณ", vm.uiState.value.segments.first().sourceText)
        assertEquals("[stub:en] สวัสดี\n[stub:en] ขอบคุณ", vm.uiState.value.segments.first().translatedText)
        assertEquals(1, historyRepository.loadHistory().size)
    }

    @Test
    fun persistedSpeakers_restoreAvailableAndActiveSpeaker() = runTest {
        val customSpeaker = SpeakerTag("custom-1", "Reception", SpeakerRole.CUSTOM)
        val vm = ConversationViewModel(
            settingsPersistence = InMemorySettingsPersistence(
                readySettings().copy(
                    speakers = SpeakerPresets.defaultRemoteSpeakers + customSpeaker,
                    activeSpeakerId = customSpeaker.id
                )
            )
        )
        advanceUntilIdle()

        assertEquals(customSpeaker, vm.uiState.value.activeSpeaker)
        assertEquals(customSpeaker, vm.uiState.value.availableSpeakers.last())
    }

    @Test
    fun deleteSelectedSpeaker_removesCustomSpeakerAndPersistsFallback() = runTest {
        val customSpeaker = SpeakerTag("custom-1", "Reception", SpeakerRole.CUSTOM)
        val settingsPersistence = InMemorySettingsPersistence(
            readySettings().copy(
                speakers = SpeakerPresets.defaultRemoteSpeakers + customSpeaker,
                activeSpeakerId = customSpeaker.id
            )
        )
        val vm = ConversationViewModel(settingsPersistence = settingsPersistence)
        advanceUntilIdle()

        vm.deleteSelectedSpeaker()
        advanceUntilIdle()

        assertEquals(SpeakerPresets.speaker1, vm.uiState.value.activeSpeaker)
        assertEquals(false, vm.uiState.value.availableSpeakers.contains(customSpeaker))
        assertEquals(SpeakerPresets.speaker1.id, settingsPersistence.load().activeSpeakerId)
        assertEquals(false, settingsPersistence.load().speakers.contains(customSpeaker))
    }

    @Test
    fun deleteSelectedSpeaker_keepsDefaultSpeakers() = runTest {
        val vm = ConversationViewModel(settingsPersistence = InMemorySettingsPersistence(readySettings()))
        advanceUntilIdle()

        vm.deleteSelectedSpeaker()

        assertEquals(SpeakerPresets.speaker1, vm.uiState.value.activeSpeaker)
        assertEquals(SpeakerPresets.defaultRemoteSpeakers, vm.uiState.value.availableSpeakers)
        assertEquals("Default speakers cannot be deleted", vm.uiState.value.statusMessage)
    }

    @Test
    fun saveSpeakerDraft_rejectsDuplicateSpeakerNames() = runTest {
        val vm = ConversationViewModel(settingsPersistence = InMemorySettingsPersistence(readySettings()))
        advanceUntilIdle()

        vm.openCreateSpeaker()
        vm.updateSpeakerDraft("Spkr 1")
        vm.saveSpeakerDraft()

        assertEquals(SpeakerPresets.defaultRemoteSpeakers, vm.uiState.value.availableSpeakers)
        assertEquals("Speaker name already exists", vm.uiState.value.statusMessage)
    }

    private class ScriptedAudioCaptureController(
        private val finalText: String
    ) : AudioCaptureController {
        var lastStartedMode: SessionMode? = null

        override fun startCapture(request: AudioCaptureRequest, onEvent: (AudioCaptureEvent) -> Unit) {
            lastStartedMode = request.sessionMode
            onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, true))
            onEvent(
                AudioCaptureEvent.FinalTranscript(
                    sessionMode = request.sessionMode,
                    speaker = request.speaker,
                    sourceLanguage = request.sourceLanguage,
                    text = finalText
                )
            )
        }

        override fun stopCapture(sessionMode: SessionMode) = Unit
    }

    private class MultiFinalAudioCaptureController(
        private val finalTexts: List<String>
    ) : AudioCaptureController {
        var lastStartedMode: SessionMode? = null

        override fun startCapture(request: AudioCaptureRequest, onEvent: (AudioCaptureEvent) -> Unit) {
            lastStartedMode = request.sessionMode
            onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, true))
            finalTexts.forEach { finalText ->
                onEvent(
                    AudioCaptureEvent.FinalTranscript(
                        sessionMode = request.sessionMode,
                        speaker = request.speaker,
                        sourceLanguage = request.sourceLanguage,
                        text = finalText
                    )
                )
            }
        }

        override fun stopCapture(sessionMode: SessionMode) = Unit
    }

    private class SequentialFinalAudioCaptureController(
        private val finalTexts: List<String>
    ) : AudioCaptureController {
        val stoppedModes = mutableListOf<SessionMode>()
        val startedModes = mutableListOf<SessionMode>()
        private var startIndex = 0

        override fun startCapture(request: AudioCaptureRequest, onEvent: (AudioCaptureEvent) -> Unit) {
            startedModes += request.sessionMode
            onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, true))
            finalTexts.getOrNull(startIndex)?.let { finalText ->
                startIndex += 1
                onEvent(
                    AudioCaptureEvent.FinalTranscript(
                        sessionMode = request.sessionMode,
                        speaker = request.speaker,
                        sourceLanguage = request.sourceLanguage,
                        text = finalText
                    )
                )
            }
        }

        override fun stopCapture(sessionMode: SessionMode) {
            stoppedModes += sessionMode
        }
    }

    private class RecordingAudioCaptureController : AudioCaptureController {
        val stoppedModes = mutableListOf<SessionMode>()
        val startedModes = mutableListOf<SessionMode>()
        var lastStartedMode: SessionMode? = null

        val startCount: Int
            get() = startedModes.size

        override fun startCapture(request: AudioCaptureRequest, onEvent: (AudioCaptureEvent) -> Unit) {
            lastStartedMode = request.sessionMode
            startedModes += request.sessionMode
            onEvent(AudioCaptureEvent.CaptureState(request.sessionMode, true))
        }

        override fun stopCapture(sessionMode: SessionMode) {
            stoppedModes += sessionMode
        }
    }

    private class FailingConversationService : AzureConversationService {
        override suspend fun translateText(request: TranslationRequest): TranslationResult {
            error("translator unavailable")
        }

        override suspend fun synthesizeSpeech(text: String, language: AppLanguage): ByteArray = ByteArray(0)
    }

    private fun readySettings() = PersistedSettings(
        azureConfig = AzureConfig(
            speechKey = "speech",
            speechRegion = "westeurope",
            translatorKey = "translator",
            translatorRegion = "global"
        ),
        microphonePermissionGranted = true
    )
}
