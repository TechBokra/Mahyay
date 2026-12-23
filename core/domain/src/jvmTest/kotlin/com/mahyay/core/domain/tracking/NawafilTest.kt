package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NawafilTest {
    @Test fun dedupePrefersMostCompleteThenFiltersActive() {
        val raw = """[
          {"id":"a","type":"fasting","subType":"عرفة","title":"ع","evidence":"","points":5,"isActive":true,"order":1},
          {"id":"b","type":"fasting","subType":"عرفة","title":"ع","evidence":"دليل","points":5,"isActive":false,"order":1,"timeDescription":"t"},
          {"id":"c","type":"fasting","subType":"اثنين","title":"ا","evidence":"د","points":5,"isActive":true,"order":0},
          {"id":"d","type":"sadaqah","subType":"","title":"x","evidence":"","points":10,"isActive":true,"order":2},
          {"id":"e","type":"sadaqah","subType":"","title":"y","evidence":"","points":10,"isActive":true,"order":1}
        ]"""
        val c = NawafilContent.parse(raw)
        // الأكمل (b) غير مفعّل، فلا يحل محله المستند الفارغ (a)، كما في 1.3.1
        assertEquals(listOf("c"), c.byType(NawafilType.FASTING).map { it.id })
        assertEquals(listOf("e", "d"), c.byType(NawafilType.SADAQAH).map { it.id })
        assertEquals("nawafil_c", c.byType(NawafilType.FASTING).single().rewardId)
    }

    @Test fun bundledContent() {
        val raw = java.io.File("../../shared/ui/src/commonMain/composeResources/files/nawafil/nawafil-1.3.1.json").readText()
        val c = NawafilContent.parse(raw)
        assertEquals(14, c.items.size)
        assertEquals(7, c.byType(NawafilType.PRAYER).size)
        assertEquals(1, c.byType(NawafilType.FASTING).size)
        assertTrue(c.items.none { it.prayerTime?.contains('\uf0b7') == true })
    }

    @Test fun localLog() {
        val d = LocalDate(2027, 2, 10)
        val log = LocalNawafilLog().with(d, "nawafil_x")
        assertEquals(setOf("nawafil_x"), LocalNawafilLog.decode(LocalNawafilLog.encode(log)).done(d))
    }
}
