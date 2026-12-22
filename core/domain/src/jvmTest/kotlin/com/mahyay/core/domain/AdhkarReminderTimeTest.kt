package com.mahyay.core.domain

import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class AdhkarReminderTimeTest {
    private val fajr = Instant.parse("2027-02-10T03:10:00Z")
    private val day = DayTimes(LocalDate(2027, 2, 10), Prayer.entries.associateWith { fajr + (it.ordinal * 60).minutes })

    @Test fun afterPrayerAddsOffset() {
        assertEquals(fajr + 20.minutes, AdhkarReminderTime.MORNING_DEFAULT.at(day, TimeZone.UTC))
    }

    @Test fun fixedUsesClockTimeInZone() {
        val t = AdhkarReminderTime(null, 0, LocalTime(7, 30))
        assertEquals(Instant.parse("2027-02-10T05:30:00Z"), t.at(day, TimeZone.of("Africa/Cairo")))
    }

    @Test fun roundTrip() {
        listOf(AdhkarReminderTime.EVENING_DEFAULT, AdhkarReminderTime(null, 0, LocalTime(5, 5)), AdhkarReminderTime(Prayer.SUNRISE, 45, LocalTime(6, 0)))
            .forEach { assertEquals(it, AdhkarReminderTime.decode(it.encode(), AdhkarReminderTime.MORNING_DEFAULT)) }
    }

    @Test fun badInputFallsBack() {
        val d = AdhkarReminderTime.MORNING_DEFAULT
        listOf(null, "", "x", "FAJR|abc|06:00", "NOPE|10|06:00", "FAJR|999|06:00", "FAJR|10|25:00")
            .forEach { assertEquals(it, d, AdhkarReminderTime.decode(it, d)) }
    }
}
