package com.mahyay.core.domain.tracking

import com.mahyay.core.domain.palm.PalmTree
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExcusedDaysTest {
    private fun d(n: Int) = LocalDate(2026, 12, n)

    @Test
    fun survivesStorageAndIgnoresBadParts() {
        val s = ExcusedDays.toggle(ExcusedDays.toggle(emptySet(), d(3)), d(2))
        assertEquals("2026-12-02,2026-12-03", ExcusedDays.encode(s))
        assertEquals(s, ExcusedDays.decode("2026-12-02,x,2026-12-03,"))
        assertEquals(setOf(d(3)), ExcusedDays.toggle(s, d(2)))
        assertEquals(emptySet<LocalDate>(), ExcusedDays.decode(null))
    }

    @Test
    fun theStreakPassesOverExcusedDaysWithoutCountingThem() {
        val active = setOf(d(1), d(2), d(3), d(8), d(9))
        val excused = setOf(d(4), d(5), d(6), d(7))
        assertEquals(2, Streak.calculate(active, d(9)))
        assertEquals(5, Streak.calculate(active, d(9), excused))
        // اليوم نفسه عذر، وما قبله متصل.
        assertEquals(3, Streak.calculate(setOf(d(1), d(2), d(3)), d(6), excused))
        // يوم ترك بلا عذر يقطعها كالمعتاد.
        assertEquals(2, Streak.calculate(active, d(9), excused - d(5)))
        assertEquals(0, Streak.calculate(emptySet(), d(6), excused))
    }

    @Test
    fun anExcusedDayIsNotAShortfall() {
        val p = PalmTree.day(d(5), emptyMap(), emptyList(), 3, TimeZone.UTC, excused = true)
        assertTrue(p.excused)
        assertEquals(5, p.prayers)
        assertFalse(p.fruitful) // لا تقصير، ولا ثمر بلا عمل
        val goal = Goal("g", "g", "", "daily", 1, "", 0, setOf(d(5)), "active", false, null)
        assertTrue(PalmTree.day(d(5), emptyMap(), listOf(goal), 3, TimeZone.UTC, excused = true).fruitful)
    }

    @Test
    fun activeDaysAreMeasuredWithoutExcusedOnes() {
        val s = Statistics.summarize(d(10), 7, mapOf(d(9) to mapOf("fajr" to "early")), emptyMap(), setOf(d(5), d(6), d(9)))
        assertEquals(1, s.activeDays)
        assertEquals(5, s.countedDays) // ٥ و٦ لا يُحسبان، و٩ فيه نشاط فيُحسب
    }
}
