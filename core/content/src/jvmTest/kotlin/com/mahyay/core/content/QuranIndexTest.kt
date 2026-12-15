package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranIndexTest {
    private val index = QuranIndex
    private val all = (1..114).flatMap { surah ->
        (1..index.ayahCount(surah)).map { AyahRef(surah, it) }
    }

    @Test
    fun licensedNumericResource() {
        assertEquals("tanzil-metadata", index.sourceId)
        assertEquals(CommercialUse.Allowed, SourceRegistry.load()[index.sourceId]?.commercialUse)
        val data = Json.parseToJsonElement(bundledQuranIndex()).jsonObject
        val widths = mapOf("pages" to 4, "juzStarts" to 2, "quarterStarts" to 2, "sajdas" to 2)
        assertEquals(widths.keys + setOf("sourceId", "ayahCounts"), data.keys)
        for ((key, width) in widths) {
            for (row in data.getValue(key).jsonArray) {
                assertEquals(width, row.jsonArray.size)
                row.jsonArray.forEach { assertTrue(!it.jsonPrimitive.isString && it.jsonPrimitive.int > 0) }
            }
        }
        data.getValue("ayahCounts").jsonArray.forEach {
            assertTrue(!it.jsonPrimitive.isString && it.jsonPrimitive.int > 0)
        }
    }

    @Test
    fun pagesPartitionAllAyahsExactlyOnce() {
        assertEquals(114, index.surahCount)
        assertEquals(6236, index.totalAyahs)
        assertEquals(6236, all.size)
        assertEquals(604, index.pageCount)
        var cursor = 0
        for (page in 1..604) {
            val range = index.pageRange(page)
            assertEquals("Start of page $page", all[cursor], range.first)
            assertTrue(range.first <= range.last)
            while (cursor < all.size && all[cursor] <= range.last) {
                assertEquals(all[cursor].toString(), page, index.page(all[cursor]))
                cursor++
            }
            assertEquals("End of page $page", all[cursor - 1], range.last)
        }
        assertEquals(all.size, cursor)
    }

    @Test
    fun allJuzAndQuarterTransitionsMatchTanzil() {
        val data = Json.parseToJsonElement(bundledQuranIndex()).jsonObject
        val starts = data.getValue("quarterStarts").jsonArray.map {
            AyahRef(it.jsonArray[0].jsonPrimitive.int, it.jsonArray[1].jsonPrimitive.int)
        }
        assertEquals(240, starts.size)
        assertEquals(starts, all.filterIndexed { i, ref ->
            i == 0 || index.hizbQuarter(ref) != index.hizbQuarter(all[i - 1])
        })
        starts.forEachIndexed { i, ref ->
            assertEquals(i + 1, index.hizbQuarter(ref))
            assertEquals(i / 4 + 1, index.hizb(ref))
        }
        // Independently transcribed start positions from QuranData.Juz (excluding its sentinel).
        val juz = listOf(
            AyahRef(1, 1), AyahRef(2, 142), AyahRef(2, 253), AyahRef(3, 93), AyahRef(4, 24),
            AyahRef(4, 148), AyahRef(5, 82), AyahRef(6, 111), AyahRef(7, 88), AyahRef(8, 41),
            AyahRef(9, 93), AyahRef(11, 6), AyahRef(12, 53), AyahRef(15, 1), AyahRef(17, 1),
            AyahRef(18, 75), AyahRef(21, 1), AyahRef(23, 1), AyahRef(25, 21), AyahRef(27, 56),
            AyahRef(29, 46), AyahRef(33, 31), AyahRef(36, 28), AyahRef(39, 32), AyahRef(41, 47),
            AyahRef(46, 1), AyahRef(51, 31), AyahRef(58, 1), AyahRef(67, 1), AyahRef(78, 1),
        )
        all.forEach { ref -> assertEquals(juz.count { it <= ref }, index.juz(ref)) }
        juz.forEachIndexed { i, first ->
            assertEquals(first, starts[8 * i])
            assertEquals(8 * i + 1, index.hizbQuarter(first))
        }
    }

    @Test
    fun sajdasMatchPublishedPositions() {
        // QuranData.Sajda, Tanzil.info Quran Metadata 1.0 (CC BY 3.0).
        // https://tanzil.net/res/text/metadata/quran-data.js — positions only.
        val expected = listOf(
            AyahRef(7, 206), AyahRef(13, 15), AyahRef(16, 50), AyahRef(17, 109), AyahRef(19, 58),
            AyahRef(22, 18), AyahRef(22, 77), AyahRef(25, 60), AyahRef(27, 26), AyahRef(32, 15),
            AyahRef(38, 24), AyahRef(41, 38), AyahRef(53, 62), AyahRef(84, 21), AyahRef(96, 19),
        )
        assertEquals(expected, index.sajdas)
        assertTrue(all.containsAll(expected))
    }

    @Test
    fun page502SpansTwoJuz() {
        val range = index.pageRange(502)
        assertEquals(PageRange(AyahRef(45, 33), AyahRef(46, 5)), range)
        for (ref in all.filter { it in range.first..range.last }) {
            assertEquals(502, index.page(ref))
            assertEquals(if (ref.surah == 45) 25 else 26, index.juz(ref))
        }
        assertEquals(201, index.hizbQuarter(AyahRef(46, 1)))
    }

    @Test
    fun tenPagesAgainstKingFahdComplexHafsDataV2() {
        // hafsData_v2-0.csv (2022-09-07), grouped by page, jozz from the first row.
        // https://api.cms.itqan.dev/packages/resolve/unicode-uthmanic-font-hafs-narration/?version=1.0.0
        fun checkPage(page: Int, first: AyahRef, last: AyahRef, juz: Int) {
            assertEquals(PageRange(first, last), index.pageRange(page))
            assertEquals(juz, index.juz(first))
        }
        checkPage(2, AyahRef(2, 1), AyahRef(2, 5), 1)
        checkPage(51, AyahRef(3, 10), AyahRef(3, 15), 3)
        checkPage(103, AyahRef(4, 155), AyahRef(4, 162), 6)
        checkPage(154, AyahRef(7, 31), AyahRef(7, 37), 8)
        checkPage(201, AyahRef(9, 87), AyahRef(9, 93), 10)
        checkPage(257, AyahRef(14, 11), AyahRef(14, 18), 13)
        checkPage(320, AyahRef(20, 114), AyahRef(20, 125), 16)
        checkPage(409, AyahRef(30, 42), AyahRef(30, 50), 21)
        checkPage(502, AyahRef(45, 33), AyahRef(46, 5), 25)
        checkPage(604, AyahRef(112, 1), AyahRef(114, 6), 30)
    }

    @Test
    fun invalidPositionsAreRejected() {
        for (ref in listOf(AyahRef(0, 1), AyahRef(115, 1), AyahRef(1, 0), AyahRef(1, 8))) {
            assertThrows(IllegalArgumentException::class.java) { index.page(ref) }
            assertThrows(IllegalArgumentException::class.java) { index.juz(ref) }
            assertThrows(IllegalArgumentException::class.java) { index.hizbQuarter(ref) }
        }
        for (page in listOf(0, 605)) {
            assertThrows(IllegalArgumentException::class.java) { index.pageRange(page) }
        }
    }
}
