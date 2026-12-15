package com.mahyay.core.domain.hifz

import com.mahyay.core.content.AyahRef as ContentRef
import com.mahyay.core.content.QuranIndex as ContentIndex
import kotlinx.serialization.Serializable

@Serializable
data class AyahRef(val surah: Int, val ayah: Int)

data class PageRange(val first: AyahRef, val last: AyahRef)

// Keep the serializable references independent of the bundled resource representation.
interface QuranIndex {
    val totalAyahs: Int
    fun ayahCount(surah: Int): Int
    fun page(of: AyahRef): Int
    fun pageRange(page: Int): PageRange
    fun juz(of: AyahRef): Int
    fun hizbQuarter(of: AyahRef): Int
}

object MadinahIndex : QuranIndex {
    private fun AyahRef.toContent() = ContentRef(surah, ayah)
    private fun ContentRef.toDomain() = AyahRef(surah, ayah)

    override val totalAyahs get() = ContentIndex.totalAyahs
    override fun ayahCount(surah: Int) = ContentIndex.ayahCount(surah)
    override fun page(of: AyahRef) = ContentIndex.page(of.toContent())
    override fun juz(of: AyahRef) = ContentIndex.juz(of.toContent())
    override fun hizbQuarter(of: AyahRef) = ContentIndex.hizbQuarter(of.toContent())
    override fun pageRange(page: Int): PageRange {
        val range = ContentIndex.pageRange(page)
        return PageRange(range.first.toDomain(), range.last.toDomain())
    }
}
