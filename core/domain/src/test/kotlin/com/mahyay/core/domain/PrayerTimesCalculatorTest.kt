package com.mahyay.core.domain

import com.mahyay.core.model.AsrSchool
import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.HijriDate
import com.mahyay.core.model.MinuteAdjustments
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

class PrayerTimesCalculatorTest {

    private val cairo = GeoPoint(30.0444, 31.2357)
    private val makkah = GeoPoint(21.4225, 39.8262)
    private val egypt = CalcSettings(countryCode = "EG")
    private val calc = PrayerTimesCalculator()

    @Test
    fun timesAreInOrderAndOnWholeMinutes() {
        val t = calc.dayTimes(cairo, LocalDate(2026, 12, 12), egypt)
        val ordered = Prayer.entries.map { t[it] }
        assertEquals(ordered.sorted(), ordered)
        ordered.forEach { assertEquals(0L, it.epochSeconds % 60) }
    }

    @Test
    fun countryResolvesMethodAndManualChoiceWins() {
        assertEquals(CalcMethod.EGYPTIAN, calc.resolvedMethod(egypt))
        assertEquals(CalcMethod.UMM_AL_QURA, calc.resolvedMethod(CalcSettings(countryCode = "SA")))
        assertEquals(CalcMethod.MUSLIM_WORLD_LEAGUE, calc.resolvedMethod(CalcSettings()))
        assertEquals(CalcMethod.KARACHI, calc.resolvedMethod(CalcSettings(countryCode = "EG", method = CalcMethod.KARACHI)))
    }

    @Test
    fun hanafiAsrIsLaterThanShafi() {
        val d = LocalDate(2027, 3, 20)
        val shafi = calc.dayTimes(cairo, d, egypt)[Prayer.ASR]
        val hanafi = calc.dayTimes(cairo, d, egypt.copy(asr = AsrSchool.HANAFI))[Prayer.ASR]
        assertTrue("hanafi=$hanafi shafi=$shafi", hanafi.epochSeconds - shafi.epochSeconds >= 30 * 60)
    }

    @Test
    fun userAdjustmentShiftsByWholeMinutes() {
        val d = LocalDate(2027, 3, 20)
        val base = calc.dayTimes(cairo, d, egypt)
        val adj = calc.dayTimes(cairo, d, egypt.copy(adjustments = MinuteAdjustments(fajr = 2, isha = -3)))
        assertEquals(120L, adj[Prayer.FAJR].epochSeconds - base[Prayer.FAJR].epochSeconds)
        assertEquals(-180L, adj[Prayer.ISHA].epochSeconds - base[Prayer.ISHA].epochSeconds)
        assertEquals(base[Prayer.DHUHR], adj[Prayer.DHUHR])
    }

    @Test
    fun ummAlQuraIshaIs120MinutesInRamadanOnly() {
        val d = LocalDate(2027, 2, 20)
        val sa = CalcSettings(countryCode = "SA")
        val ramadan = PrayerTimesCalculator { HijriDate(1448, 9, 12) }.dayTimes(makkah, d, sa)
        val shawwal = PrayerTimesCalculator { HijriDate(1448, 10, 12) }.dayTimes(makkah, d, sa)
        assertEquals(120L * 60, ramadan[Prayer.ISHA].epochSeconds - ramadan[Prayer.MAGHRIB].epochSeconds)
        assertEquals(90L * 60, shawwal[Prayer.ISHA].epochSeconds - shawwal[Prayer.MAGHRIB].epochSeconds)
    }

    @Test
    fun ramadanDoesNotChangeOtherMethods() {
        val d = LocalDate(2027, 2, 20)
        val ramadan = PrayerTimesCalculator { HijriDate(1448, 9, 12) }.dayTimes(cairo, d, egypt)
        val plain = calc.dayTimes(cairo, d, egypt)
        assertEquals(plain, ramadan)
    }

    /** مصر تطبّق التوقيت الصيفي منذ 2023 (آخر جمعة من أبريل). الظهر المحلي يقفز ساعة. */
    @Test
    fun egyptDaylightSavingShiftsLocalTimesByAnHour() {
        val zone = TimeZone.of("Africa/Cairo")
        fun localDhuhrMinutes(d: LocalDate): Int =
            calc.dayTimes(cairo, d, egypt)[Prayer.DHUHR].toLocalDateTime(zone).let { it.hour * 60 + it.minute }
        val before = localDhuhrMinutes(LocalDate(2027, 4, 29))
        val after = localDhuhrMinutes(LocalDate(2027, 4, 30))
        assertTrue("before=$before after=$after", (after - before) in 55..65)
    }

    /** مقارنة بحساب فلكي مستقل (خوارزمية PrayTimes) بإعدادات الهيئة المصرية، بفارق ≤ 2 دقيقة. */
    @Test
    fun egyptianMatchesIndependentAstronomicalCalculation() {
        data class City(val name: String, val point: GeoPoint, val zone: String)
        val cities = listOf(
            City("Cairo", cairo, "Africa/Cairo"),
            City("Alexandria", GeoPoint(31.2001, 29.9187), "Africa/Cairo"),
            City("Aswan", GeoPoint(24.0889, 32.8998), "Africa/Cairo"),
        )
        val dates = listOf(LocalDate(2026, 12, 21), LocalDate(2027, 3, 20), LocalDate(2027, 6, 21), LocalDate(2027, 9, 23))
        for (c in cities) for (d in dates) {
            val lib = calc.dayTimes(c.point, d, egypt)
            val ref = Reference.times(c.point, java.time.LocalDate.of(d.year, d.month.ordinal + 1, d.day), ZoneId.of(c.zone))
            for ((p, refSec) in ref) {
                val diffMin = abs(lib[p].epochSeconds - refSec) / 60.0
                assertTrue("${c.name} $d $p differs by $diffMin min", diffMin <= 2.0)
            }
        }
    }

    /** خوارزمية PrayTimes (Hamid Zarrabi-Zadeh) مبسطة، مستقلة عن مكتبة Adhan. فجر 19.5° وعشاء 17.5°. */
    private object Reference {
        private fun dsin(d: Double) = sin(Math.toRadians(d))
        private fun dcos(d: Double) = cos(Math.toRadians(d))
        private fun dtan(d: Double) = tan(Math.toRadians(d))
        private fun darcsin(x: Double) = Math.toDegrees(asin(x))
        private fun darccos(x: Double) = Math.toDegrees(acos(x))
        private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
        private fun darccot(x: Double) = Math.toDegrees(atan(1 / x))
        private fun fix(a: Double, b: Double) = (a - b * floor(a / b)).let { if (it < 0) it + b else it }

        private fun julian(date: java.time.LocalDate): Double {
            var y = date.year; var m = date.monthValue; val d = date.dayOfMonth
            if (m <= 2) { y -= 1; m += 12 }
            val a = floor(y / 100.0); val b = 2 - a + floor(a / 4)
            return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
        }

        private fun sun(jd: Double): Pair<Double, Double> {
            val d = jd - 2451545.0
            val g = fix(357.529 + 0.98560028 * d, 360.0)
            val q = fix(280.459 + 0.98564736 * d, 360.0)
            val l = fix(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360.0)
            val e = 23.439 - 0.00000036 * d
            val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15
            val eqt = q / 15 - fix(ra, 24.0)
            val decl = darcsin(dsin(e) * dsin(l))
            return decl to eqt
        }

        /** epoch seconds لكل صلاة. */
        fun times(p: GeoPoint, date: java.time.LocalDate, zone: ZoneId): Map<Prayer, Long> {
            val jdate = julian(date) - p.longitude / (15 * 24)
            fun midDay(t: Double) = fix(12 - sun(jdate + t).second, 24.0)
            fun angleTime(angle: Double, t: Double, ccw: Boolean): Double {
                val decl = sun(jdate + t).first
                val noon = midDay(t)
                val x = (-dsin(angle) - dsin(decl) * dsin(p.latitude)) / (dcos(decl) * dcos(p.latitude))
                val tt = darccos(x) / 15
                return noon + if (ccw) -tt else tt
            }
            fun asrTime(factor: Double, t: Double): Double {
                val decl = sun(jdate + t).first
                val angle = -darccot(factor + dtan(abs(p.latitude - decl)))
                return angleTime(angle, t, false)
            }
            var f = 5.0; var dh = 12.0; var a = 13.0; var mg = 18.0; var i = 18.0
            repeat(2) {
                f = angleTime(19.5, f / 24, true)
                dh = midDay(dh / 24)
                a = asrTime(1.0, a / 24)
                mg = angleTime(0.833, mg / 24, false)
                i = angleTime(17.5, i / 24, false)
            }
            val utcOffsetHours = zone.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
            fun toEpoch(h: Double): Long {
                val local = h + utcOffsetHours - p.longitude / 15
                return ZonedDateTime.of(date.atStartOfDay(), zone).toInstant().epochSecond + (local * 3600).toLong()
            }
            return mapOf(
                Prayer.FAJR to toEpoch(f),
                Prayer.DHUHR to toEpoch(dh),
                Prayer.ASR to toEpoch(a),
                Prayer.MAGHRIB to toEpoch(mg),
                Prayer.ISHA to toEpoch(i),
            )
        }
    }
}
