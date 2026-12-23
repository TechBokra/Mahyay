package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QulResourcesTest {
    private val repo = File(System.getProperty("repository.content")).parentFile
    private val files = repo.resolve("shared/ui/src/commonMain/composeResources/files")
    private val text = QuranText.parse(files.resolve("quran/quran-uthmani.txt").readText())
    private fun words(ref: AyahRef) = text.ayah(ref).text.split(' ').size

    @Test fun mutashabihatRangesFitTanzilWords() {
        val m = Mutashabihat.parse(files.resolve("quran/mutashabihat.json").readText())
        assertTrue(m.ayahCount > 2000)
        var phrases = 0
        for (s in 1..114) for (a in 1..QuranIndex.ayahCount(s)) {
            val ref = AyahRef(s, a)
            m.of(ref).forEach { p ->
                phrases++
                assertTrue(p.occurrences.size > 1)
                p.occurrences.forEach { (r, ranges) -> ranges.forEach { assertTrue("$r $it", it.first >= 1 && it.last <= words(r) && it.first <= it.last) } }
            }
        }
        assertTrue(phrases > 0)
        // 2:23 «مِّن دُونِ ٱللَّهِ» عبارة مشهورة التكرار
        val p = m.of(AyahRef(2, 23)).first { it.source == AyahRef(2, 23) }
        assertEquals(15..17, p.range)
        assertEquals(text.ayah(AyahRef(2, 23)).text.split(' ').subList(14, 17).joinToString(" "), Mutashabihat.words(text, AyahRef(2, 23), p.range))
        assertEquals(3, Mutashabihat.words(text, AyahRef(2, 23), p.range).split(' ').size)
    }

    @Test fun similarAyahRangesFit() {
        val s = SimilarAyah.parse(files.resolve("quran/similar-ayah.json").readText())
        val matches = s.of(AyahRef(1, 2))
        assertEquals(AyahRef(37, 182), matches.first().ref)
        assertTrue(matches.zipWithNext().all { (a, b) -> a.score >= b.score })
        matches.forEach { m -> m.words.forEach { assertTrue(it.last <= words(m.ref)) } }
    }

    @Test fun wajizParsesAndSkipsUncommentedAyat() {
        val w = QuranTafsir.parse(files.resolve("tafsir/wajiz-ar.jsonl").readText(), QuranTafsir.WAJIZ_SOURCE_ID)
        assertTrue(w.size in 1400..1700)
        val first = w.ofOrNull(AyahRef(1, 1))!!
        assertEquals(QuranTafsir.WAJIZ_SOURCE_ID, first.sourceId)
        assertTrue(TafsirMarkup.segments(first.text).any { it.quoted && it.text.startsWith("﴿") })
        assertNull(w.ofOrNull(AyahRef(1, 3)))
        assertTrue(!first.text.contains('<'))
    }
}
