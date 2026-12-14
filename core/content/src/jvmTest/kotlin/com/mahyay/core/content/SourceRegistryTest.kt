package com.mahyay.core.content

import com.mahyay.core.model.SourcedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SourceRegistryTest {
    private fun row(id: String, status: String) = """
        {"id":"$id","title":"test","publisher":"fixture","url":"https://example.org/test",
         "license":"fixture","licenseUrl":"https://example.org/license",
         "commercialUse":"$status","attribution":"fixture"}
    """.trimIndent()

    @Test
    fun rejectsDuplicateIdsAndMalformedRecords() {
        val valid = row("one", "Allowed")
        val invalid = listOf(
            "[", "{}", "[null]", "[$valid,$valid]",
            "[$valid,${row("one", "Pending")}]",
            "[${row(" one", "Allowed")}]", "[${row("one", "Unknown")}]",
            "[" + valid.replace("\"test\"", "42") + "]",
        )
        for (json in invalid) {
            assertThrows(IllegalArgumentException::class.java) { SourceRegistry.parse(json) }
        }
    }

    @Test
    fun everyFieldIsRequiredAndNonBlank() {
        val valid = row("one", "Allowed")
        for (key in listOf("id", "title", "publisher", "url", "license", "licenseUrl", "commercialUse", "attribution")) {
            val original = Regex(""""$key":"[^"]*"""").find(valid)!!.value
            for (replacement in listOf(""""$key":"  """", """"other":"value"""")) {
                assertThrows(key, IllegalArgumentException::class.java) {
                    SourceRegistry.parse("[${valid.replace(original, replacement)}]")
                }
            }
        }
    }

    @Test
    fun bothAddressesRequireHttpsAndAHost() {
        for (path in listOf("test", "license")) {
            for (bad in listOf("http://example.org", "https:///test", "https://a b", "https://a:65536")) {
                val json = row("one", "Allowed").replace("https://example.org/$path", bad)
                assertThrows(IllegalArgumentException::class.java) { SourceRegistry.parse("[$json]") }
            }
        }
    }

    @Test
    fun reportsAllBlockedOccurrencesInOrder() {
        val registry = SourceRegistry.parse(listOf(
            row("a", "Allowed"), row("p", "Pending"), row("d", "Denied"),
        ).joinToString(prefix = "[", postfix = "]"))
        val texts = listOf("a", "p", "missing", "d", "p").mapIndexed { i, id ->
            SourcedText("نص تجريبي ${i + 1}", id, "test-$i")
        }
        assertEquals(
            listOf(
                Violation(1, "p", CommercialUse.Pending),
                Violation(2, "missing", null),
                Violation(3, "d", CommercialUse.Denied),
                Violation(4, "p", CommercialUse.Pending),
            ),
            ContentGuard(registry).violations(texts),
        )
    }
}
