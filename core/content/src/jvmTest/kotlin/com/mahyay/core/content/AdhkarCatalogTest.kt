package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import kotlinx.serialization.json.*
import org.junit.Test

class AdhkarCatalogTest {
    private val fixture = requireNotNull(javaClass.getResource("/fixtures/adhkar.json")).readText()

    @Test fun fixtureIsRejectedByThePublicReader() {
        val catalog = AdhkarCatalog.parse(fixture)
        val violations = ContentGuard(SourceRegistry.load()).violations(catalog.entries.map { it.text })
        assertEquals((0..2).map { Violation(it, "test-fixture", CommercialUse.Pending) }, violations)
        assertThrows(IllegalArgumentException::class.java) { AdhkarCatalog.forDisplay(fixture) }
        val unknown = fixture.replace("test-fixture", "unknown-source")
        assertThrows(IllegalArgumentException::class.java) { AdhkarCatalog.forDisplay(unknown) }
    }

    @Test fun parsesOrderedEntriesAndPreservesSectionOrder() {
        val catalog = AdhkarCatalog.parse(fixture)
        assertEquals(listOf("c1", "c2"), catalog.chapters.map { it.id })
        assertEquals(listOf("e1", "e2", "e3"), catalog.entries.map { it.id })
        assertEquals(listOf(1, 2, 3), catalog.entries.map { it.repetitions })
        assertEquals("fixture-1", catalog.entries.first().text.reference)
        assertNull(catalog.entries.first().audio)
        assertEquals("test-audio-2", catalog.entries[1].audio)
        assertEquals(5, catalog.sections.size)
        assertEquals(listOf("c2", "c1"), catalog.sections[AdhkarSection.EVENING])
    }

    @Test fun mixedSourcesBlockTheWholeCatalog() {
        val registry = SourceRegistry.parse("""
            [{"id":"mock-approved","title":"fixture","publisher":"test","url":"https://example.org",
              "license":"fixture","licenseUrl":"https://example.org","commercialUse":"Allowed","attribution":"test"},
             {"id":"test-fixture","title":"fixture","publisher":"test","url":"https://example.org",
              "license":"fixture","licenseUrl":"https://example.org","commercialUse":"Pending","attribution":"test"}]
        """)
        val approved = fixture.replace("test-fixture", "mock-approved")
        assertEquals(3, AdhkarCatalog.checked(approved, registry).entries.size)
        val mixed = approved.replaceFirst("mock-approved", "test-fixture")
        assertThrows(IllegalArgumentException::class.java) { AdhkarCatalog.checked(mixed, registry) }
    }

    @Test fun rejectsAmbiguousOrIncompleteRecords() {
        val data = Json.parseToJsonElement(fixture).jsonObject
        fun reject(key: String, value: JsonElement) {
            val changed = JsonObject(data + (key to value)).toString()
            assertThrows(IllegalArgumentException::class.java) { AdhkarCatalog.parse(changed) }
        }
        fun alter(key: String, id: String, field: String, value: JsonElement) {
            val rows = data.getValue(key).jsonArray.map {
                val row = it.jsonObject
                if (row["id"] == JsonPrimitive(id)) JsonObject(row + (field to value)) else row
            }
            reject(key, JsonArray(rows))
        }
        alter("chapters", "c1", "id", JsonPrimitive("c2"))
        alter("chapters", "c2", "number", JsonPrimitive(1))
        alter("entries", "e1", "id", JsonPrimitive("e2"))
        alter("entries", "e1", "id", JsonPrimitive(" e2"))
        alter("chapters", "c1", "id", JsonPrimitive("c1 "))
        alter("entries", "e2", "order", JsonPrimitive(1))
        alter("entries", "e3", "chapterNumber", JsonPrimitive(7))
        alter("entries", "e2", "audio", JsonPrimitive(false))
        for (bad in listOf(JsonPrimitive(0), JsonPrimitive(-1), JsonPrimitive("2"))) {
            alter("entries", "e2", "repetitions", bad)
        }
        val text = data.getValue("entries").jsonArray.first().jsonObject.getValue("text").jsonObject
        alter("entries", "e1", "text", JsonObject(text + ("reference" to JsonPrimitive(" "))))
        val sections = data.getValue("sections").jsonObject
        reject("sections", JsonObject(sections - "MORNING"))
        for (ids in listOf(listOf("missing"), listOf("c1", "c1"))) {
            reject("sections", JsonObject(sections + ("WAKING" to JsonArray(ids.map { JsonPrimitive(it) }))))
        }
    }
}
