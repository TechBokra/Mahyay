package com.mahyay.core.domain.hifz

import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.domain.hifz.HifzEvent.Advance
import com.mahyay.core.domain.hifz.HifzEvent.Change
import com.mahyay.core.domain.hifz.MiniIndex.ref
import com.mahyay.core.model.HijriDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HifzEngineTest {
    private val monday = LocalDate(2026, 1, 5)
    private fun day(n: Int) = monday.plus(n, DateTimeUnit.DAY)
    private val engine = HifzEngine(MiniIndex, HijriCalendar { HijriDate(1447, 7, it.day) })
    private val base = HifzPlan(HifzScope.Whole, DoseUnit.AYAH, 2, (1..7).toSet(), CatchUp.EXTEND)
    private fun start(plan: HifzPlan = base) = HifzState(plan, monday)
    private fun HifzState.on(n: Int) = engine.reduce(this, Advance(day(n)))
    private fun HifzState.assess(part: Part = Part.FRESH, rating: Rating = Rating.MASTERED) =
        engine.reduce(this, wird().assessment(part, rating))
    private fun HifzState.change(plan: HifzPlan) = engine.reduce(this, Change(date, plan))
    private fun HifzState.wird() = engine.today(this)
    private fun HifzState.end() = engine.completion(this).date
    private fun refs(first: Int, last: Int) = (first..last).map(::ref)

    @Test fun amma() {
        assertEquals(refs(16, 17), start(base.copy(scope = HifzScope.Amma)).wird().fresh)
    }

    @Test fun tabarak() {
        val s = start(base.copy(scope = HifzScope.Tabarak, dose = 8))
        assertEquals(refs(11, 15), s.wird().fresh)
        assertTrue(s.assess().on(1).wird().fresh.isEmpty())
    }

    @Test fun selectedJuz() {
        val s = start(base.copy(scope = HifzScope(2), unit = DoseUnit.PAGE))
        assertEquals(refs(6, 9), s.wird().fresh)
        assertEquals(listOf(ref(10)), s.assess().on(1).wird().fresh)
    }

    @Test fun whole() {
        val s = start(base.copy(dose = 9)).assess().on(1).assess().on(2)
        assertEquals(refs(19, 20), s.wird().fresh)
        assertEquals(day(2), s.assess().on(8).end())
    }

    @Test fun crossSurah() {
        val s = start(base.copy(unit = DoseUnit.PAGE, dose = 1))
        assertEquals(day(6), s.end())
        assertEquals(listOf(AyahRef(1, 4), AyahRef(1, 5), AyahRef(2, 1)), s.assess().on(1).wird().fresh)
    }

    @Test fun weekdays() {
        val s = start(base.copy(isoWeekdays = setOf(1, 4), dose = 5))
        assertEquals(2, s.plan.daysPerWeek)
        assertEquals(day(10), s.end())
        assertEquals(day(10), s.assess().on(3).end())
    }

    @Test fun rest() {
        val s = start(base.copy(isoWeekdays = setOf(1))).assess().on(1)
        assertTrue(s.wird().fresh.isEmpty())
        assertEquals(refs(1, 2), s.wird().recent)
        assertEquals(s, s.assess())
    }

    @Test fun calendar() {
        assertEquals(Completion(day(9), 1447, 7, 15), engine.completion(start(), 1))
    }

    @Test fun mastery() {
        val before = start()
        val after = before.assess()
        assertEquals(after, after.assess())
        assertTrue(before.memories.isEmpty())
        assertEquals(refs(3, 4), after.on(1).wird().fresh)
    }

    @Test fun recent() {
        val s = start().assess()
        assertTrue(s.wird().recent.isEmpty())
        assertEquals(refs(1, 2), s.on(7).wird().recent)
        assertTrue(s.on(7).assess(Part.RECENT).wird().recent.isEmpty())
        assertTrue(s.on(8).wird().recent.isEmpty())
    }

    @Test fun rotation() {
        val s = start().assess().on(1).assess().on(9).change(base.copy(isoWeekdays = setOf(1)))
        assertEquals(refs(1, 2), s.wird().distant)
        val next = s.assess(Part.DISTANT)
        assertTrue(next.wird().distant.isEmpty())
        assertEquals(refs(3, 4), next.on(10).wird().distant)
        assertEquals(refs(1, 2), next.on(10).assess(Part.DISTANT).on(11).wird().distant)
    }

    @Test fun retry() {
        val s = start().assess(Part.FRESH, Rating.REINFORCE).on(1)
            .assess(Part.RECENT, Rating.REINFORCE).on(2).assess(Part.RECENT, Rating.REINFORCE)
        assertEquals(refs(1, 2), s.wird().recent)
        assertTrue(s.wird().fresh.isEmpty())
        assertTrue(s.memories.isEmpty())
        val fixed = s.assess(Part.RECENT)
        assertEquals(refs(1, 2), fixed.memories.map { it.ref })
        assertEquals(refs(3, 4), fixed.wird().fresh)
        assertEquals(s.end(), fixed.end())
    }

    @Test fun oldRetry() {
        val s = start().assess().on(8).assess(Part.DISTANT, Rating.REINFORCE).on(9)
        assertEquals(refs(1, 2), s.wird().recent)
        assertTrue(s.wird().distant.isEmpty())
        val fixed = s.assess(Part.RECENT)
        assertTrue(fixed.wird().distant.isEmpty())
        assertTrue(fixed.on(10).wird().recent.isEmpty())
        assertEquals(refs(1, 2), fixed.on(10).wird().distant)
    }

    @Test fun extend() {
        val s = start().on(2)
        assertEquals(day(11), s.end())
        assertEquals(2, s.wird().fresh.size)
    }

    @Test fun spread() {
        val s = start(base.copy(catchUp = CatchUp.SPREAD)).on(2)
        assertEquals(4, s.debt)
        assertEquals(day(9), s.end())
        assertEquals(3, s.wird().fresh.size)
        val paid = s.assess().on(3).assess().on(4).assess().on(5).assess().on(6)
        assertEquals(0, paid.debt)
        assertEquals(2, paid.wird().fresh.size)
    }

    @Test fun oddDose() {
        val plan = base.copy(dose = 3, catchUp = CatchUp.SPREAD)
        assertEquals(4, start(plan).on(1).wird().fresh.size)
        val single = start(plan.copy(dose = 1)).on(1)
        assertEquals(1, single.wird().fresh.size)
        assertEquals(day(20), single.end())
    }

    @Test fun restCatchUp() {
        val s = start(base.copy(isoWeekdays = setOf(1), catchUp = CatchUp.REST_DAYS)).on(1)
        assertEquals(refs(1, 2), s.wird().fresh)
        assertTrue(s.assess().on(2).wird().fresh.isEmpty())
        assertEquals(s.end(), s.assess().on(2).end())
    }

    @Test fun missedRest() {
        val s = start(base.copy(isoWeekdays = setOf(1, 5))).assess().on(4)
        assertEquals(0, s.debt)
        assertEquals(4, s.on(11).debt)
    }

    @Test fun changeScope() {
        val s = start().assess().on(1).change(base.copy(scope = HifzScope.Amma)).assess().on(2)
        assertEquals(4, s.memories.size)
        assertEquals(refs(3, 4), s.change(base).wird().fresh)
        assertEquals(refs(18, 19), s.wird().fresh)
    }

    @Test fun changeUnit() {
        val s = start().assess().on(1).change(base.copy(unit = DoseUnit.PAGE, dose = 1))
        assertEquals(listOf(ref(3)), s.wird().fresh)
        assertEquals(day(7), s.end())
    }

    @Test fun roundTrip() {
        val s = start().assess().on(1).assess(Part.FRESH, Rating.REINFORCE)
        assertEquals(s, Json.decodeFromString<HifzState>(Json.encodeToString(s)))
        val review = s.wird().assessment(Part.RECENT, Rating.MASTERED)
        for (event in listOf<HifzEvent>(Advance(day(2)), review, Change(day(2), base))) {
            assertEquals(event, Json.decodeFromString<HifzEvent>(Json.encodeToString(event)))
        }
    }

    @Test fun staleAssessment() {
        val original = start(base.copy(scope = HifzScope.Amma))
        val delayed = original.wird().assessment(Part.FRESH, Rating.MASTERED)
        val changed = original.change(base.copy(scope = HifzScope.Tabarak))
        assertEquals(changed, engine.reduce(changed, delayed))
        val restored = changed.change(original.plan)
        assertEquals(restored, engine.reduce(restored, delayed))
        assertEquals(original, engine.reduce(original, delayed.copy(refs = refs(11, 12))))
        assertEquals(refs(11, 12), changed.assess().memories.map { it.ref })
    }

    @Test fun completedScopeWithUnrelatedPending() {
        val amma = base.copy(scope = HifzScope.Amma, dose = 5)
        val pending = start(amma).assess().on(1).change(amma.copy(scope = HifzScope.Tabarak))
            .assess(Part.FRESH, Rating.REINFORCE)
        assertEquals(day(1), pending.end())
        val returned = pending.change(amma)
        assertEquals(monday, returned.end())
        assertEquals(monday, returned.on(10).end())
        assertEquals(refs(11, 15), returned.on(10).wird().recent)
    }

    @Test fun finalDoseClearsDebt() {
        val plan = base.copy(scope = HifzScope.Amma, catchUp = CatchUp.SPREAD)
        val late = start(plan).assess().on(2)
        assertEquals(2, late.debt)
        assertEquals(refs(18, 20), late.wird().fresh)
        val completed = late.assess()
        assertEquals(0, completed.debt)
        assertEquals(day(2), completed.end())
        assertEquals(5, completed.memories.size)
    }

    @Test fun madinahPage502() {
        val real = HifzEngine(MadinahIndex, HijriCalendar { HijriDate(1447, 7, it.day) })
        val plan = base.copy(scope = HifzScope(26), unit = DoseUnit.PAGE, dose = 1)
        val first = real.today(start(plan))
        assertEquals(PageRange(AyahRef(45, 33), AyahRef(46, 5)), MadinahIndex.pageRange(502))
        assertEquals(25, MadinahIndex.juz(AyahRef(45, 37)))
        assertEquals(201, MadinahIndex.hizbQuarter(AyahRef(46, 1)))
        assertEquals((1..5).map { AyahRef(46, it) }, first.fresh)
        assertTrue(first.fresh.all { MadinahIndex.page(it) == 502 })
        val assessed = real.reduce(start(plan), first.assessment(Part.FRESH, Rating.MASTERED))
        val next = real.today(real.reduce(assessed, Advance(day(1))))
        assertEquals(AyahRef(46, 6), next.fresh.first())
        assertTrue(next.fresh.all { MadinahIndex.page(it) == 503 })
    }

    @Test fun invalid() {
        assertThrows(IllegalArgumentException::class.java) { base.copy(dose = 0) }
        assertThrows(IllegalArgumentException::class.java) { base.copy(isoWeekdays = emptySet()) }
        assertThrows(IllegalArgumentException::class.java) { base.copy(isoWeekdays = setOf(8)) }
        assertThrows(IllegalArgumentException::class.java) { HifzScope(31) }
        assertThrows(IllegalArgumentException::class.java) { start().on(-1) }
    }

    @Test
    fun scopeWithSeveralJuzOrSurahs() {
        val juzOf: (AyahRef) -> Int = { if (it.surah >= 78) 30 else if (it.surah >= 67) 29 else 1 }
        val two = HifzScope(juzs = setOf(1, 30))
        org.junit.Assert.assertTrue(two.contains(AyahRef(114, 1), juzOf))
        org.junit.Assert.assertFalse(two.contains(AyahRef(67, 1), juzOf))
        val kahf = HifzScope(surahs = setOf(18))
        org.junit.Assert.assertTrue(kahf.contains(AyahRef(18, 5), juzOf))
        org.junit.Assert.assertFalse(kahf.contains(AyahRef(19, 1), juzOf))
        org.junit.Assert.assertTrue(HifzScope().contains(AyahRef(2, 255), juzOf))
    }
}
