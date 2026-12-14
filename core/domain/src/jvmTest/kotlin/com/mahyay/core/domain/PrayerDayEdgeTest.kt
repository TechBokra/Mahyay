package com.mahyay.core.domain

import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class PrayerDayEdgeTest {
    private val calculator = PrayerTimesCalculator()
    private val prayers = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

    private fun checkDay(date: LocalDate, zone: TimeZone, day: DayTimes) {
        val label = "$zone $date"
        assertEquals(label, date, day.date)
        assertEquals(label, Prayer.entries.toSet(), day.times.keys)
        val times = Prayer.entries.map { day[it] }
        val local = times.map { it.toLocalDateTime(zone) }
        assertTrue("$label $local", local.all { it.date == date })
        assertTrue("$label $times", times.zipWithNext().all { (a, b) -> a < b })
        assertTrue("$label $local", local.zipWithNext().all { (a, b) -> a < b })
    }

    private fun checkPlan(now: Instant, zone: TimeZone, expected: DayTimes, times: (LocalDate) -> DayTimes) {
        val planned = NextAdhanPlanner.plan(emptyMap(), now, zone, times)
        assertEquals("$zone $now", prayers.associateWith { expected[it] }, planned)
        assertTrue("$zone $now", planned.values.all { it > now })
        assertEquals(prayers.size, planned.values.toSet().size)
    }

    // نستخدم لحظة التحويل نفسها لأن بعض المناطق تحذف منتصف الليل أو تكرر آخر ساعة من اليوم.
    private fun transitions(
        id: String, country: String, point: GeoPoint, year: Int, shifts: List<Int>, months: Long = 12,
    ) {
        val jvmZone = ZoneId.of(id)
        val zone = TimeZone.of(id)
        val first = java.time.LocalDate.of(year, 1, 1)
        val start = first.atStartOfDay(jvmZone).toInstant()
        val end = first.plusMonths(months).atStartOfDay(jvmZone).toInstant()
        val changes = generateSequence(jvmZone.rules.nextTransition(start)) {
            jvmZone.rules.nextTransition(it.instant)
        }.takeWhile { it.instant < end }.toList()
        assertEquals("$id $year", shifts, changes.map { it.duration.toHours().toInt() })
        val times = { date: LocalDate -> calculator.dayTimes(point, date, CalcSettings(countryCode = country)) }
        for (change in changes) {
            val instant = Instant.fromEpochSeconds(change.instant.epochSecond)
            // أول نهار بعد التغيير، حتى عند رجوع الساعة من 00 إلى 23 في القاهرة.
            val morning = change.instant.atZone(jvmZone).plusHours(6).toLocalDate()
            val days = (-1L..1L).map { offset ->
                val date = LocalDate.parse(morning.plusDays(offset).toString())
                times(date).also { checkDay(date, zone, it) }
            }
            val all = days.flatMap { day -> Prayer.entries.map { day[it] } }
            assertTrue("$id $change", all.zipWithNext().all { (a, b) -> a < b })
            for (prayer in Prayer.entries) {
                val before = days[0][prayer].toLocalDateTime(zone).time
                val after = days[1][prayer].toLocalDateTime(zone).time
                val delta = (after.hour - before.hour) * 60 + after.minute - before.minute
                assertTrue("$id $change $prayer $delta", delta - change.duration.toMinutes() in -5L..5L)
            }
            checkPlan(instant - 1.seconds, zone, days[1], times)
            checkPlan(instant, zone, days[1], times)
            checkPlan(instant + 1.seconds, zone, days[1], times)
            if (change.duration.isNegative) {
                // الساعة المكررة: لحظتان مختلفتان لهما الوقت المحلي نفسه، والخطة واحدة لهما.
                val half = change.duration.abs().toMinutes().minutes / 2
                val first = instant - half
                val second = instant + half
                assertEquals("$id $change", first.toLocalDateTime(zone), second.toLocalDateTime(zone))
                assertEquals("$id $change", change.duration.abs().toMinutes().minutes, second - first)
                checkPlan(first, zone, days[1], times)
                checkPlan(second, zone, days[1], times)
            }
        }
    }

    @Test
    fun cairoSinceReintroduction() {
        for (year in 2023..2026) {
            transitions("Africa/Cairo", "EG", GeoPoint(30.0444, 31.2357), year, listOf(1, -1))
        }
    }

    @Test
    fun jerusalem() = transitions("Asia/Jerusalem", "PS", GeoPoint(31.7683, 35.2137), 2026, listOf(1, -1))

    @Test
    fun casablancaRamadanSuspension() =
        transitions("Africa/Casablanca", "MA", GeoPoint(33.5731, -7.5898), 2026, listOf(-1, 1), months = 6)

    @Test
    fun ammanHistoricalChangesAndCurrentFixedOffset() {
        val point = GeoPoint(31.9539, 35.9106)
        transitions("Asia/Amman", "JO", point, 2021, listOf(1, -1))
        transitions("Asia/Amman", "JO", point, 2026, emptyList())
        val zone = TimeZone.of("Asia/Amman")
        for (month in listOf(1, 7)) {
            val date = LocalDate(2026, month, 15)
            val day = calculator.dayTimes(point, date, CalcSettings(countryCode = "JO"))
            checkDay(date, zone, day)
            assertEquals(10800, ZoneId.of(zone.id).rules.getOffset(java.time.Instant.ofEpochSecond(day[Prayer.DHUHR].epochSeconds)).totalSeconds)
        }
    }

    @Test
    fun midnightAfterIshaAndBeforeFajr() {
        val zone = TimeZone.of("Africa/Cairo")
        val times = { date: LocalDate ->
            calculator.dayTimes(GeoPoint(30.0444, 31.2357), date, CalcSettings(countryCode = "EG"))
        }
        val yesterday = times(LocalDate(2025, 12, 31))
        val today = times(LocalDate(2026, 1, 1))
        val midnight = Instant.parse("2025-12-31T22:00:00Z")
        checkPlan(yesterday[Prayer.ISHA] + 1.seconds, zone, today, times)
        checkPlan(midnight, zone, today, times)
        val fajr = today[Prayer.FAJR]
        checkPlan(fajr - 1.seconds, zone, today, times)
        val atFajr = NextAdhanPlanner.plan(emptyMap(), fajr, zone, times)
        assertEquals(times(LocalDate(2026, 1, 2))[Prayer.FAJR], atFajr[Prayer.FAJR])
        for (prayer in prayers.drop(1)) assertEquals(today[prayer], atFajr[prayer])
    }

    private fun june(id: String, country: String, point: GeoPoint) {
        val zone = TimeZone.of(id)
        for (day in 1..30) {
            val date = LocalDate(2026, 6, day)
            checkDay(date, zone, calculator.dayTimes(point, date, CalcSettings(countryCode = country)))
        }
    }

    @Test
    fun osloInJune() = june("Europe/Oslo", "NO", GeoPoint(59.9139, 10.7522))

    @Test
    fun londonInJune() = june("Europe/London", "GB", GeoPoint(51.5074, -0.1278))
}
