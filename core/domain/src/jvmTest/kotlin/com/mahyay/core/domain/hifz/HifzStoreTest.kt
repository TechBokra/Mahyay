package com.mahyay.core.domain.hifz

import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class HifzStoreTest {
    private val plan = HifzPlan(HifzScope.Amma, DoseUnit.AYAH, 5, setOf(1, 2, 3, 4, 6, 7), CatchUp.SPREAD)

    @Test
    fun roundTrip() {
        val d = LocalDate(2026, 12, 19)
        val state = HifzState(
            plan = plan,
            date = d,
            memories = listOf(Memory(AyahRef(78, 1), d, reinforce = true)),
            pending = listOf(AyahRef(78, 2)),
            debt = 3,
            done = setOf(Part.FRESH),
            planRevision = 2,
        )
        assertEquals(state, HifzStore.decode(HifzStore.encode(state)))
    }

    @Test
    fun corruptOrEmptyIsNull() {
        assertNull(HifzStore.decode(null))
        assertNull(HifzStore.decode(""))
        assertNull(HifzStore.decode("{not json"))
    }

    @Test
    fun spansJoinOnlyContiguousAyahsOfOneSurah() {
        val refs = listOf(AyahRef(77, 49), AyahRef(77, 50), AyahRef(78, 1), AyahRef(78, 2), AyahRef(78, 4))
        assertEquals(
            listOf(AyahSpan(77, 49, 50), AyahSpan(78, 1, 2), AyahSpan(78, 4, 4)),
            AyahSpans.of(refs),
        )
        assertEquals(emptyList<AyahSpan>(), AyahSpans.of(emptyList()))
    }
}
