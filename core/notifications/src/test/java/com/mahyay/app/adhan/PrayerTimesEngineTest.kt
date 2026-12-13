package com.mahyay.app.adhan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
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

/**
 * يقارن مكتبة Adhan بحساب فلكي مستقل مكتوب هنا (خوارزمية PrayTimes)،
 * بإعدادات الهيئة المصرية: فجر 19.5°، عشاء 17.5°، عصر شافعي.
 * الفرق المسموح دقيقتان (تقريب المكتبة للدقيقة + تعديل الظهر +1).
 */
class PrayerTimesEngineTest {

    private data class City(val name: String, val point: GeoPoint, val zone: ZoneId)

    private val cities = listOf(
        City("Cairo", GeoPoint(30.0444, 31.2357), ZoneId.of("Africa/Cairo")),
        City("Alexandria", GeoPoint(31.2001, 29.9187), ZoneId.of("Africa/Cairo")),
        City("Aswan", GeoPoint(24.0889, 32.8998), ZoneId.of("Africa/Cairo")),
        City("Makkah", GeoPoint(21.4225, 39.8262), ZoneId.of("Asia/Riyadh")),
    )
    private val dates = listOf(LocalDate.of(2026, 12, 12), LocalDate.of(2027, 6, 21), LocalDate.of(2027, 3, 20))

    @Test
    fun matchesIndependentAstronomicalCalculation() {
        for (city in cities) for (date in dates) {
            val engine = PrayerTimesEngine { city.zone }
            val lib = engine.timesFor(city.point, date)
            val ref = Reference.times(city.point, date, city.zone)
            for (p in AdhanPrayer.entries) {
                val diffMin = abs(lib.getValue(p).epochSecond - ref.getValue(p).epochSecond) / 60.0
                assertTrue("${city.name} $date $p differs by $diffMin min", diffMin <= 2.0)
            }
        }
    }

    @Test
    fun prayersAreInOrder() {
        val t = PrayerTimesEngine { ZoneId.of("Africa/Cairo") }.timesFor(GeoPoint.CAIRO, LocalDate.of(2026, 12, 12))
        val ordered = AdhanPrayer.entries.map { t.getValue(it) }
        assertEquals(ordered.sorted(), ordered)
    }

    @Test
    fun nextOccurrenceRollsToTomorrowAfterIsha() {
        val zone = ZoneId.of("Africa/Cairo")
        val engine = PrayerTimesEngine { zone }
        val today = LocalDate.of(2026, 12, 12)
        val isha = engine.timesFor(GeoPoint.CAIRO, today).getValue(AdhanPrayer.ISHA)
        val next = engine.nextOccurrence(AdhanPrayer.ISHA, GeoPoint.CAIRO, isha.plusSeconds(30))
        assertEquals(today.plusDays(1), next.atZone(zone).toLocalDate())
        val sameDay = engine.nextOccurrence(AdhanPrayer.ISHA, GeoPoint.CAIRO, isha.minusSeconds(60))
        assertEquals("isha=$isha sameDay=$sameDay", isha, sameDay)
    }

    /** خوارزمية PrayTimes (Hamid Zarrabi-Zadeh) مبسطة، مستقلة عن مكتبة Adhan. */
    private object Reference {
        private fun dsin(d: Double) = sin(Math.toRadians(d))
        private fun dcos(d: Double) = cos(Math.toRadians(d))
        private fun dtan(d: Double) = tan(Math.toRadians(d))
        private fun darcsin(x: Double) = Math.toDegrees(asin(x))
        private fun darccos(x: Double) = Math.toDegrees(acos(x))
        private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
        private fun darccot(x: Double) = Math.toDegrees(atan(1 / x))
        private fun fix(a: Double, b: Double) = (a - b * floor(a / b)).let { if (it < 0) it + b else it }

        private fun julian(date: LocalDate): Double {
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

        fun times(p: GeoPoint, date: LocalDate, zone: ZoneId): Map<AdhanPrayer, Instant> {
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
            // تقريب أول ثم تكرار مرتين
            var f = 5.0; var dh = 12.0; var a = 13.0; var mg = 18.0; var i = 18.0
            repeat(2) {
                f = angleTime(19.5, f / 24, true)
                dh = midDay(dh / 24)
                a = asrTime(1.0, a / 24)
                mg = angleTime(0.833, mg / 24, false)
                i = angleTime(17.5, i / 24, false)
            }
            val utcOffsetHours = zone.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
            fun toInstant(h: Double): Instant {
                val local = h + utcOffsetHours - p.longitude / 15
                val secs = (local * 3600).toLong()
                return ZonedDateTime.of(date.atStartOfDay(), zone).toInstant().plusSeconds(secs)
            }
            return mapOf(
                AdhanPrayer.FAJR to toInstant(f),
                AdhanPrayer.DHUHR to toInstant(dh),
                AdhanPrayer.ASR to toInstant(a),
                AdhanPrayer.MAGHRIB to toInstant(mg),
                AdhanPrayer.ISHA to toInstant(i),
            )
        }
    }
}
