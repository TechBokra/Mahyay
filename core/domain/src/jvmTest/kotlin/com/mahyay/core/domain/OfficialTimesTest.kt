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
            riyadhMatchesUmmAlQura(),
            ammanMatchesAwqaf(),
            dubaiMatchesIacad(),
            muscatMatchesMara(),
            dohaMatchesQatarCalendar(),
            aqsaMatchesDarIftaPs(),
        )
        casablancaWinterMatchesHabous() // المغرب غير مُتحقَّق منه بعد (شتاء فقط)، لكن الشتاء يجب ألا ينكسر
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

    /** الرياض — تقويم أم القرى (مجمع الملك فهد)، يونيو وديسمبر 2026. انظر docs/research/official-prayer-sources.md «عينات مدن القبول». */
    private fun riyadhMatchesUmmAlQura() = check(
        "Riyadh", GeoPoint(24.7136, 46.6753), "Asia/Riyadh", CalcSettings(countryCode = "SA"),
        listOf(
            Row(LocalDate(2026, 6, 16), listOf("03:33", "05:04", "11:54", "15:15", "18:44", "20:14")),
            Row(LocalDate(2026, 6, 17), listOf("03:33", "05:04", "11:55", "15:16", "18:45", "20:15")),
            Row(LocalDate(2026, 6, 18), listOf("03:33", "05:04", "11:55", "15:16", "18:45", "20:15")),
            Row(LocalDate(2026, 12, 10), listOf("05:04", "06:26", "11:46", "14:46", "17:06", "18:36")),
            Row(LocalDate(2026, 12, 11), listOf("05:05", "06:27", "11:47", "14:46", "17:06", "18:36")),
            Row(LocalDate(2026, 12, 12), listOf("05:05", "06:27", "11:47", "14:46", "17:06", "18:36")),
        ),
    )

    /** عمّان — تقويم وزارة الأوقاف الأردنية 2026، ص 48–50 و169–171. */
    private fun ammanMatchesAwqaf() = check(
        "Amman", GeoPoint(31.9539, 35.9106), "Asia/Amman", CalcSettings(countryCode = "JO"),
        listOf(
            Row(LocalDate(2026, 2, 12), listOf("05:59", "07:15", "12:51", "15:57", "18:26", "19:43")),
            Row(LocalDate(2026, 2, 13), listOf("05:58", "07:14", "12:51", "15:58", "18:27", "19:43")),
            Row(LocalDate(2026, 2, 14), listOf("05:57", "07:13", "12:51", "15:58", "18:28", "19:44")),
            Row(LocalDate(2026, 6, 13), listOf("03:49", "05:23", "12:37", "16:17", "19:50", "21:24")),
            Row(LocalDate(2026, 6, 14), listOf("03:49", "05:23", "12:37", "16:18", "19:51", "21:24")),
            Row(LocalDate(2026, 6, 15), listOf("03:49", "05:23", "12:37", "16:18", "19:51", "21:24")),
        ),
    )

    /** دبي — دائرة الشؤون الإسلامية والعمل الخيري: فبراير (دليل رمضان 2026)، يوليو وديسمبر 2026. */
    private fun dubaiMatchesIacad() = check(
        "Dubai", GeoPoint(25.2048, 55.2708), "Asia/Dubai", CalcSettings(countryCode = "AE"),
        listOf(
            Row(LocalDate(2026, 2, 18), listOf("05:34", "06:48", "12:36", "15:50", "18:18", "19:32")),
            Row(LocalDate(2026, 2, 19), listOf("05:33", "06:47", "12:35", "15:50", "18:19", "19:33")),
            Row(LocalDate(2026, 2, 20), listOf("05:32", "06:46", "12:35", "15:50", "18:19", "19:33")),
            Row(LocalDate(2026, 7, 1), listOf("04:02", "05:29", "12:26", "15:46", "19:16", "20:43")),
            Row(LocalDate(2026, 7, 2), listOf("04:03", "05:29", "12:26", "15:47", "19:16", "20:43")),
            Row(LocalDate(2026, 7, 3), listOf("04:03", "05:30", "12:26", "15:47", "19:16", "20:43")),
            Row(LocalDate(2026, 12, 1), listOf("05:25", "06:43", "12:11", "15:09", "17:32", "18:50")),
            Row(LocalDate(2026, 12, 2), listOf("05:26", "06:44", "12:11", "15:09", "17:32", "18:50")),
            Row(LocalDate(2026, 12, 3), listOf("05:26", "06:45", "12:11", "15:10", "17:32", "18:50")),
        ),
    )

    /** مسقط — وزارة الأوقاف والشؤون الدينية العُمانية، يونيو وديسمبر 2026. */
    private fun muscatMatchesMara() = check(
        "Muscat", GeoPoint(23.588, 58.3829), "Asia/Muscat", CalcSettings(countryCode = "OM"),
        listOf(
            Row(LocalDate(2026, 6, 1), listOf("03:54", "05:20", "12:10", "15:29", "18:54", "20:15")),
            Row(LocalDate(2026, 6, 2), listOf("03:54", "05:20", "12:10", "15:29", "18:55", "20:16")),
            Row(LocalDate(2026, 6, 3), listOf("03:53", "05:20", "12:10", "15:29", "18:55", "20:17")),
            Row(LocalDate(2026, 12, 1), listOf("05:12", "06:32", "12:01", "15:04", "17:25", "18:39")),
            Row(LocalDate(2026, 12, 2), listOf("05:13", "06:33", "12:01", "15:04", "17:25", "18:39")),
            Row(LocalDate(2026, 12, 3), listOf("05:13", "06:33", "12:01", "15:04", "17:25", "18:40")),
        ),
    )

    /** الدوحة — دار التقويم القطري، يوليو وديسمبر 2026. */
    private fun dohaMatchesQatarCalendar() = check(
        "Doha", GeoPoint(25.2854, 51.531), "Asia/Qatar", CalcSettings(countryCode = "QA"),
        listOf(
            Row(LocalDate(2026, 7, 7), listOf("03:20", "04:49", "11:40", "15:03", "18:30", "20:00")),
            Row(LocalDate(2026, 7, 8), listOf("03:20", "04:50", "11:40", "15:04", "18:30", "20:00")),
            Row(LocalDate(2026, 7, 9), listOf("03:21", "04:50", "11:40", "15:04", "18:30", "20:00")),
            Row(LocalDate(2026, 12, 6), listOf("04:43", "06:06", "11:26", "14:25", "16:46", "18:16")),
            Row(LocalDate(2026, 12, 7), listOf("04:44", "06:06", "11:26", "14:25", "16:46", "18:16")),
            Row(LocalDate(2026, 12, 8), listOf("04:45", "06:07", "11:27", "14:25", "16:46", "18:16")),
        ),
    )

    /** المسجد الأقصى — دار الإفتاء الفلسطينية، تقويم 2026 «بالتوقيت الشتوي» طوال السنة (UTC+2 ثابت). */
    private fun aqsaMatchesDarIftaPs() = check(
        "AlAqsa", GeoPoint(31.7761, 35.2358), "Etc/GMT-2", CalcSettings(countryCode = "PS"),
        listOf(
            Row(LocalDate(2026, 1, 1), listOf("05:12", "06:36", "11:42", "14:27", "16:52", "18:13")),
            Row(LocalDate(2026, 1, 7), listOf("05:13", "06:37", "11:45", "14:32", "16:57", "18:17")),
            Row(LocalDate(2026, 1, 15), listOf("05:13", "06:37", "11:48", "14:38", "17:04", "18:23")),
            Row(LocalDate(2026, 6, 1), listOf("02:56", "04:31", "11:36", "15:17", "18:46", "20:17")),
            Row(LocalDate(2026, 6, 7), listOf("02:54", "04:30", "11:37", "15:18", "18:49", "20:21")),
            Row(LocalDate(2026, 6, 15), listOf("02:53", "04:30", "11:39", "15:19", "18:52", "20:25")),
        ),
    )

    /** الدار البيضاء — وزارة الأوقاف المغربية، ديسمبر 2026 (الرمز 58، بتوقيت GMT). شتاء فقط؛ المغرب غير مُتحقَّق منه. */
    private fun casablancaWinterMatchesHabous() = check(
        "Casablanca", GeoPoint(33.5731, -7.5898), "UTC", CalcSettings(countryCode = "MA"),
        listOf(
            Row(LocalDate(2026, 12, 1), listOf("05:43", "07:13", "12:25", "15:04", "17:27", "18:45")),
            Row(LocalDate(2026, 12, 2), listOf("05:44", "07:14", "12:25", "15:04", "17:27", "18:45")),
            Row(LocalDate(2026, 12, 3), listOf("05:45", "07:15", "12:25", "15:04", "17:27", "18:45")),
        ),
    )
}
