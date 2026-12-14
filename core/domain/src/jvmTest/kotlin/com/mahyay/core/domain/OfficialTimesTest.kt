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
 * كل جدول بمصدره وتاريخ قراءته. العينات من docs/research/official-prayer-sources.md،
 * وتُستعمل هنا للاختبار فقط (لا تُعرض في التطبيق). نتائج الدول التي لم تطابق بعد في
 * docs/research/calibration-2026-12.md.
 */
class OfficialTimesTest {

    @Test
    fun officialTimesMatchAndCoverEveryVerifiedCountry() {
        val covered = setOf(
            cairoMatchesDarAlIfta(),
            makkahMatchesUmmAlQura(),
            manamaMatchesMoia(),
            djelfaMatchesMarw(),
        )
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

    /**
     * مكة المكرمة — تقويم أم القرى، نسخة مجمع الملك فهد، جمادى الآخرة 1448، ص 6
     * (qurancomplex.gov.sa/files/prayer-calendar-1448-makkah.pdf). الأوقات بنظام 12 ساعة في المصدر.
     */
    private fun makkahMatchesUmmAlQura() = check(
        "Makkah", GeoPoint(21.4225, 39.8262), "Asia/Riyadh", CalcSettings(countryCode = "SA"),
        listOf(
            Row(LocalDate(2026, 11, 11), listOf("05:11", "06:29", "12:05", "15:17", "17:41", "19:11")),
            Row(LocalDate(2026, 11, 12), listOf("05:12", "06:29", "12:05", "15:17", "17:40", "19:10")),
            Row(LocalDate(2026, 11, 13), listOf("05:12", "06:29", "12:05", "15:17", "17:40", "19:10")),
        ),
    )

    /**
     * المنامة — وزارة العدل والشؤون الإسلامية والأوقاف، إمساكية رمضان 1446، ص 6–7
     * (islam.gov.bh MOIA-Emsakia-Booklet-E-2025.pdf). عينة خارج أثر العشاء الرمضاني لأن البحرين لا تؤخّره.
     */
    private fun manamaMatchesMoia() = check(
        "Manama", GeoPoint(26.2285, 50.5860), "Asia/Bahrain", CalcSettings(countryCode = "BH"),
        listOf(
            Row(LocalDate(2025, 3, 11), listOf("04:34", "05:50", "11:49", "15:11", "17:45", "19:00")),
            Row(LocalDate(2025, 3, 12), listOf("04:33", "05:49", "11:48", "15:12", "17:46", "19:01")),
            Row(LocalDate(2025, 3, 13), listOf("04:32", "05:48", "11:48", "15:12", "17:46", "19:01")),
        ),
    )

    /**
     * الجلفة — وزارة الشؤون الدينية والأوقاف الجزائرية، رزنامة شعبان 1447، ص 9
     * (marw.gov.dz/media/calendrier/1447/Djelfa.pdf). عمود «الزوال» هو الظهر.
     */
    private fun djelfaMatchesMarw() = check(
        "Djelfa", GeoPoint(34.6728, 3.2630), "Africa/Algiers", CalcSettings(countryCode = "DZ"),
        listOf(
            Row(LocalDate(2026, 1, 20), listOf("06:25", "07:53", "12:58", "15:45", "18:08", "19:28")),
            Row(LocalDate(2026, 1, 21), listOf("06:24", "07:52", "12:59", "15:46", "18:09", "19:28")),
            Row(LocalDate(2026, 1, 22), listOf("06:24", "07:52", "12:59", "15:47", "18:10", "19:29")),
        ),
    )
}
