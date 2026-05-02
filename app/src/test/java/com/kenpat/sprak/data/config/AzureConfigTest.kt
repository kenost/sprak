package com.kenpat.sprak.data.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AzureConfigTest {
    @Test
    fun isReady_returnsFalseWhenBlank() {
        assertFalse(AzureConfig().isReady())
    }

    @Test
    fun isReady_returnsTrueWhenAllFieldsPresent() {
        assertTrue(
            AzureConfig(
                speechKey = "speech",
                speechRegion = "westeurope",
                translatorKey = "translator",
                translatorRegion = "global"
            ).isReady()
        )
    }

    @Test
    fun withFallbacks_usesDefaultsForBlankFields() {
        val merged = AzureConfig(speechRegion = "northeurope").withFallbacks(
            AzureConfig(
                speechKey = "speech",
                speechRegion = "westeurope",
                translatorKey = "translator",
                translatorRegion = "global"
            )
        )

        assertEquals("speech", merged.speechKey)
        assertEquals("northeurope", merged.speechRegion)
        assertEquals("translator", merged.translatorKey)
        assertEquals("global", merged.translatorRegion)
    }
}
