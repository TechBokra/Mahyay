package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AyahTimingsTest {
    // الإخلاص: أربع آيات، والصفر للبسملة.
    private fun raw(vararg t: Triple<Int, Int, Int>) = t.joinToString(",", "[", "]") { (a, s, e) -> """{"ayah":$a,"polygon":null,"start_time":$s,"end_time":$e,"x":null}""" }
    private val good = arrayOf(Triple(0, 0, 4000), Triple(1, 4100, 7000), Triple(2, 7300, 9000), Triple(3, 9200, 12000), Triple(4, 12300, 16000))

    @Test
    fun followsThePosition() {
        val t = SurahTimings.parse(raw(*good), 112)!!
        assertEquals(1, t.at(0))
        assertEquals(1, t.at(7200)) // السكتة للسابقة
        assertEquals(2, t.at(7300))
        assertEquals(4, t.at(99_000))
        assertEquals(0, t.startFrom(1))
        assertEquals(9200, t.startFrom(3))
    }

    @Test
    fun rejectsAnythingThatCouldHighlightTheWrongAyah() {
        assertNotNull(SurahTimings.parse(raw(*good), 112))
        assertNull(SurahTimings.parse(raw(*good.filter { it.first != 3 }.toTypedArray()), 112)) // آية ناقصة
        assertNull(SurahTimings.parse(raw(*good, Triple(5, 17000, 19000)), 112)) // آية زائدة
        assertNull(SurahTimings.parse(raw(*good.map { if (it.first == 4) Triple(4, 26500, 30000) else it }.toTypedArray()), 112)) // فراغ 14.5 ث
        assertNull(SurahTimings.parse(raw(*good.map { if (it.first == 3) Triple(3, 8000, 12000) else it }.toTypedArray()), 112)) // تداخل
        assertNull(SurahTimings.parse("<html>", 112))
        assertNull(SurahTimings.parse("[]", 112))
    }

    @Test
    fun teachingRepeatsEachAyahThenMovesOn() {
        val refs = listOf(AyahRef(112, 1), AyahRef(112, 2))
        val steps = Teaching.steps(refs, 3, true) { 5_000 }.toList()
        assertEquals(6, steps.size)
        assertEquals(listOf(1, 1, 1, 2, 2, 2), steps.map { it.ref.ayah })
        assertEquals(6_000, steps.first().pauseMs)
        assertEquals(0, Teaching.steps(refs, 1, false) { 5_000 }.first().pauseMs)
        assertEquals(1_500, Teaching.pauseFor(400))
    }

    @Test
    fun audioFilesAreNamedBySurah() =
        assertEquals("https://x/r1/007.mp3", TimedReciter(1, "س", "https://x/r1/").audioUrl(7))
}
