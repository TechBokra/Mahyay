package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** الأذكار المضمّنة في الواجهة: من 1.3.1 (Tech Bokra) والقرآن منها بنص Tanzil حرفياً. */
class BundledAdhkarTest {
    private val repo = File(System.getProperty("repository.content")).parentFile
    private val catalog = AdhkarCatalog.forDisplay(
        repo.resolve("shared/ui/src/commonMain/composeResources/files/adhkar/adhkar.json").readText(),
    )

    @Test
    fun everySectionHasEntriesAndAllSourcesAreAllowed() {
        assertEquals(94, catalog.entries.size)
        AdhkarSection.entries.forEach { section ->
            val chapters = catalog.sections.getValue(section)
            assertTrue(section.name, chapters.isNotEmpty())
            val numbers = catalog.chapters.filter { it.id in chapters }.map { it.number }.toSet()
            assertTrue(section.name, catalog.entries.any { it.chapterNumber in numbers })
        }
        assertEquals(setOf("tanzil", "mahyay-1.3.1"), catalog.entries.map { it.text.sourceId }.toSet())
    }

    @Test
    fun quranicEntriesAreTanzilVerbatim() {
        val quran = QuranText.parse(repo.resolve("shared/ui/src/commonMain/composeResources/files/quran/quran-uthmani.txt").readText())
        val marker = Regex(" ﴿[٠-٩]+﴾")
        catalog.entries.filter { it.text.sourceId == "tanzil" }.forEach { e ->
            val (s, range) = e.text.reference.split(":")
            val (from, to) = range.split("-").let { it.first().toInt() to it.last().toInt() }
            val expected = (from..to).joinToString(" ") { quran.ayah(AyahRef(s.toInt(), it)).text }
            assertEquals(e.id, expected, e.text.text.replace(marker, ""))
        }
    }
}
