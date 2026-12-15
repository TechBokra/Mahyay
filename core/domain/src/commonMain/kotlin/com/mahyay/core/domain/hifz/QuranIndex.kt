package com.mahyay.core.domain.hifz

import kotlinx.serialization.Serializable

@Serializable
data class AyahRef(val surah: Int, val ayah: Int)

data class PageRange(val first: AyahRef, val last: AyahRef)

// Port for the numeric index in #34. No resource or platform dependency in domain.
interface QuranIndex {
    val totalAyahs: Int
    fun ayahCount(surah: Int): Int
    fun page(of: AyahRef): Int
    fun pageRange(page: Int): PageRange
    fun juz(of: AyahRef): Int
    fun hizbQuarter(of: AyahRef): Int
}
