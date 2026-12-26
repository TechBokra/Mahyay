package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class QuranSearchTest {
    private val file = File(System.getProperty("repository.content")).parentFile
        .resolve("shared/ui/src/commonMain/composeResources/files/quran/quran-simple-clean.txt")
    private val search by lazy { QuranSearch.parse(file.readText()) }

    @Test
    fun bundledTextIsTheVerifiedTanzilCopy() {
        val sha = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        assertEquals("054b3d9f79c0c2e44df7f9ddf42561797b3b5cb4fbdafbf2e99c805ccf1a6b49", sha)
        assertTrue(file.readText().contains("Tanzil Quran Text (Simple Clean, Version 1.1)"))
    }

    @Test
    fun findsWordsAsPeopleWriteThem() {
        assertEquals(6236, search.size)
        assertTrue(AyahRef(2, 255) in search.search("الله لا إله إلا هو الحي القيوم").refs)
        assertTrue(search.search("الصلاة").total > 50)
        assertTrue(AyahRef(112, 1) in search.search("قل هو الله احد").refs)
        assertEquals(0, search.search("ا").total)
    }
}
