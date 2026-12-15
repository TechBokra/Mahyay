package com.mahyay.core.domain.fasting

import kotlinx.datetime.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FastingSchedulerTest {
    private val scheduler = FastingScheduler(fixtureCalendar)
    private fun dates(vararg days: Int) = days.map(::dateAt)

    @Test fun countAndMissedDatesProduceTheSameAutomaticSlots() {
        val byCount = scheduler.makeup(dateAt(0), MakeupDays.Count(3))
        val byDate = scheduler.makeup(dateAt(0), MakeupDays.Missed(dates(-3, -2, -1).toSet()))
        assertEquals(byCount, byDate)
        assertEquals(dates(3, 7, 10), byCount.dates)
        assertEquals(dateAt(324), byCount.nextRamadan)
        assertEquals(ScheduleWarning.NONE, byCount.warning)
    }

    @Test fun manualSelectionRespectsBothBoundsAndExclusions() {
        val selected = ScheduleMode.Manual(dates(324, 325, 323, 68, 69, 70, 71, 0, -1, 2, 1).toSet())
        val result = scheduler.makeup(dateAt(0), MakeupDays.Count(4), selected)
        assertEquals(dates(1, 2, 323), result.dates)
        assertEquals(3, result.available)
        assertEquals(1, result.unscheduled)
        assertEquals(ScheduleWarning.INSUFFICIENT, result.warning)
    }

    @Test fun deadlineWarningsUseActualSlots() {
        val start = dateAt(322)
        val exact = scheduler.makeup(start, MakeupDays.Count(1))
        assertEquals(listOf(start), exact.dates)
        assertEquals(ScheduleWarning.TIGHT, exact.warning)
        val short = scheduler.makeup(start, MakeupDays.Count(2))
        assertEquals(ScheduleWarning.INSUFFICIENT, short.warning)
        assertEquals(1, short.unscheduled)
        assertEquals(ScheduleWarning.NONE, scheduler.makeup(dateAt(323), MakeupDays.Count(0)).warning)
        val early = FastingScheduler(fixtureCalendar, settings = FastingSettings(warningMargin = 1))
        assertEquals(ScheduleWarning.TIGHT, early.makeup(dateAt(318), MakeupDays.Count(1)).warning)
    }

    @Test fun offsetChangesTheLastManualSlot() {
        val selected = ScheduleMode.Manual(dates(322, 323, 324, 325).toSet())
        for (offset in -1..1) {
            val result = FastingScheduler(fixtureCalendar, offset).makeup(dateAt(322), MakeupDays.Count(4), selected)
            assertEquals(dateAt(324 - offset), result.nextRamadan)
            assertEquals(dateAt(323 - offset), result.dates.last())
        }
    }

    @Test fun startingDuringRamadanSkipsCurrentMonth() {
        val result = scheduler.makeup(dateAt(-30), MakeupDays.Count(1))
        assertEquals(dates(3), result.dates)
        assertEquals(dateAt(324), result.nextRamadan)
    }

    @Test fun customRulesChangeBothSchedules() {
        val settings = FastingSettings(
            automaticDays = setOf(DayOfWeek.TUESDAY),
            excluded = mapOf(DayId.EID_FITR to DayPattern.Lunar(10, 2..2)),
            reminders = mapOf(DayId.WHITE_DAYS to DayPattern.Lunar(10, 2..3)),
        )
        val custom = FastingScheduler(fixtureCalendar, settings = settings)
        assertEquals(dates(8), custom.makeup(dateAt(0), MakeupDays.Count(1)).dates)
        assertEquals(listOf(FastingReminder(dateAt(2), setOf(DayId.WHITE_DAYS))), custom.reminders(dateAt(0), dateAt(3)))
    }

    @Test fun remindersMergeOnTheSameDay() {
        val result = scheduler.reminders(dateAt(0), dateAt(16))
        assertEquals(result.map { it.date }.distinct().sorted(), result.map { it.date })
        assertEquals(setOf(DayId.THURSDAY, DayId.SIX_SHAWWAL), result.single { it.date == dateAt(3) }.ids)
        assertEquals(setOf(DayId.MONDAY, DayId.WHITE_DAYS), result.single { it.date == dateAt(14) }.ids)
        assertEquals(dates(1, 2, 3, 4, 5, 6), result.filter { DayId.SIX_SHAWWAL in it.ids }.map { it.date })
    }

    @Test fun completedDatesReduceOnlyTheirOwnYearAndIdentifier() {
        val result = scheduler.reminders(dateAt(3), dateAt(363), dates(1, 2, 3).toSet())
        assertEquals(setOf(DayId.THURSDAY), result.first().ids)
        val shawwal = result.filter { DayId.SIX_SHAWWAL in it.ids }
        assertEquals(dates(4, 5, 6, 355, 356, 357, 358, 359, 360), shawwal.map { it.date })
    }

    @Test fun allOptionsStopAtTarget() {
        val all = FastingScheduler(fixtureCalendar, settings = FastingSettings(showAllShawwalOptions = true))
        assertEquals(28, all.reminders(dateAt(0), dateAt(30)).count { DayId.SIX_SHAWWAL in it.ids })
        val done = dates(1, 2, 3, 4, 5, 6).toSet()
        val rest = all.reminders(dateAt(7), dateAt(30), done)
        assertFalse(rest.any { DayId.SIX_SHAWWAL in it.ids })
        assertTrue(rest.any { DayId.MONDAY in it.ids })
    }

    @Test fun invalidInputs() {
        assertThrows(IllegalArgumentException::class.java) { MakeupDays.Count(-1) }
        assertThrows(IllegalArgumentException::class.java) {
            scheduler.makeup(dateAt(0), MakeupDays.Missed(setOf(dateAt(1))))
        }
        assertThrows(IllegalArgumentException::class.java) { scheduler.reminders(dateAt(2), dateAt(1)) }
        assertThrows(IllegalArgumentException::class.java) { FastingSettings(warningMargin = -1) }
    }
}
