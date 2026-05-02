package com.kenpat.sprak.data.storage

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPersistenceTest {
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
            speakers = listOf(
                SpeakerTag("thai_a", "Nok", SpeakerRole.THAI_A),
                SpeakerTag("custom-1", "Hotel desk", SpeakerRole.CUSTOM)
            ),
            activeSpeakerId = "thai_b"
        )

        store.save(settings)
        val loaded = store.load()

        assertEquals("westeurope", loaded.azureConfig.speechRegion)
        assertTrue(loaded.microphonePermissionGranted)
        assertEquals(com.kenpat.sprak.data.model.OutputMode.TEXT_AND_SPEECH, loaded.preferredOutputMode)
        assertEquals(LanguagePair(AppLanguage.THAI, AppLanguage.SWEDISH), loaded.languagePair)
        assertEquals("Hotel desk", loaded.speakers.last().label)
        assertEquals("thai_b", loaded.activeSpeakerId)
    }
}
