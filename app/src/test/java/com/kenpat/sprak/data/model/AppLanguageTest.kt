package com.kenpat.sprak.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test
    fun fromCode_acceptsIsoCodesAndLegacyEnumNamesCaseInsensitively() {
        assertEquals(AppLanguage.SWEDISH, AppLanguage.fromCode("sv"))
        assertEquals(AppLanguage.SWEDISH, AppLanguage.fromCode(" SWEDISH "))
        assertEquals(AppLanguage.FINNISH, AppLanguage.valueOf("fI"))
    }

    @Test
    fun fromCode_fallsBackToThaiForMissingOrUnknownValues() {
        assertEquals(AppLanguage.THAI, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.THAI, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.THAI, AppLanguage.fromCode("unknown"))
    }
}
