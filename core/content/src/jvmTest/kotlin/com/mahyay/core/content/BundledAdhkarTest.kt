package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** الأذكار المضمّنة: كل ذكر معروض له تخريج بكتاب ورقم، والقرآن بنص Tanzil حرفياً. */
class BundledAdhkarTest {
    private val repo = File(System.getProperty("repository.content")).parentFile
    private val catalog = AdhkarCatalog.forDisplay(
        repo.resolve("shared/ui/src/commonMain/composeResources/files/adhkar/adhkar.json").readText(),
    )

    @Test
    fun everySectionHasEntriesAndAllSourcesAreAllowed() {
        assertEquals(90, catalog.entries.size) // والموقوف 7: في الملف بسببه، ولا يُعرض
        AdhkarSection.entries.forEach { section ->
            val chapters = catalog.sections.getValue(section)
            assertTrue(section.name, chapters.isNotEmpty())
            val numbers = catalog.chapters.filter { it.id in chapters }.map { it.number }.toSet()
            assertTrue(section.name, catalog.entries.any { it.chapterNumber in numbers })
        }
        assertEquals(setOf("tanzil", "sunnah-books"), catalog.entries.map { it.text.sourceId }.toSet())
    }

    @Test
    fun everyShownEntryNamesABookAndANumber() {
        val number = Regex("[٠-٩]+")
        catalog.entries.forEach { e -> assertTrue("${e.id}: ${e.takhrij}", number.containsMatchIn(e.takhrij.orEmpty())) }
        assertTrue(catalog.entries.none { it.hidden != null })
        // الأذكار المتفرقة لكل منها عنوان موضعه منفصلاً عن نص الذكر.
        val general = catalog.chapters.first { it.id == "general" }.number
        catalog.entries.filter { it.chapterNumber == general }.forEach { e ->
            assertTrue(e.id, !e.title.isNullOrBlank() && !e.text.text.contains(e.title!!))
        }
    }

    @Test
    fun anUnsourcedOrBrokenRemoteCatalogIsRejected() {
        val raw = repo.resolve("shared/ui/src/commonMain/composeResources/files/adhkar/adhkar.json").readText()
        assertEquals(90, AdhkarCatalog.forDisplayOrNull(raw)!!.entries.size)
        assertEquals(null, AdhkarCatalog.forDisplayOrNull(raw.replaceFirst(Regex("\"takhrij\": \"[^\"]+\",\\s*"), "")))
        assertEquals(null, AdhkarCatalog.forDisplayOrNull(""))
        assertEquals(null, AdhkarCatalog.forDisplayOrNull("{oops"))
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
