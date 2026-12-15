package com.mahyay.core.domain.hifz

// Four synthetic surahs, five positions each. Pages contain three positions.
internal object MiniIndex : QuranIndex {
    override val totalAyahs = 20
    override fun ayahCount(surah: Int): Int {
        require(surah in 1..4)
        return 5
    }

    fun ref(n: Int) = AyahRef((n - 1) / 5 + 1, (n - 1) % 5 + 1)
    private fun number(ref: AyahRef) = (ref.surah - 1) * 5 + ref.ayah
    override fun page(of: AyahRef) = (number(of) - 1) / 3 + 1
    override fun pageRange(page: Int) = PageRange(ref(page * 3 - 2), ref(minOf(page * 3, totalAyahs)))
    override fun juz(of: AyahRef) = when (number(of)) {
        in 1..5 -> 1
        in 6..10 -> 2
        in 11..15 -> 29
        else -> 30
    }
    override fun hizbQuarter(of: AyahRef) = number(of)
}
