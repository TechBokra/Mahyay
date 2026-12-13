package com.mahyay.core.domain

import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * اختبار ذهبي: مقابلة المواقيت بالجداول الرسمية بفارق ±1 دقيقة (معيار قبول M02).
 * كل جدول بمصدره وتاريخ قراءته. المدن الباقية (الرياض، عمّان، الدار البيضاء، دبي) تُضاف
 * حين يُعثر على جدول رسمي من الجهة نفسها لا من موقع وسيط.
 */
class OfficialTimesTest {

    @Test
    fun officialTimesMatchAndCoverEveryVerifiedCountry() {
        val covered = setOf(cairoMatchesDarAlIfta())
        for (entry in CountryMethodTable.entries.filter { it.verified }) {
            assertTrue("Missing official times for $entry", entry.countryCode in covered)
        }
    }

    private data class Row(val date: LocalDate, val hhmm: List<String>) // فجر، شروق، ظهر، عصر، مغرب، عشاء

    private fun check(city: String, point: GeoPoint, zone: String, settings: CalcSettings, rows: List<Row>): String {
        require(rows.isNotEmpty())
        val calc = PrayerTimesCalculator()
        val tz = TimeZone.of(zone)
        val failures = mutableListOf<String>()
        for (r in rows) {
            val t = calc.dayTimes(point, r.date, settings)
            Prayer.entries.forEachIndexed { i, p ->
                val (h, m) = r.hhmm[i].split(":").map { it.toInt() }
                val local = t[p].toLocalDateTime(tz)
                val diff = (local.hour * 60 + local.minute) - (h * 60 + m)
                if (abs(diff) > 1) failures += "$city ${r.date} $p: ours ${local.hour}:${local.minute.toString().padStart(2, '0')} official ${r.hhmm[i]} (${diff}m)"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
        return requireNotNull(settings.countryCode)
    }

    /**
     * القاهرة — دار الإفتاء المصرية، أداة «مواقيت الصلاة» على dar-alifta.org (قُرئت 2026-12-13).
     * الطريقة المصرية: الهيئة المصرية العامة للمساحة.
     */
    private fun cairoMatchesDarAlIfta() = check(
        "Cairo", GeoPoint(30.0444, 31.2357), "Africa/Cairo", CalcSettings(countryCode = "EG"),
        listOf(
            Row(LocalDate(2026, 12, 5), listOf("05:04", "06:36", "11:45", "14:36", "16:55", "18:17")),
            Row(LocalDate(2026, 12, 9), listOf("05:07", "06:39", "11:47", "14:36", "16:55", "18:18")),
            Row(LocalDate(2026, 12, 12), listOf("05:09", "06:41", "11:49", "14:37", "16:56", "18:19")),
        ),
    )
}
