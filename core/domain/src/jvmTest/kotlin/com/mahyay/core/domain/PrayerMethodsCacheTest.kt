package com.mahyay.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerMethodsCacheTest {
    private val empty = """{"schema":1,"version":"2026-12-22.1","countries":{}}"""
    private val next = """{"schema":1,"version":"2026-12-23.1","countries":{}}"""

    @Test fun parsesValidAndRejectsBroken() {
        assertEquals("2026-12-22.1", PrayerMethodsCache.parse(empty)?.version)
        assertNull(PrayerMethodsCache.parse("{oops"))
        assertNull(PrayerMethodsCache.parse(null))
    }

    @Test fun storesOnlyValidNewVersions() {
        assertTrue(PrayerMethodsCache.shouldStore(null, empty))
        assertFalse(PrayerMethodsCache.shouldStore(empty, empty))
        assertTrue(PrayerMethodsCache.shouldStore(empty, next))
        assertFalse(PrayerMethodsCache.shouldStore(empty, "<html>404</html>"))
    }

    @Test fun bundledHostedFileIsValidAndChangesNothing() {
        val text = java.io.File("../../webApp/src/wasmJsMain/resources/config/prayer-methods.json").readText()
        val config = PrayerMethodsReader.read(text)
        assertTrue(config.warnings.isEmpty())
        assertTrue(config.config!!.countries.isEmpty())
    }
}
