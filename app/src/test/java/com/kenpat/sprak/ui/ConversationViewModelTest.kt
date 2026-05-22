package com.kenpat.sprak.ui

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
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
    fun mainPagePersistence_preservesSettingsPageLanguageOptionsAndOtherSettings() {
        val bulgarian = AppLanguage.fromCode("bg")
        val italian = AppLanguage.fromCode("it")
        val customSpeaker = SpeakerTag("custom-1", "Guide", SpeakerRole.CUSTOM)
        val persistence = InMemorySettingsPersistence(
            readySettings().copy(
                preferredOutputMode = OutputMode.TEXT_ONLY,
                enabledLanguages = listOf(bulgarian, italian),
                languagePair = LanguagePair(bulgarian, italian),
                speakers = SpeakerPresets.defaultRemoteSpeakers + customSpeaker,
                activeSpeakerId = customSpeaker.id,
                speakerLabelingEnabled = true,
                transcriptionFontScale = 1.25f,
                developerOptionsEnabled = true
            )
        )
        val vm = ConversationViewModel(settingsPersistence = persistence)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onOutputModeChanged(OutputMode.TEXT_AND_SPEECH)
        dispatcher.scheduler.advanceUntilIdle()

        val persisted = persistence.load()
        assertEquals(listOf(bulgarian, italian), persisted.enabledLanguages)
        assertEquals(LanguagePair(bulgarian, italian), persisted.languagePair)
        assertEquals(OutputMode.TEXT_AND_SPEECH, persisted.preferredOutputMode)
        assertEquals(customSpeaker.id, persisted.activeSpeakerId)
        assertEquals(true, persisted.speakerLabelingEnabled)
        assertEquals("Guide", persisted.speakers.last().label)
        assertEquals(1.25f, persisted.transcriptionFontScale, 0.001f)
        assertTrue(persisted.developerOptionsEnabled)
    }

    @Test
    fun startup_adjustsPersistedLanguagePairToEnabledLanguages() {
        val bulgarian = AppLanguage.fromCode("bg")
        val italian = AppLanguage.fromCode("it")
        val vm = ConversationViewModel(
            settingsPersistence = InMemorySettingsPersistence(
                readySettings().copy(
                    enabledLanguages = listOf(bulgarian, italian),
                    languagePair = LanguagePair(AppLanguage.THAI, AppLanguage.ENGLISH)
                )
            )
        )
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(LanguagePair(bulgarian, italian), vm.uiState.value.languagePair)
    }

    @Test
    fun reloadPersistedSettings_appliesSettingsPageLanguageChanges() {
        val persistence = InMemorySettingsPersistence(readySettings())
        val vm = ConversationViewModel(settingsPersistence = persistence)
        dispatcher.scheduler.advanceUntilIdle()
        val bulgarian = AppLanguage.fromCode("bg")
        val italian = AppLanguage.fromCode("it")

        persistence.save(
            persistence.load().copy(
                enabledLanguages = listOf(bulgarian, italian),
                languagePair = LanguagePair(bulgarian, italian)
            )
        )
        vm.reloadPersistedSettings()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(bulgarian, italian), vm.uiState.value.availableSourceLanguages)
        assertEquals(LanguagePair(bulgarian, italian), vm.uiState.value.languagePair)
    }

    @Test
    fun startup_restoresSpeakerLabelingSetting() {
        val vm = ConversationViewModel(
            settingsPersistence = InMemorySettingsPersistence(
                readySettings().copy(speakerLabelingEnabled = true)
            )
        )
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.speakerLabelingEnabled)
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
