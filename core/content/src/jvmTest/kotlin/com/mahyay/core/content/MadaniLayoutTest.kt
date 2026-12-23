package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class MadaniLayoutTest {
    private val repo = File(System.getProperty("repository.content")).parentFile
    private val dir = repo.resolve("shared/ui/src/commonMain/composeResources/files/quran")
    private val layoutFile = dir.resolve("madani-lines.tsv")
    private val layout = MadaniLayout.parse(layoutFile.readText())
    private val text = QuranText.parse(dir.resolve("quran-uthmani.txt").readText())

    @Test fun fifteenLinesOnEveryPageButTheFirstTwo() {
        assertEquals(604, layout.pageCount)
        // صفحتا الفاتحة وأول البقرة في المطبوع 8 أسطر وسطى مزخرفة.
        (1..604).forEach { assertEquals("page $it", if (it <= 2) 8 else 15, layout.page(it).size) }
    }

    @Test fun everyTanzilWordAppearsOnceInOrder() {
        val tokens = (1..604).flatMap { p ->
            layout.page(p).filterIsInstance<MadaniLayout.Line.Words>().flatMap { MadaniLayout.tokens(text, it) }
        }
        val expected = ArrayList<MadaniLayout.Token>()
        for (s in 1..114) for (a in 1..QuranIndex.ayahCount(s)) {
            val ref = AyahRef(s, a)
            MadaniLayout.ayahWords(text, ref).forEach { expected += MadaniLayout.Token.Word(ref, it) }
            expected += MadaniLayout.Token.End(ref)
        }
        assertEquals(expected.size, tokens.size)
        assertEquals(expected, tokens)
    }

    @Test fun surahHeadersAndBasmala() {
        val headers = (1..604).flatMap { layout.page(it) }.filterIsInstance<MadaniLayout.Line.SurahName>()
        assertEquals((1..114).toList(), headers.map { it.surah })
        val basmala = (1..604).flatMap { layout.page(it) }.count { it == MadaniLayout.Line.Basmala }
        assertEquals(112, basmala) // كل السور عدا الفاتحة (البسملة آيتها الأولى) والتوبة
    }

    @Test fun knownPages() {
        val p1 = layout.page(1).filterIsInstance<MadaniLayout.Line.Words>()
        assertEquals(MadaniLayout.WordRef(1, 1, 1), p1.first().start)
        assertEquals(MadaniLayout.WordRef(1, 7, 10), p1.last().end)
        val last = layout.page(604).filterIsInstance<MadaniLayout.Line.Words>().last()
        assertEquals(MadaniLayout.WordRef(114, 6, 4), last.end)
    }

    @Test fun pageIndexFollowsThe1421Edition() {
        for (p in 1..604) {
            val words = layout.page(p).filterIsInstance<MadaniLayout.Line.Words>()
            val range = QuranIndex.pageRange(p)
            assertEquals("page $p start", range.first, AyahRef(words.first().start.surah, words.first().start.ayah))
            assertEquals("page $p end", range.last, AyahRef(words.last().end.surah, words.last().end.ayah))
        }
    }

    @Test fun pinnedChecksum() {
        val sha = MessageDigest.getInstance("SHA-256").digest(layoutFile.readBytes()).joinToString("") { "%02x".format(it) }
        assertEquals(EXPECTED_SHA, sha)
    }

    private companion object {
        const val EXPECTED_SHA = "2e990f9a7b189b9b734157377cac9d0be5b7516c705b49134633fc898a44b993"
    }
}
