package com.mahyay.core.domain.palm

import com.mahyay.core.domain.tracking.Goal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class PalmTreeTest {
    private val day = LocalDate(2026, 12, 29)
    private val zone = TimeZone.UTC
    private val five = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    private fun prayers(early: Int, onTime: Int = 5 - early) = five.take(early).associateWith { "early" } + five.drop(early).take(onTime).associateWith { "on_time" }
    private fun goal(id: String, done: Set<LocalDate> = emptySet(), hidden: Boolean = false, type: String = "daily", period: String = "day", times: Int = 1, created: String? = null) =
        Goal(id, id, "", type, 1, "", 0, done, "active", hidden, created?.let { Instant.parse(it) }, period, times)
    private fun palm(p: Map<String, String>, g: List<Goal> = emptyList(), challenge: Int = 1) = PalmTree.day(day, p, g, challenge, zone)

    @Test
    fun theFivePrayersAreTheBaseNotTheChallenge() {
        assertFalse(palm(prayers(early = 4, onTime = 0)).fruitful) // صلاة ناقصة: لا ثمر مهما بلغ التحدي
        assertFalse(palm(prayers(early = 0)).fruitful)
        assertTrue(palm(prayers(early = 1)).fruitful)
        assertFalse(palm(prayers(early = 2), challenge = 3).fruitful)
        assertEquals(0, palm(prayers(early = 0)).fronds)
        assertEquals(5, palm(prayers(early = 0)).prayers)
        assertEquals(4, palm(prayers(early = 1) + ("isha" to "missed")).prayers)
    }

    @Test
    fun goalsAreFrondsAndOneIsNeededWhenThereAreAny() {
        assertFalse(palm(prayers(1), listOf(goal("a"), goal("b"))).fruitful)
        val p = palm(prayers(1), listOf(goal("a", setOf(day)), goal("b"), goal("t", type = "target")))
        assertTrue(p.fruitful)
        assertEquals(2, p.fronds)
        assertEquals(7, p.slots)
    }

    @Test
    fun aGoalCountsOnlyWhileItExistedAndHidingItKeepsThePast() {
        assertEquals(0, PalmTree.goalsOn(listOf(goal("new", created = "2026-12-30T08:00:00Z")), day, zone).size)
        assertEquals(1, PalmTree.goalsOn(listOf(goal("h", setOf(day), hidden = true)), day, zone).size)
        assertEquals(0, PalmTree.goalsOn(listOf(goal("h", hidden = true)), day, zone).size)
    }

    @Test
    fun aWeeklyGoalReachedEarlierIsDoneForTheRestOfTheWeek() {
        val g = goal("w", setOf(LocalDate(2026, 12, 26), LocalDate(2026, 12, 27)), period = "week", times = 2)
        assertTrue(PalmTree.doneFor(g, day))
        assertFalse(PalmTree.doneFor(g.copy(timesPerPeriod = 3), day))
        assertEquals(0, palm(prayers(1), listOf(g)).logged) // لا يُعدّ منجزاً كل يوم في الإحصائيات
        assertFalse(PalmTree.doneFor(g, LocalDate(2027, 1, 2)))
    }

    @Test
    fun raisingTheChallengeKeepsThePast() {
        val raw = PalmTree.withChallenge(PalmTree.withChallenge(null, day, 1), LocalDate(2027, 1, 5), 4)
        assertEquals(1, PalmTree.challengeOn(raw, LocalDate(2027, 1, 4)))
        assertEquals(4, PalmTree.challengeOn(raw, LocalDate(2027, 1, 9)))
        assertEquals(1, PalmTree.challengeOn(raw, LocalDate(2026, 12, 1)))
        // أول اختيار لا يغيّر ما قبله أيضاً
        val first = PalmTree.withChallenge(null, day, 3)
        assertEquals(PalmTree.DEFAULT_CHALLENGE, PalmTree.challengeOn(first, LocalDate(2026, 12, 28)))
        assertEquals(3, PalmTree.challengeOn(first, day))
        assertEquals(PalmTree.DEFAULT_CHALLENGE, PalmTree.challengeOn("bad;:3;2026-12-01:9", day))
    }

    @Test
    fun everyMonthStartsANewGarden() {
        val key = { d: LocalDate -> "${d.year}-${d.month}" }
        val m = PalmTree.monthOf(day, key)
        assertEquals(31, m.size)
        assertEquals(LocalDate(2026, 12, 1), m.first())
        assertEquals(listOf(LocalDate(2026, 11, 1), LocalDate(2026, 12, 1)), PalmTree.lastMonths(day, 2, key))
    }
}
