package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ShamarlyLayoutTest {
    private val dir = File(System.getProperty("repository.content")).parentFile.resolve("shared/ui/src/commonMain/composeResources/files/quran")
    private val layout = MadaniLayout.parse(dir.resolve("shamarly-lines.tsv").readText(), MadaniLayout.SHAMARLY_PAGES)
    private val text = QuranText.parse(dir.resolve("quran-uthmani.txt").readText())
    private val marks = MushafMarks.parse(dir.resolve("quran-marks.tsv").readText())
    private val ayahs = (1..114).flatMap { s -> (1..QuranIndex.ayahCount(s)).map { AyahRef(s, it) } }
    private fun tokens(l: MadaniLayout, m: MushafMarks) =
        (1..l.pageCount).flatMap { p -> l.page(p).filterIsInstance<MadaniLayout.Line.Words>().flatMap { MadaniLayout.tokens(text, it, m) } }

    @Test fun pagesAndLines() {
        assertEquals(521, layout.pageCount)
        (1..521).forEach { assertEquals("page $it", if (it <= 2) 9 else 15, layout.page(it).size) }
    }

    @Test fun everyTanzilWordAppearsOnceInOrder() {
        val expected = ayahs.flatMap { ref -> MadaniLayout.ayahWords(text, ref).map { MadaniLayout.Token.Word(ref, it) } + MadaniLayout.Token.End(ref) }
        assertEquals(expected, tokens(layout, MushafMarks.NONE))
    }

    @Test fun pageOfAyah() {
        assertEquals(1, layout.pageOf(AyahRef(1, 7)))
        assertEquals(2, layout.pageOf(AyahRef(2, 1)))
        // 5:100 تبدأ في آخر السطر الأول من الصفحة 101.
        assertEquals(101, layout.pageOf(AyahRef(5, 100)))
        for (ref in ayahs) layout.pageOf(ref).let { assertTrue("$ref $it", layout.first(it) <= ref && layout.last(it) >= ref) }
    }

    @Test fun readPagesMoveBetweenMushafs() {
        val madani = MadaniLayout.parse(dir.resolve("madani-lines.tsv").readText())
        fun there(x: Int) = madani.convertRead(x, layout, text)
        fun back(x: Int) = layout.convertRead(x, madani, text)
        assertEquals(listOf(0, 521, 1042), listOf(0, 604, 1208).map(::there))
        assertEquals(listOf(0, 604, 1208), listOf(0, 521, 1042).map(::back))
        val all = (0..604).map(::there)
        assertEquals(all.sorted(), all)
        assertEquals(520, there(603))
        // التبديل ذهاباً وإياباً: لا يبعد الموضع أكثر من صفحة، ولا ينزلق مع التكرار.
        for (x in 0..604) {
            val once = back(there(x))
            assertTrue("$x $once", once - x in -1..1)
            var y = x
            repeat(10) { y = back(there(y)) }
            assertTrue("$x $y", y - x in -1..1)
        }
    }

    @Test fun marksSitOnTheText() {
        assertEquals(199, marks.rubs.size)
        val madani = MadaniLayout.parse(dir.resolve("madani-lines.tsv").readText())
        val t = tokens(madani, marks)
        assertEquals(QuranIndex.sajdas, t.filterIsInstance<MadaniLayout.Token.Sajda>().map { it.ayah })
        assertEquals(199, t.count { it is MadaniLayout.Token.Rub })
        assertEquals(4364, t.filterIsInstance<MadaniLayout.Token.Word>().sumOf { it.waqf.length })
        // كل نجمة بداية ربع، وما بقي من الأرباع يبدأ بأول سورة بلا نجمة.
        assertEquals(emptyList<AyahRef>(), marks.rubs.filter { QuranIndex.quarterStartingAt(it) == null })
        val starts = ayahs.filter { QuranIndex.quarterStartingAt(it) != null }
        assertEquals(240, starts.size)
        assertTrue((starts - marks.rubs).all { it.ayah == 1 })
    }

    @Test fun shamarlyMarks() {
        val sh = marks.shamarly()
        assertTrue(AyahRef(47, 34) in sh.rubs && AyahRef(47, 33) !in sh.rubs)
        assertEquals(QuranIndex.hizbQuarter(AyahRef(47, 33)), QuranIndex.hizbQuarter(AyahRef(47, 34)))
        assertTrue(tokens(layout, sh).none { it is MadaniLayout.Token.Word && it.waqf.isNotEmpty() })
    }

    @Test fun decoratedTextIsTheSameTextPlusMarks() {
        for (ref in ayahs) {
            val plain = text.ayah(ref).text
            val shown = marks.decorate(ref, plain)
            val back = shown.split(' ').filterNot { it == MushafMarks.RUB || it == MushafMarks.SAJDA }
            plain.split(' ').zip(back).forEach { (a, b) -> assertTrue("$ref", b.startsWith(a)) }
            assertEquals("$ref", plain.split(' ').size, back.size)
        }
        val dhalika = text.ayah(AyahRef(2, 2)).text.split(' ')
        assertEquals((dhalika.take(3) + (dhalika[3] + "\u06DB") + (dhalika[4] + "\u06DB") + dhalika.drop(5)).joinToString(" "), marks.decorate(AyahRef(2, 2), dhalika.joinToString(" ")))
    }
}
