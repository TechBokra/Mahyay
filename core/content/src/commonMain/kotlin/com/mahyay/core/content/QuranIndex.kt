package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class AyahRef(val surah: Int, val ayah: Int) : Comparable<AyahRef> {
    override fun compareTo(other: AyahRef): Int =
        if (surah == other.surah) ayah.compareTo(other.ayah) else surah.compareTo(other.surah)
}

data class PageRange(val first: AyahRef, val last: AyahRef)

/** All positions are one-based. Page endpoints are inclusive. */
object QuranIndex {
    val sourceId: String
    private val counts: List<Int>
    private val pages: List<PageRange>
    private val juzStarts: List<AyahRef>
    private val quarterStarts: List<AyahRef>
    private val sajdaPositions: List<AyahRef>

    init {
        val data = Json.parseToJsonElement(bundledQuranIndex()).jsonObject
        sourceId = data.requiredString("sourceId")
        counts = data.getValue("ayahCounts").jsonArray.map { it.jsonPrimitive.int }
        fun positions(key: String) = data.getValue(key).jsonArray.map {
            val pair = it.jsonArray
            AyahRef(pair[0].jsonPrimitive.int, pair[1].jsonPrimitive.int)
        }
        pages = data.getValue("pages").jsonArray.map {
            val row = it.jsonArray
            PageRange(
                AyahRef(row[0].jsonPrimitive.int, row[1].jsonPrimitive.int),
                AyahRef(row[2].jsonPrimitive.int, row[3].jsonPrimitive.int),
            )
        }
        juzStarts = positions("juzStarts")
        quarterStarts = positions("quarterStarts")
        sajdaPositions = positions("sajdas")
    }

    val totalAyahs = counts.sum()
    val surahCount = counts.size
    val pageCount = pages.size
    val sajdas: List<AyahRef> get() = sajdaPositions.toList()

    fun ayahCount(surah: Int): Int {
        require(surah in 1..surahCount)
        return counts[surah - 1]
    }

    fun pageRange(page: Int): PageRange {
        require(page in 1..pageCount)
        return pages[page - 1]
    }

    fun page(of: AyahRef): Int = locate(of, pages) { it.first }

    fun juz(of: AyahRef): Int = locate(of, juzStarts) { it }

    fun juzStart(juz: Int): AyahRef = juzStarts[juz - 1]

    /** رقم الربع (1..240) إن بدأ بهذه الآية، وإلا null. */
    fun quarterStartingAt(ref: AyahRef): Int? = quarterStarts.binarySearch { it.compareTo(ref) }.takeIf { it >= 0 }?.plus(1)

    /** Global quarter number (1..240), four per hizb. */
    fun hizbQuarter(of: AyahRef): Int = locate(of, quarterStarts) { it }

    fun hizb(of: AyahRef): Int = (hizbQuarter(of) - 1) / 4 + 1

    private fun <T> locate(of: AyahRef, ranges: List<T>, start: (T) -> AyahRef): Int {
        require(of.ayah in 1..ayahCount(of.surah))
        val result = ranges.binarySearch { start(it).compareTo(of) }
        // Between starts, the insertion point equals the previous range's one-based number.
        return if (result >= 0) result + 1 else -result - 1
    }
}
