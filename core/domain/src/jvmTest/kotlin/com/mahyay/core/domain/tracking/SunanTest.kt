package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SunanTest {
    private val raw = """{"sunan":{"fajr":{"pre":{"rakats":2,"rewardPoints":10,"description":"x"}},
        "dhuhr":{"post":{"rakats":4,"rewardPoints":5,"description":"b"},"pre":{"rakats":4,"rewardPoints":5,"description":"a"}}},
        "fadl":{"fajr":"f"}}"""

    @Test fun parsesAndOrdersPreBeforePost() {
        val c = SunanContent.parse(raw)
        assertEquals(listOf(SunnahType.PRE, SunnahType.POST), c.forPrayer("dhuhr").map { it.type })
        assertEquals(10, c.forPrayer("fajr").single().rewardPoints)
        assertEquals("f", c.fadl("fajr"))
        assertTrue(c.forPrayer("asr").isEmpty())
    }

    @Test fun bundledContentAfterReview() {
        val raw = java.io.File("../../shared/ui/src/commonMain/composeResources/files/prayers/sunan-1.3.1.json").readText()
        val c = SunanContent.parse(raw)
        val dhuhr = c.forPrayer("dhuhr")
        assertEquals(listOf(4, 2), dhuhr.map { it.rakats })
        assertTrue(dhuhr[1].description.contains("1180"))
        assertTrue(c.forPrayer("asr").single().recommendedOnly)
        assertEquals(6, c.all.size)
    }

    @Test fun legacyKeys() {
        val s = SunanContent.parse(raw).forPrayer("fajr").single()
        assertEquals("fajr:pre", s.entryKey)
        assertEquals("sunnah_2027-02-10_fajr_pre", s.rewardId(LocalDate(2027, 2, 10)))
    }

    @Test fun localLogRoundTrip() {
        val d = LocalDate(2027, 2, 10)
        val log = LocalSunnahLog().with(d, "fajr:pre")
        assertEquals(setOf("fajr:pre"), LocalSunnahLog.decode(LocalSunnahLog.encode(log)).done(d))
    }
}
