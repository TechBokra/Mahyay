package com.mahyay.core.domain

import com.mahyay.core.content.AdhkarEntry
import com.mahyay.core.content.AdhkarSection
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.MinuteAdjustments
import com.mahyay.core.model.Prayer
import com.mahyay.core.model.SourcedText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class AdhkarTest {
    private val cairo = TimeZone.of("Africa/Cairo")
    private val morning = Instant.parse("2026-01-01T05:00:00Z")
    private val counter = AdhkarCounter((1..3).map { i ->
        AdhkarEntry("e$i", if (i == 3) 2 else 1, i, SourcedText("نص تجريبي $i", "test-fixture", "test-$i"), i)
    })

    @Test fun completionRequiresEveryEntryAndResetOnlyAffectsOne() {
        val first = counter.increment(null, "e1", morning, cairo)
        var day = counter.increment(first, "e2", morning, cairo)
        assertFalse(counter.isComplete(day, 1, morning, cairo))
        repeat(4) { day = counter.increment(day, "e2", morning, cairo) }
        assertEquals(2, counter.count(day, "e2", morning, cairo))
        assertTrue(counter.isComplete(day, 1, morning, cairo))
        assertFalse(counter.isComplete(day, 2, morning, cairo))
        assertEquals(first, counter.reset(day, "e2", morning, cairo))
        assertFalse(counter.isComplete(first, 1, morning, cairo))
        assertThrows(IllegalArgumentException::class.java) { counter.reset(day, "missing", morning, cairo) }
    }

    @Test fun malformedCountersCannotShareProgress() {
        val entry = AdhkarEntry("a", 1, 1, SourcedText("نص تجريبي 1", "test-fixture", "test-1"), 1)
        for (bad in listOf(entry, entry.copy(id = " a"), entry.copy(id = " "), entry.copy(id = "b", chapterNumber = 0))) {
            assertThrows(IllegalArgumentException::class.java) { AdhkarCounter(listOf(entry, bad)) }
        }
    }

    @Test fun resetsAtLocalMidnightNotUtc() {
        val now = Instant.parse("2025-12-31T22:00:00Z")
        val previous = counter.increment(null, "e1", now - 1.minutes, cairo)
        assertEquals(0, counter.count(previous, "e1", now, cairo))
        assertEquals(AdhkarDay(LocalDate(2026, 1, 1)), counter.current(previous, now, cairo))
        assertEquals(1, counter.count(previous, "e1", now, TimeZone.UTC))
        assertEquals(mapOf("e2" to 1), counter.increment(previous, "e2", now, cairo).counts)
    }

    @Test fun cairoSkippedMidnightAndRepeatedHour() {
        val jump = Instant.parse("2024-04-25T22:00:00Z")
        val before = counter.increment(null, "e1", jump - 1.minutes, cairo)
        assertEquals(1, jump.toLocalDateTime(cairo).hour)
        assertFalse(counter.isComplete(before, 1, jump, cairo))
        val first = Instant.parse("2024-10-31T20:30:00Z")
        val repeated = first + 60.minutes
        assertEquals(first.toLocalDateTime(cairo), repeated.toLocalDateTime(cairo))
        val day = counter.increment(null, "e2", first, cairo)
        assertEquals(2, counter.increment(day, "e2", repeated, cairo).counts.getValue("e2"))
        assertEquals(0, counter.count(day, "e2", repeated + 30.minutes, cairo))
    }

    private val calculator = PrayerTimesCalculator()
    private val planner = AdhkarReminders(calculator)
    private val point = GeoPoint(30.0444, 31.2357)
    private val settings = CalcSettings(countryCode = "EG", adjustments = MinuteAdjustments(asr = 3))
    private fun plan(date: LocalDate, delay: Int, start: LocalTime = LocalTime(7, 0)) =
        planner.forDay(date, cairo, point, settings, start, LocalTime(18, 30), delay)

    @Test fun localTimesFollowDstAndPrayerDelayUsesTheAdjustedInstants() {
        for (date in listOf(LocalDate(2024, 4, 25), LocalDate(2024, 4, 26), LocalDate(2024, 11, 1))) {
            val reminders = plan(date, 12)
            assertEquals(7, reminders.size)
            assertEquals(reminders.sortedBy { it.at }, reminders)
            for ((section, time) in mapOf(AdhkarSection.MORNING to LocalTime(7, 0), AdhkarSection.EVENING to LocalTime(18, 30))) {
                val local = reminders.single { it.section == section }.at.toLocalDateTime(cairo)
                assertEquals(date, local.date)
                assertEquals(time, local.time)
            }
            val times = calculator.dayTimes(point, date, settings)
            assertTrue(reminders.none { it.prayer == Prayer.SUNRISE })
            for (prayer in Prayer.entries.filter { it.hasAdhan }) {
                val item = reminders.single { it.prayer == prayer }
                assertEquals(AdhkarSection.AFTER_PRAYER, item.section)
                assertEquals(times[prayer] + 12.minutes, item.at)
            }
        }
    }

    @Test fun gapMovesForwardAndOverlapProducesOneEarlierReminder() {
        val gap = plan(LocalDate(2024, 4, 26), 0, LocalTime(0, 30))
        assertEquals(Instant.parse("2024-04-25T22:30:00Z"), gap.single { it.section == AdhkarSection.MORNING }.at)
        val overlap = planner.forDay(LocalDate(2024, 10, 31), cairo, point, settings, LocalTime(7, 0), LocalTime(23, 30), 0)
        assertEquals(Instant.parse("2024-10-31T20:30:00Z"), overlap.single { it.section == AdhkarSection.EVENING }.at)
    }

    @Test fun delayCanCrossMidnightWithoutChangingPrayerIdentity() {
        val date = LocalDate(2026, 1, 1)
        val isha = calculator.dayTimes(point, date, settings)[Prayer.ISHA]
        assertEquals(isha, plan(date, 0).single { it.prayer == Prayer.ISHA }.at)
        val late = plan(date, 360).single { it.prayer == Prayer.ISHA }
        assertEquals(isha + 360.minutes, late.at)
        assertEquals(LocalDate(2026, 1, 2), late.at.toLocalDateTime(cairo).date)
        assertThrows(IllegalArgumentException::class.java) { plan(date, -1) }
    }
}
