package com.kenpat.sprak.data.storage

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import kotlinx.coroutines.test.runTest
import com.kenpat.sprak.ui.screens.ConversationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsPersistenceTest {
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
    fun saveAndLoad_roundTripsSettings() = runTest {
        val store = InMemorySettingsPersistence()
        val settings = PersistedSettings(
            azureConfig = AzureConfig(
                speechKey = "speech",
                speechRegion = "westeurope",
                translatorKey = "translator",
                translatorRegion = "global"
            ),
            microphonePermissionGranted = true,
            preferredOutputMode = com.kenpat.sprak.data.model.OutputMode.TEXT_AND_SPEECH,
            languagePair = LanguagePair(AppLanguage.THAI, AppLanguage.SWEDISH),
            enabledLanguages = listOf(AppLanguage.THAI, AppLanguage.ENGLISH, AppLanguage.SWEDISH),
            speakers = listOf(
                SpeakerTag("thai_a", "Nok", SpeakerRole.SPEAKER_1),
                SpeakerTag("custom-1", "Hotel desk", SpeakerRole.CUSTOM)
            ),
            activeSpeakerId = "thai_b",
            developerOptionsEnabled = true
        )

        store.save(settings)
        val loaded = store.load()

        assertEquals("westeurope", loaded.azureConfig.speechRegion)
        assertTrue(loaded.microphonePermissionGranted)
        assertEquals(com.kenpat.sprak.data.model.OutputMode.TEXT_AND_SPEECH, loaded.preferredOutputMode)
        assertEquals(LanguagePair(AppLanguage.THAI, AppLanguage.SWEDISH), loaded.languagePair)
        assertEquals(listOf(AppLanguage.THAI, AppLanguage.ENGLISH, AppLanguage.SWEDISH), loaded.enabledLanguages)
        assertEquals("Hotel desk", loaded.speakers.last().label)
        assertEquals("thai_b", loaded.activeSpeakerId)
        assertTrue(loaded.developerOptionsEnabled)
    }

    @Test
    fun editedSpeakerName_isPersistedAcrossRestart() = runTest {
        val store = InMemorySettingsPersistence()
        val vm = ConversationViewModel(settingsPersistence = store)
        dispatcher.scheduler.advanceUntilIdle()

        vm.openCreateSpeaker()
        vm.updateSpeakerDraft("Market vendor")
        vm.saveSpeakerDraft()
        dispatcher.scheduler.advanceUntilIdle()

        val restarted = ConversationViewModel(settingsPersistence = store)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(restarted.uiState.value.availableSpeakers.any { it.label == "Market vendor" })
    }

    @Test
    fun outputMode_isPersistedAcrossRestart() = runTest {
        val store = InMemorySettingsPersistence()
        val vm = ConversationViewModel(settingsPersistence = store)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onOutputModeChanged(com.kenpat.sprak.data.model.OutputMode.TEXT_AND_SPEECH)
        dispatcher.scheduler.advanceUntilIdle()

        val restarted = ConversationViewModel(settingsPersistence = store)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(
            com.kenpat.sprak.data.model.OutputMode.TEXT_AND_SPEECH,
            restarted.uiState.value.outputMode
        )
    }
}
