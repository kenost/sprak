package com.kenpat.sprak.ui

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.storage.InMemorySettingsPersistence
import com.kenpat.sprak.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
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
    fun microphonePermission_defaultsToFalse() {
        val vm = SettingsViewModel()
        dispatcher.scheduler.advanceUntilIdle()
        assertFalse(vm.uiState.value.microphonePermissionGranted)
        assertEquals(
            listOf("Speech key", "Speech region", "Translator key", "Translator region"),
            vm.uiState.value.missingAzureFields
        )
    }

    @Test
    fun setMicrophonePermission_updatesState() {
        val vm = SettingsViewModel()
        dispatcher.scheduler.advanceUntilIdle()
        vm.setMicrophonePermission(true)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.uiState.value.microphonePermissionGranted)
    }

    @Test
    fun updateAzureConfig_persistsConfiguration() {
        val persistence = InMemorySettingsPersistence()
        val vm = SettingsViewModel(persistence)
        dispatcher.scheduler.advanceUntilIdle()

        vm.updateAzureConfig(
            AzureConfig(
                speechKey = "speech",
                speechRegion = "westeurope",
                translatorKey = "translator",
                translatorRegion = "global"
            )
        )
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.isAzureConfigured)
        assertEquals(emptyList<String>(), vm.uiState.value.missingAzureFields)
        assertEquals("westeurope", runBlocking { persistence.load().azureConfig.speechRegion })
    }

    @Test
    fun updateAzureConfig_reportsOnlyMissingFields() {
        val vm = SettingsViewModel()
        dispatcher.scheduler.advanceUntilIdle()

        vm.updateAzureConfig(
            AzureConfig(
                speechKey = "speech",
                speechRegion = "westeurope",
                translatorKey = "",
                translatorRegion = ""
            )
        )
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(vm.uiState.value.isAzureConfigured)
        assertEquals(
            listOf("Translator key", "Translator region"),
            vm.uiState.value.missingAzureFields
        )
    }
}
