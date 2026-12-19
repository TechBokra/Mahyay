package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Mp3QuranTest {
    private val raw = javaClass.getResource("/fixtures/mp3quran-reciters.json")!!.readText()

    @Test
    fun parsesValidRecitersAndSkipsBrokenOnes() {
        val reciters = Mp3Quran.parseReciters(raw)
        assertEquals(listOf("قارئ تجريبي أ", "قارئ تجريبي ب"), reciters.map { it.name })
        val b = reciters.single { it.id == 2 }
        assertEquals(1, b.moshafs.size) // http server rejected
        assertEquals(listOf(1, 2, 114), b.moshafs.single().surahs)
        assertEquals(listOf(36, 67), reciters.single { it.id == 1 }.moshafs.single().surahs)
    }

    @Test
    fun buildsPaddedAudioUrls() {
        val a = Mp3Quran.parseReciters(raw).single { it.id == 1 }.moshafs.single()
        assertEquals("https://example.invalid/a/036.mp3", a.audioUrl(36))
        val b = Mp3Quran.parseReciters(raw).single { it.id == 2 }.moshafs.single()
        assertEquals("https://example.invalid/b/114.mp3", b.audioUrl(114))
        assertThrows(IllegalArgumentException::class.java) { b.audioUrl(3) }
    }

    @Test
    fun emptyOrMissingListIsEmpty() {
        assertEquals(emptyList<Reciter>(), Mp3Quran.parseReciters("{}"))
    }
}
