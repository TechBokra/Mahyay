package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AdhkarCatalogTest {
    private val fixture = requireNotNull(javaClass.getResource("/fixtures/adhkar.json")).readText()

    @Test fun fixtureIsRejectedByThePublicReader() {
        val catalog = AdhkarCatalog.parse(fixture)
        val violations = ContentGuard(SourceRegistry.load()).violations(catalog.entries.map { it.text })
        assertEquals((0..2).map { Violation(it, "test-fixture", CommercialUse.Pending) }, violations)
        assertThrows(IllegalArgumentException::class.java) { AdhkarCatalog.forDisplay(fixture) }
        val mixed = fixture.replace("test-fixture", "tanzil").replaceFirst("tanzil", "unknown-source")
        assertThrows(IllegalArgumentException::class.java) { AdhkarCatalog.forDisplay(mixed) }
    }

    @Test fun parsesOrderedEntriesAndPreservesSectionOrder() {
        // Synthetic records exercise the existing allowed-source branch only in memory.
        val catalog = AdhkarCatalog.forDisplay(fixture.replace("test-fixture", "tanzil"))
        assertEquals(listOf("c1", "c2"), catalog.chapters.map { it.id })
        assertEquals(listOf("e1", "e2", "e3"), catalog.entries.map { it.id })
        assertEquals(listOf(1, 2, 3), catalog.entries.map { it.repetitions })
        assertEquals("fixture-1", catalog.entries.first().text.reference)
        assertNull(catalog.entries.first().audio)
        assertEquals("test-audio-2", catalog.entries[1].audio)
        assertEquals(5, catalog.sections.size)
        assertEquals(listOf("c2", "c1"), catalog.sections[AdhkarSection.EVENING])
    }

    @Test fun rejectsAmbiguousOrIncompleteRecords() {
        for ((key, bad) in listOf(
            "\"e1\"" to "\"e2\"", "\"id\": \"c1\"" to "\"id\": \"c2\"",
            "\"number\": 2" to "\"number\": 1", "\"order\": 2" to "\"order\": 1",
            "\"chapterNumber\": 2" to "\"chapterNumber\": 7", "\"MORNING\"" to "\"UNKNOWN\"",
            "\"repetitions\": 2" to "\"repetitions\": 0", "\"repetitions\": 2" to "\"repetitions\": \"2\"",
            "\"fixture-1\"" to "\" \"", "\"test-audio-2\"" to "false",
        )) {
            val changed = fixture.replaceFirst(key, bad)
            assertTrue(changed != fixture)
            assertThrows(IllegalArgumentException::class.java) { AdhkarCatalog.parse(changed) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            AdhkarCatalog.parse(fixture.replaceAfterLast("\"WAKING\":", "[\"missing\"]}}"))
        }
    }
}
