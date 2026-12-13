package com.mahyay.core.domain

import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * مسبار مؤقت (يُحذف بعد المعايرة): يقارن كل الطرق بعينات الجداول الرسمية من
 * docs/research/official-prayer-sources.md ويطبع الفروق، ليُختار لكل دولة ما يطابق جهتها.
 */
class CalibrationReportTest {
    private class Sample(
        val name: String, val cc: String, val point: GeoPoint, val zone: String,
        val rows: List<Pair<LocalDate, List<String>>>,
    )

    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)

    private val samples = listOf(
        Sample("Cairo-ESA", "EG", GeoPoint(30.0444, 31.2357), "Africa/Cairo", listOf(
            d(2026, 12, 1) to listOf("05:01", "06:33", "11:44", "14:35", "16:55", "18:17"),
            d(2026, 12, 2) to listOf("05:02", "06:34", "11:44", "14:35", "16:55", "18:17"),
            d(2026, 12, 3) to listOf("05:03", "06:35", "11:45", "14:35", "16:55", "18:17"))),
        Sample("Makkah", "SA", GeoPoint(21.4225, 39.8262), "Asia/Riyadh", listOf(
            d(2026, 11, 11) to listOf("05:11", "06:29", "12:05", "15:17", "17:41", "19:11"),
            d(2026, 11, 12) to listOf("05:12", "06:29", "12:05", "15:17", "17:40", "19:10"),
            d(2026, 11, 13) to listOf("05:12", "06:29", "12:05", "15:17", "17:40", "19:10"))),
        Sample("Muscat", "OM", GeoPoint(23.5880, 58.3829), "Asia/Muscat", listOf(
            d(2026, 12, 1) to listOf("05:12", "06:32", "12:01", "15:04", "17:25", "18:39"),
            d(2026, 12, 2) to listOf("05:13", "06:33", "12:01", "15:04", "17:25", "18:39"),
            d(2026, 12, 3) to listOf("05:13", "06:33", "12:01", "15:04", "17:25", "18:40"))),
        Sample("Doha", "QA", GeoPoint(25.2854, 51.5310), "Asia/Qatar", listOf(
            d(2026, 12, 6) to listOf("04:43", "06:06", "11:26", "14:25", "16:46", "18:16"),
            d(2026, 12, 7) to listOf("04:44", "06:06", "11:26", "14:25", "16:46", "18:16"),
            d(2026, 12, 8) to listOf("04:45", "06:07", "11:27", "14:25", "16:46", "18:16"))),
        Sample("Rabat(GMT)", "MA", GeoPoint(34.0209, -6.8416), "UTC", listOf(
            d(2026, 12, 1) to listOf("05:41", "07:11", "12:21", "15:00", "17:22", "18:42"),
            d(2026, 12, 2) to listOf("05:41", "07:12", "12:22", "15:00", "17:22", "18:42"),
            d(2026, 12, 3) to listOf("05:42", "07:13", "12:22", "15:00", "17:22", "18:42"))),
        Sample("Dubai", "AE", GeoPoint(25.2048, 55.2708), "Asia/Dubai", listOf(
            d(2023, 9, 4) to listOf("04:42", "05:57", "12:21", "15:48", "18:38", "19:54"),
            d(2023, 9, 5) to listOf("04:42", "05:58", "12:20", "15:47", "18:37", "19:52"),
            d(2023, 9, 6) to listOf("04:43", "05:58", "12:20", "15:47", "18:36", "19:51"))),
        Sample("Djelfa", "DZ", GeoPoint(34.6728, 3.2630), "Africa/Algiers", listOf(
            d(2026, 1, 20) to listOf("06:25", "07:53", "12:58", "15:45", "18:08", "19:28"),
            d(2026, 1, 21) to listOf("06:24", "07:52", "12:59", "15:46", "18:09", "19:28"),
            d(2026, 1, 22) to listOf("06:24", "07:52", "12:59", "15:47", "18:10", "19:29"))),
        Sample("Manama", "BH", GeoPoint(26.2285, 50.5860), "Asia/Bahrain", listOf(
            d(2025, 3, 11) to listOf("04:34", "05:50", "11:49", "15:11", "17:45", "19:00"),
            d(2025, 3, 12) to listOf("04:33", "05:49", "11:48", "15:12", "17:46", "19:01"),
            d(2025, 3, 13) to listOf("04:32", "05:48", "11:48", "15:12", "17:46", "19:01"))),
        Sample("AlAqsa", "PS", GeoPoint(31.7761, 35.2358), "Asia/Jerusalem", listOf(
            d(2026, 1, 1) to listOf("05:12", "06:36", "11:42", "14:27", "16:52", "18:13"),
            d(2026, 1, 7) to listOf("05:13", "06:37", "11:45", "14:32", "16:57", "18:17"),
            d(2026, 1, 15) to listOf("05:13", "06:37", "11:48", "14:38", "17:04", "18:23"))),
    )

    /** متوسط الفرق (حسابنا − الرسمي) لكل وقت، وأقصى فرق مطلق. */
    private fun diffs(s: Sample, method: CalcMethod?): Pair<List<Double>, Int> {
        val calc = PrayerTimesCalculator()
        val tz = TimeZone.of(s.zone)
        val sums = DoubleArray(6)
        var maxAbs = 0
        for ((date, hhmm) in s.rows) {
            val t = calc.dayTimes(s.point, date, CalcSettings(countryCode = s.cc, method = method))
            Prayer.entries.forEachIndexed { i, p ->
                val (h, m) = hhmm[i].split(":").map { it.toInt() }
                val l = t[p].toLocalDateTime(tz)
                val diff = (l.hour * 60 + l.minute) - (h * 60 + m)
                sums[i] += diff.toDouble()
                maxAbs = maxOf(maxAbs, abs(diff))
            }
        }
        return sums.map { it / s.rows.size } to maxAbs
    }

    @Test
    fun report() {
        val out = StringBuilder("\nCALIBRATION (ours − official, minutes; F S D A M I)\n")
        for (s in samples) {
            val (cur, curMax) = diffs(s, null)
            out.append("${s.name} [auto=${CountryMethodTable.methodFor(s.cc)}] max=$curMax  ${cur.joinToString(" ") { fmt(it) }}\n")
            val ranked = CalcMethod.entries.map { it to diffs(s, it) }.sortedBy { it.second.second }.take(3)
            for ((m, r) in ranked) out.append("    $m max=${r.second}  ${r.first.joinToString(" ") { fmt(it) }}\n")
        }
        fail(out.toString())
    }

    private fun fmt(x: Double) = ((x * 10).roundToInt() / 10.0).toString()
}
