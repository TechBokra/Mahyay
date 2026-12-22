package com.mahyay.core.domain.fasting

import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class RamadanClockTest {
    private val base = Instant.parse("2027-02-10T00:00:00Z")
    private fun day(date: LocalDate, shift: Int) = DayTimes(
        date,
        mapOf(
            Prayer.FAJR to base + (shift * 24).hours + 3.hours,
            Prayer.SUNRISE to base + (shift * 24).hours + 4.hours + 30.minutes,
            Prayer.DHUHR to base + (shift * 24).hours + 10.hours,
            Prayer.ASR to base + (shift * 24).hours + 13.hours,
            Prayer.MAGHRIB to base + (shift * 24).hours + 15.hours + 40.minutes,
            Prayer.ISHA to base + (shift * 24).hours + 17.hours,
        ),
    )
    private val today = day(LocalDate(2027, 2, 10), 0)
    private val tomorrow = day(LocalDate(2027, 2, 11), 1)

    @Test fun beforeFajrCountsToTodaysFajr() {
        val p = RamadanClock.phase(base + 2.hours, today, tomorrow) as RamadanPhase.Night
        assertEquals(today[Prayer.FAJR], p.imsak)
        assertEquals(1.hours, p.remaining)
    }

    @Test fun duringDayCountsToMaghrib() {
        val p = RamadanClock.phase(base + 15.hours, today, tomorrow) as RamadanPhase.Fasting
        assertEquals(40.minutes, p.remaining)
    }

    @Test fun atFajrFastingStarts() {
        assertTrue(RamadanClock.phase(today[Prayer.FAJR], today, tomorrow) is RamadanPhase.Fasting)
    }

    @Test fun afterMaghribCountsToTomorrowsImsak() {
        val p = RamadanClock.phase(today[Prayer.MAGHRIB], today, tomorrow, imsakLeadMinutes = 10) as RamadanPhase.Night
        assertEquals(tomorrow[Prayer.FAJR], p.fajr)
        assertEquals(tomorrow[Prayer.FAJR] - 10.minutes, p.imsak)
        assertEquals(11.hours + 10.minutes, p.remaining)
    }

    @Test fun insideLeadWindowRemainingIsZeroNotNegative() {
        val p = RamadanClock.phase(base + 2.hours + 55.minutes, today, tomorrow, imsakLeadMinutes = 10) as RamadanPhase.Night
        assertEquals(kotlin.time.Duration.ZERO, p.remaining)
    }

    @Test fun leadIsBounded() {
        assertThrows(IllegalArgumentException::class.java) { RamadanClock.phase(base, today, tomorrow, imsakLeadMinutes = 61) }
    }
}
