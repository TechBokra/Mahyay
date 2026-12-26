package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalsTest {
    @Test fun parsesLegacyGoal() {
        val doc = Json.parseToJsonElement(
            """{"title":"هدف الوتر","icon":"🌙","type":"witr_prayer","targetAmount":3,"unit":"ركعة",
                "currentProgress":0,"completedDays":["2027-02-09T22:00:00Z","2027-02-10T22:00:00Z"],
                "status":"active","isHidden":false,"createdAt":"2026-01-01T00:00:00Z"}""",
        ) as JsonObject
        val g = Goal.from("system_witr_prayer", doc, TimeZone.of("Africa/Cairo"))
        assertTrue(g.isDaily)
        assertTrue(g.isSystem)
        assertTrue(g.doneOn(LocalDate(2027, 2, 10)))
        assertTrue(g.doneOn(LocalDate(2027, 2, 11)))
        assertFalse(g.doneOn(LocalDate(2027, 2, 9)))
    }

    @Test fun defaultsForMissingFields() {
        val g = Goal.from("x", JsonObject(emptyMap()), TimeZone.UTC)
        assertEquals("🎯", g.icon)
        assertEquals(1, g.targetAmount)
        assertEquals("active", g.status)
        assertEquals(3, Goal.SYSTEM.size)
    }

    @Test
    fun weeklyGoalCountsDaysFromSaturday() {
        val base = Goal.from("w", JsonObject(emptyMap()), TimeZone.UTC)
        val wed = kotlinx.datetime.LocalDate(2026, 12, 30) // أربعاء
        val g = base.copy(period = Goal.PERIOD_WEEK, timesPerPeriod = 2,
            completedDays = setOf(kotlinx.datetime.LocalDate(2026, 12, 26), kotlinx.datetime.LocalDate(2026, 12, 25)))
        assertEquals(kotlinx.datetime.LocalDate(2026, 12, 26), g.periodRange(wed).start)
        assertEquals(1, g.doneInPeriod(wed))
        assertFalse(g.periodComplete(wed))
        assertTrue(g.copy(completedDays = g.completedDays + wed).periodComplete(wed))
    }

    @Test
    fun quranReadingGoalLinksToKhatma() {
        val g = Goal.from("system_quran_reading_daily", JsonObject(mapOf("type" to kotlinx.serialization.json.JsonPrimitive("quran_reading"))), TimeZone.UTC)
        assertEquals(Goal.LINK_KHATMA, g.effectiveLink)
    }

    private fun goal(type: String, link: String? = null, unit: String = "صفحة", amount: Int = 10) =
        Goal.from("g", JsonObject(emptyMap()), TimeZone.UTC).copy(type = type, link = link, unit = unit, targetAmount = amount)

    private fun nafilah(id: String, subType: String) =
        NawafilItem(id, NawafilType.PRAYER, subType, subType, "", 5, true, 0)

    @Test
    fun systemGoalsLinkToTheirNawafil() {
        val witr = nafilah("a", "صلاة الوتر")
        val duha = nafilah("b", "صلاة الضحى")
        assertTrue(goal("witr_prayer").linksTo(witr))
        assertFalse(goal("witr_prayer").linksTo(duha))
        assertTrue(goal("duha_prayer").linksTo(duha))
        assertFalse(goal("daily").linkedToNawafil)
        assertFalse(goal("daily").linksTo(witr))
        assertTrue(goal("daily", Goal.LINK_NAWAFIL_PREFIX + "a").linksTo(witr))
        assertFalse(goal("quran_reading").linkedToNawafil)
    }

    /** أسماء الأقسام في المحتوى المنشور فعلاً، لا في الاختبار وحده. */
    @Test
    fun shippedNawafilContainDuhaAndWitr() {
        val raw = java.io.File("../../shared/ui/src/commonMain/composeResources/files/nawafil/nawafil-1.3.1.json").readText()
        val items = NawafilContent.parse(raw).items
        Goal.SYSTEM.filter { it.type != "quran_reading" }.forEach { s -> assertEquals(s.id, 1, items.count { goal(s.type).linksTo(it) }) }
    }

    @Test
    fun quranPagesNeeded() {
        val g = goal("quran_reading")
        assertEquals(10, g.quranPagesNeeded(null))
        assertEquals(10, g.quranPagesNeeded(0))
        assertEquals(5, g.quranPagesNeeded(5))
        assertEquals(10, g.quranPagesNeeded(21))
        assertEquals(21, goal("daily", Goal.LINK_KHATMA, unit = "", amount = 1).quranPagesNeeded(21))
    }

    @Test
    fun mushafPageCountsInWirdOnlyWhenExpected() {
        val day = LocalDate(2026, 12, 26)
        val k = com.mahyay.core.domain.khatma.KhatmaState(day, 302) // صفحتان يومياً
        val one = com.mahyay.core.domain.khatma.Khatma.recordFromMushaf(k, day, 1)
        assertEquals(listOf(1), one.log[day])
        assertEquals(one, com.mahyay.core.domain.khatma.Khatma.recordFromMushaf(one, day, 300))
        val three = com.mahyay.core.domain.khatma.Khatma.recordFromMushaf(com.mahyay.core.domain.khatma.Khatma.recordFromMushaf(one, day, 2), day, 3)
        assertEquals(listOf(1, 2, 3), three.log[day])
        assertEquals(k, com.mahyay.core.domain.khatma.Khatma.recordFromMushaf(k, LocalDate(2026, 12, 25), 1))
    }

    @Test
    fun quranLogRoundTrip() {
        val day = LocalDate(2026, 12, 26)
        val log = LocalQuranLog().with(day, listOf(1, 1, 604, 605, 0))
        assertEquals(setOf(1, 604), LocalQuranLog.decode(LocalQuranLog.encode(log)).pages(day))
        assertEquals(emptySet<Int>(), LocalQuranLog.decode("x").pages(day))
    }
}
