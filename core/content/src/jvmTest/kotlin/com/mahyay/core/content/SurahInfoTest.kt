package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class SurahInfoTest {
    private val file = File(System.getProperty("repository.content")).parentFile
        .resolve("shared/ui/src/commonMain/composeResources/files/quran/surah-info.jsonl")

    @Test
    fun bundledFileIsTheVerifiedExtract() {
        val sha = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        assertEquals("de0bf9e657ef2ee5606b211bf18af9014df1209006953bd93b156344ac11a49a", sha)
    }

    @Test
    fun everySurahIsPresentAndAgreesWithTheIndex() {
        val info = SurahInfo.parse(file.readText())
        assertEquals(QuranIndex.surahCount, info.size)
        assertEquals((1..114).toList(), (1..114).map { info.of(it).revelationOrder }.sorted())
        val mismatched = (1..114).filter { info.of(it).ayahCount != QuranIndex.ayahCount(it) }
        assertEquals("عدد الآيات يخالف فهرس المصحف في: $mismatched", emptyList<Int>(), mismatched)
        assertEquals(setOf("مكية", "مدنية"), (1..114).map { info.of(it).type }.toSet())
        assertEquals(CommercialUse.Allowed, SourceRegistry.load()[SurahInfo.SOURCE_ID]?.commercialUse)
    }
}
