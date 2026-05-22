package com.kenpat.sprak.ui

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.TranscriptStatus
import com.kenpat.sprak.data.service.AudioPlaybackController
import com.kenpat.sprak.data.storage.InMemorySettingsPersistence
import com.kenpat.sprak.data.storage.PersistedSettings
import com.kenpat.sprak.ui.screens.ConversationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class RecordingPlaybackController : AudioPlaybackController {
        var plays = 0
        override suspend fun play(audioBytes: ByteArray, fileExtension: String) {
            plays += 1
        }

        override suspend fun stop() = Unit
    }

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun speakerSelection_updatesState() {
        val vm = ConversationViewModel()
        dispatcher.scheduler.advanceUntilIdle()
        vm.onSpeakerSelected(SpeakerPresets.speaker2)
        assertEquals(SpeakerPresets.speaker2, vm.uiState.value.activeSpeaker)
    }

    @Test
    fun listeningToggle_requiresPermissionUntilGranted() {
        val vm = ConversationViewModel(settingsPersistence = InMemorySettingsPersistence(readySettings()))
        dispatcher.scheduler.advanceUntilIdle()
        vm.syncMicrophonePermission(false)
        vm.onToggleListening()
        assertFalse(vm.uiState.value.isListening)

        vm.syncMicrophonePermission(true)
        vm.onToggleListening()
        assertTrue(vm.uiState.value.isListening)
    }

    @Test
    fun outputMode_updatesState() {
        val vm = ConversationViewModel()
        dispatcher.scheduler.advanceUntilIdle()
        vm.onOutputModeChanged(OutputMode.TEXT_AND_SPEECH)
        assertEquals(OutputMode.TEXT_AND_SPEECH, vm.uiState.value.outputMode)
    }

    @Test
    fun startup_usesPersistedEnabledLanguagesForMainDropdowns() {
        val bulgarian = AppLanguage.fromCode("bg")
        val italian = AppLanguage.fromCode("it")
        val vm = ConversationViewModel(
            settingsPersistence = InMemorySettingsPersistence(
                readySettings().copy(
                    enabledLanguages = listOf(bulgarian, italian),
                    languagePair = com.kenpat.sprak.data.model.LanguagePair(bulgarian, italian)
                )
            )
        )
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(bulgarian, italian), vm.uiState.value.availableSourceLanguages)
        assertEquals(listOf(bulgarian, italian), vm.uiState.value.availableTargetLanguages)
        assertEquals(bulgarian, vm.uiState.value.languagePair.source)
        assertEquals(italian, vm.uiState.value.languagePair.target)
        assertEquals(listOf(bulgarian, italian), vm.uiState.value.enabledLanguages)
    }

    @Test
    fun createSpeaker_addsCustomSpeaker() {
        val vm = ConversationViewModel()
        dispatcher.scheduler.advanceUntilIdle()
        vm.openCreateSpeaker()
        vm.updateSpeakerDraft("Market vendor")
        vm.saveSpeakerDraft()

        assertTrue(vm.uiState.value.availableSpeakers.any { it.label == "Market vendor" })
        assertEquals("Market vendor", vm.uiState.value.activeSpeaker.label)
    }

    @Test
    fun partialTranscript_updatesLiveTranscript() {
        val vm = ConversationViewModel()
        dispatcher.scheduler.advanceUntilIdle()
        vm.simulateTranscriptPartial("Sawat")

        assertEquals("Sawat", vm.uiState.value.liveTranscript?.sourceText)
        assertEquals(TranscriptStatus.PARTIAL, vm.uiState.value.liveTranscript?.status)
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
