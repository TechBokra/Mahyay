package com.mahyay.core.content

import com.mahyay.core.model.SourcedText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentAcceptanceTest {
    // One JSON array of SourcedText records per file. Reject other shapes instead of skipping them.
    private fun inspect(json: String, registry: SourceRegistry): List<Violation> {
        val rows = Json.parseToJsonElement(json)
        require(rows is JsonArray) { "Expected an array of sourced texts" }
        val items = rows.mapIndexed { index, row ->
            require(row is JsonObject && row.keys == setOf("text", "sourceId", "reference")) {
                "Invalid content record at $index"
            }
            SourcedText(row.requiredString("text"), row.requiredString("sourceId"), row.requiredString("reference"))
        }
        return ContentGuard(registry).violations(items)
    }

    @Test
    fun bundledRegistryMatchesTheResource() {
        val file = File(System.getProperty("module.content"), "sources.json")
        assertEquals(file.readText(), bundledRegistry())
        val registry = SourceRegistry.load()
        assertEquals(CommercialUse.Allowed, registry["tanzil"]?.commercialUse)
        assertEquals(CommercialUse.Pending, registry["dar-alifta"]?.commercialUse)
    }

    @Test
    fun everyContentFileHasOnlyRegisteredAllowedSources() {
        val registry = SourceRegistry.load()
        val errors = mutableListOf<String>()
        fun scan(root: File, excluded: Set<String>) {
            require(root.isDirectory) { "Missing content directory: $root" }
            root.walkTopDown().onFail { _, error -> throw error }.filter { it.isFile }.forEach { file ->
                val path = file.relativeTo(root).invariantSeparatorsPath
                if (path in excluded) return@forEach
                try {
                    require(file.extension == "json") { "Unsupported content file" }
                    val json = file.readBytes().decodeToString(throwOnInvalidSequence = true)
                    val violations = if (path == "adhkar.json") {
                        AdhkarCatalog.forDisplay(json)
                        emptyList()
                    } else inspect(json, registry)
                    violations.forEach { errors += "$file $it" }
                } catch (e: IllegalArgumentException) {
                    errors += "$file invalid content (${e.javaClass.simpleName})"
                }
            }
        }
        scan(File(System.getProperty("module.content")), setOf("sources.json"))
        scan(File(System.getProperty("repository.content")), setOf("LICENSES.md", "fonts/OFL-NotoSansArabic.txt", "fonts/OFL-AmiriQuran.txt", "fonts/OFL-DigitalKhatt.txt"))
        assertTrue(errors.joinToString("\n"), errors.isEmpty())
    }

    @Test
    fun checksPopulatedFilesEvenBeforeRealContentExists() {
        val registry = SourceRegistry.load()
        val sample = """{"text":"نص تجريبي 1","sourceId":"tanzil","reference":"test-1"}"""
        assertTrue(inspect("[$sample]", registry).isEmpty())
        val pending = sample.replace("tanzil", "dar-alifta")
        val unknown = sample.replace("tanzil", "unknown")
        assertEquals(
            listOf(Violation(1, "dar-alifta", CommercialUse.Pending), Violation(2, "unknown", null)),
            inspect("[$sample,$pending,$unknown]", registry),
        )
        for (invalid in listOf("[", "{}", "[{}]", sample.replace("test-1", " "), sample.replace("sourceId", "other"))) {
            assertThrows(IllegalArgumentException::class.java) { inspect("[$invalid]", registry) }
        }
    }
}
