package com.kenpat.sprak.ui.screens.settings

import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.storage.InMemorySettingsPersistence
import com.kenpat.sprak.data.storage.PersistedSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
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
    fun setLanguagePair_updatesSelectedLanguages() = runTest {
        val persistence = InMemorySettingsPersistence()
        val vm = SettingsViewModel(persistence)
        advanceUntilIdle()

        vm.setLanguagePair(AppLanguage.ENGLISH, AppLanguage.SWEDISH)
        advanceUntilIdle()

        assertEquals(AppLanguage.ENGLISH, vm.uiState.value.languagePair.source)
        assertEquals(AppLanguage.SWEDISH, vm.uiState.value.languagePair.target)
        assertEquals(AppLanguage.ENGLISH, persistence.load().languagePair.source)
        assertEquals(AppLanguage.SWEDISH, persistence.load().languagePair.target)
    }

    @Test
    fun persistedLanguagePair_restoresOnInit() = runTest {
        val persistence = InMemorySettingsPersistence(
            PersistedSettings(languagePair = com.kenpat.sprak.data.model.LanguagePair(AppLanguage.FINNISH, AppLanguage.SWEDISH))
        )
        val vm = SettingsViewModel(persistence)
        advanceUntilIdle()

        assertEquals(AppLanguage.FINNISH, vm.uiState.value.languagePair.source)
        assertEquals(AppLanguage.SWEDISH, vm.uiState.value.languagePair.target)
    }

    @Test
    fun togglingEnabledLanguages_updatesPersistence() = runTest {
        val persistence = InMemorySettingsPersistence()
        val vm = SettingsViewModel(persistence)
        advanceUntilIdle()

        vm.toggleEnabledLanguage(AppLanguage.fromCode("ja"), true)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.enabledLanguages.contains(AppLanguage.fromCode("ja")))
        assertEquals(true, persistence.load().enabledLanguages.contains(AppLanguage.fromCode("ja")))
    }

    @Test
    fun speakerLabelingEnabled_persistsAndRestores() = runTest {
        val persistence = InMemorySettingsPersistence()
        val vm = SettingsViewModel(persistence)
        advanceUntilIdle()

        vm.setSpeakerLabelingEnabled(true)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.speakerLabelingEnabled)
        assertEquals(true, persistence.load().speakerLabelingEnabled)

        val restarted = SettingsViewModel(persistence)
        advanceUntilIdle()

        assertEquals(true, restarted.uiState.value.speakerLabelingEnabled)
    }
}
