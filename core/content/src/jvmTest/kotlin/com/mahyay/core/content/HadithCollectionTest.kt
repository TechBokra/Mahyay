package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** التجميعة تنقل النصوص كما هي من ملفات التطبيق، ولا تضم آيات خالصة. */
class HadithCollectionTest {
    private val files = File(System.getProperty("repository.content")).parentFile.resolve("shared/ui/src/commonMain/composeResources/files")
    private fun read(p: String) = files.resolve(p).readText()
    private val items = HadithCollection.collect(
        read("prayers/sunan-1.3.1.json"), read("nawafil/nawafil-1.3.1.json"),
        read("occasions/occasions-approved.json"), read("adhkar/adhkar.json"),
    )

    @Test fun collectsFromEverySourceVerbatim() {
        HadithCollection.Origin.entries.forEach { o -> assertTrue(o.name, items.any { it.origin == o }) }
        val all = listOf("prayers/sunan-1.3.1.json", "nawafil/nawafil-1.3.1.json", "occasions/occasions-approved.json", "adhkar/adhkar.json")
            .joinToString("\n") { kotlinx.serialization.json.Json.parseToJsonElement(read(it)).toString() }
        items.forEach { assertTrue(it.text.take(40), all.contains(kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.json.JsonPrimitive.serializer(), kotlinx.serialization.json.JsonPrimitive(it.text)).trim('"'))) }
        assertTrue(items.all { HadithCollection.isHadith(it.text) })
    }

    @Test fun searchIgnoresDiacritics() {
        val hits = HadithCollection.filter(items, "البردين")
        assertEquals(1, hits.count { it.origin == HadithCollection.Origin.PRAYER_FADL })
        assertEquals(items, HadithCollection.filter(items, "  "))
    }
}
