package com.mahyay.core.domain.fasting

import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.model.HijriDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

// Synthetic calendar: odd months have 30 days, even months 29.
// Day zero is a Monday and the first day of month 10.
internal fun dateAt(delta: Int) = LocalDate(2026, 1, 5).plus(delta, DateTimeUnit.DAY)

internal val fixtureCalendar = HijriCalendar { date ->
    val absolute = 266 + dateAt(0).daysUntil(date)
    val withinYear = absolute % 354
    val pair = withinYear / 59
    val inPair = withinYear % 59
    val month = 2 * pair + if (inPair < 30) 1 else 2
    HijriDate(1447 + absolute / 354, month, if (inPair < 30) inPair + 1 else inPair - 29)
}

class FastingCalendarTest {
    @Test fun datesWithOverlappingPatternsUseTheSuppliedTable() {
        val settings = FastingSettings()
        val calendar = FastingCalendar(fixtureCalendar, 0)
        val monday = calendar.day(dateAt(0))
        assertTrue(monday.reminderIds(settings).isEmpty())
        val custom = settings.copy(excluded = settings.excluded - DayId.EID_FITR)
        assertEquals(setOf(DayId.MONDAY), monday.reminderIds(custom))
        val overlap = calendar.day(dateAt(71))
        assertEquals(HijriDate(1447, 12, 13), overlap.hijri)
        assertTrue(overlap.reminderIds(settings).isEmpty())
        val changed = settings.copy(excluded = settings.excluded - DayId.TASHRIQ)
        assertEquals(setOf(DayId.WHITE_DAYS), overlap.reminderIds(changed))
    }

    @Test fun allAnnualAndMonthlyPatternsUseTheAdjustedDate() {
        val settings = FastingSettings()
        for (offset in -1..1) {
            val calendar = FastingCalendar(fixtureCalendar, offset)
            fun ids(day: Int) = calendar.day(dateAt(day - offset)).reminderIds(settings)
            assertTrue(DayId.ARAFAH in ids(67))
            for (day in 68..71) assertTrue(ids(day).isEmpty())
            assertTrue(DayId.TASUA in ids(96))
            assertTrue(DayId.ASHURA in ids(97))
            for (day in 100..102) assertTrue(DayId.WHITE_DAYS in ids(day))
            assertFalse(DayId.WHITE_DAYS in ids(103))
        }
    }

    @Test fun offsetMovesLunarDateOnly() {
        val previous = FastingCalendar(fixtureCalendar, -1).day(dateAt(0))
        assertEquals(HijriDate(1447, 9, 30), previous.hijri)
        assertTrue(previous.matches(DayPattern.Weekly(DayOfWeek.MONDAY)))
        assertFalse(previous.matches(DayPattern.Lunar(10, 1..1)))
        val next = FastingCalendar(fixtureCalendar, 1).day(dateAt(28))
        assertEquals(HijriDate(1447, 11, 1), next.hijri)
        assertTrue(next.matches(DayPattern.Weekly(DayOfWeek.MONDAY)))
    }

    @Test fun firstDayAndPreviousDayChooseDifferentDeadlines() {
        for (offset in -1..1) {
            val calendar = FastingCalendar(fixtureCalendar, offset)
            val first = dateAt(-30 - offset)
            assertEquals(first, calendar.nextRamadan(dateAt(-31 - offset)))
            assertEquals(dateAt(324 - offset), calendar.nextRamadan(first))
            assertEquals(dateAt(324 - offset), calendar.nextRamadan(dateAt(10)))
        }
    }

    @Test fun missingFirstDayCannotExtendDeadlineToTheNextYear() {
        val skipped = HijriCalendar { date ->
            if (date == dateAt(-30)) HijriDate(1447, 9, 2) else fixtureCalendar.toHijri(date)
        }
        for (offset in -1..1) {
            assertThrows(IllegalArgumentException::class.java) {
                FastingScheduler(skipped, offset).makeup(dateAt(-31 - offset), MakeupDays.Count(1))
            }
        }
    }

    @Test fun invalidInputsFailWithoutAnUnboundedSearch() {
        assertThrows(IllegalArgumentException::class.java) { FastingCalendar(fixtureCalendar, 2) }
        assertThrows(IllegalArgumentException::class.java) { DayPattern.Lunar(13, 1..1) }
        assertThrows(IllegalArgumentException::class.java) { DayPattern.Lunar(null, 30..29) }
        val stuck = FastingCalendar(HijriCalendar { HijriDate(1447, 1, 1) }, 0)
        assertThrows(IllegalArgumentException::class.java) { stuck.nextRamadan(dateAt(0)) }
    }
}
