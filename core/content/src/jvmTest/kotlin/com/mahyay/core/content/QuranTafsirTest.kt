package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class QuranTafsirTest {
    private val file = File(System.getProperty("repository.content")).parentFile
        .resolve("shared/ui/src/commonMain/composeResources/files/tafsir/mukhtasar-ar.jsonl")

    @Test
    fun bundledFileIsTheVerifiedExtract() {
        val sha = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        assertEquals("1728a9c1ec23e1248f00152149c59e2d09b87ef2a4585c1e0d38d3ebb5d05527", sha)
    }

    @Test
    fun everyAyahHasItsTafsirAndAnAllowedSource() {
        val tafsir = QuranTafsir.parse(file.readText())
        assertEquals(QuranIndex.totalAyahs, tafsir.size)
        for (s in 1..QuranIndex.surahCount) for (a in 1..QuranIndex.ayahCount(s)) {
            assertTrue("$s:$a", tafsir.of(AyahRef(s, a)).text.isNotBlank())
        }
        val registry = SourceRegistry.load()
        assertEquals(CommercialUse.Allowed, registry[QuranTafsir.SOURCE_ID]?.commercialUse)
    }
}
