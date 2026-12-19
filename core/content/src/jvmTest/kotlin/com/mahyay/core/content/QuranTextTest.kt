package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class QuranTextTest {
    private val file = File(System.getProperty("repository.content")).parentFile
        .resolve("shared/ui/src/commonMain/composeResources/files/quran/quran-uthmani.txt")

    @Test
    fun bundledTextIsTheVerifiedTanzilCopy() {
        val sha = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        assertEquals("bf4f57b968d03f4131c070b1e285da9be0e0a108a21c910e872801ca273312c8", sha)
    }

    @Test
    fun everyAyahOfTheIndexIsPresentOnce() {
        val text = QuranText.parse(file.readText())
        assertEquals(QuranIndex.totalAyahs, text.size)
        for (s in 1..QuranIndex.surahCount) for (a in 1..QuranIndex.ayahCount(s)) {
            assertTrue("$s:$a", text.ayah(AyahRef(s, a)).text.isNotBlank())
        }
        assertTrue(text.notice.contains("Tanzil Project"))
        assertTrue(text.notice.contains("CHANGING IT IS NOT ALLOWED"))
    }

    @Test
    fun pagesCoverTheTextWithoutGaps() {
        val text = QuranText.parse(file.readText())
        val total = (1..QuranIndex.pageCount).sumOf { text.page(it).size }
        assertEquals(6236, total)
        assertEquals(AyahRef(1, 1), text.page(1).first().first)
        assertEquals(AyahRef(114, 6), text.page(604).last().first)
    }

    @Test
    fun sourceIsRegisteredAndAllowed() {
        val text = QuranText.parse(file.readText())
        assertEquals("tanzil", text.ayah(AyahRef(2, 255)).sourceId)
    }
}
