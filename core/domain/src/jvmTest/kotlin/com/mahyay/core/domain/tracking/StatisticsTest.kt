package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StatisticsTest {
    @Test fun summarizesWindow() {
        val t = LocalDate(2027, 2, 10)
        val s = Statistics.summarize(
            t, 7,
            prayers = mapOf(
                t to mapOf("fajr" to "early", "dhuhr" to "late", "asr" to "missed"),
                LocalDate(2027, 2, 9) to mapOf("fajr" to "on_time"),
                LocalDate(2027, 1, 1) to mapOf("fajr" to "early"),
            ),
            quran = mapOf(t to listOf(1, 2, 2), LocalDate(2027, 2, 5) to listOf(3)),
        )
        assertEquals(7, s.days.size)
        assertEquals(t, s.days.last().date)
        assertEquals(3, s.prayersDone)
        assertEquals(2, s.prayersOnTime)
        assertEquals(4, s.prayersLogged)
        assertEquals(50, s.onTimeRate)
        assertEquals(3, s.pagesRead)
        assertEquals(3, s.activeDays)
    }
}
