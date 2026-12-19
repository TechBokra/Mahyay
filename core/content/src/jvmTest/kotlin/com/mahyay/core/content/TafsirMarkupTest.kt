package com.mahyay.core.content

import com.mahyay.core.content.TafsirMarkup.Segment
import org.junit.Assert.assertEquals
import org.junit.Test

class TafsirMarkupTest {
    @Test
    fun pairedUnderscoresMarkQuotedWordsAndDisappear() {
        assertEquals(
            listOf(Segment("وخلق السماوات ", false), Segment("المرتفعة", true), Segment("، فهو", false)),
            TafsirMarkup.segments("وخلق السماوات _المرتفعة_، فهو"),
        )
    }

    @Test
    fun strayUnderscoreStaysAndPlainTextIsUntouched() {
        assertEquals(listOf(Segment("أ ", false), Segment("ب", true), Segment(" ج_", false)), TafsirMarkup.segments("أ _ب_ ج_"))
        assertEquals(listOf(Segment("نص", false)), TafsirMarkup.segments("نص"))
    }

    @Test
    fun onlyTheMarksAreRemovedAcrossTheWholeTafsir() {
        val file = java.io.File(System.getProperty("repository.content")).parentFile
            .resolve("shared/ui/src/commonMain/composeResources/files/tafsir/mukhtasar-ar.jsonl")
        val tafsir = QuranTafsir.parse(file.readText())
        for (s in 1..QuranIndex.surahCount) for (a in 1..QuranIndex.ayahCount(s)) {
            val original = tafsir.of(AyahRef(s, a)).text
            val shown = TafsirMarkup.segments(original).joinToString("") { it.text }
            val removed = original.count { it == '_' } - shown.count { it == '_' }
            assertEquals("$s:$a", original.length - removed, shown.length)
            assertEquals("$s:$a", original.replace("_", ""), shown.replace("_", ""))
        }
    }
}
