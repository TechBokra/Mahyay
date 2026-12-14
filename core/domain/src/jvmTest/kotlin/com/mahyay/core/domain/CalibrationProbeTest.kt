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

/** مسبار مؤقت يُحذف: أفضل طريقة + زوايا + دقائق ثابتة لكل دولة عبر موسمين. */
class CalibrationProbeTest {
    class S(val cc: String, val p: GeoPoint, val zone: String, val rows: List<Pair<LocalDate, String>>)
    private fun d(s: String) = LocalDate.parse(s)
    private val all = listOf(
        S("SA", GeoPoint(24.7136, 46.6753), "Asia/Riyadh", listOf(
            d("2026-06-16") to "03:33 05:04 11:54 15:15 18:44 20:14", d("2026-06-17") to "03:33 05:04 11:55 15:16 18:45 20:15",
            d("2026-06-18") to "03:33 05:04 11:55 15:16 18:45 20:15", d("2026-12-10") to "05:04 06:26 11:46 14:46 17:06 18:36",
            d("2026-12-11") to "05:05 06:27 11:47 14:46 17:06 18:36", d("2026-12-12") to "05:05 06:27 11:47 14:46 17:06 18:36")),
        S("JO", GeoPoint(31.9539, 35.9106), "Asia/Amman", listOf(
            d("2026-02-12") to "05:59 07:15 12:51 15:57 18:26 19:43", d("2026-02-13") to "05:58 07:14 12:51 15:58 18:27 19:43",
            d("2026-02-14") to "05:57 07:13 12:51 15:58 18:28 19:44", d("2026-06-13") to "03:49 05:23 12:37 16:17 19:50 21:24",
            d("2026-06-14") to "03:49 05:23 12:37 16:18 19:51 21:24", d("2026-06-15") to "03:49 05:23 12:37 16:18 19:51 21:24")),
        S("MA", GeoPoint(33.5731, -7.5898), "UTC", listOf(
            d("2026-12-01") to "05:43 07:13 12:25 15:04 17:27 18:45", d("2026-12-02") to "05:44 07:14 12:25 15:04 17:27 18:45",
            d("2026-12-03") to "05:45 07:15 12:25 15:04 17:27 18:45")),
        S("MA-rabat", GeoPoint(34.0209, -6.8416), "UTC", listOf(
            d("2026-12-01") to "05:41 07:11 12:21 15:00 17:22 18:42", d("2026-12-02") to "05:41 07:12 12:22 15:00 17:22 18:42",
            d("2026-12-03") to "05:42 07:13 12:22 15:00 17:22 18:42")),
        S("AE", GeoPoint(25.2048, 55.2708), "Asia/Dubai", listOf(
            d("2026-07-01") to "04:02 05:29 12:26 15:46 19:16 20:43", d("2026-07-02") to "04:03 05:29 12:26 15:47 19:16 20:43",
            d("2026-07-03") to "04:03 05:30 12:26 15:47 19:16 20:43", d("2026-12-01") to "05:25 06:43 12:11 15:09 17:32 18:50",
            d("2026-12-02") to "05:26 06:44 12:11 15:09 17:32 18:50", d("2026-12-03") to "05:26 06:45 12:11 15:10 17:32 18:50")),
        S("AE-feb-ramadan", GeoPoint(25.2048, 55.2708), "Asia/Dubai", listOf(
            d("2026-02-18") to "05:34 06:48 12:36 15:50 18:18 19:32", d("2026-02-19") to "05:33 06:47 12:35 15:50 18:19 19:33",
            d("2026-02-20") to "05:32 06:46 12:35 15:50 18:19 19:33")),
        S("OM", GeoPoint(23.5880, 58.3829), "Asia/Muscat", listOf(
            d("2026-06-01") to "03:54 05:20 12:10 15:29 18:54 20:15", d("2026-06-02") to "03:54 05:20 12:10 15:29 18:55 20:16",
            d("2026-06-03") to "03:53 05:20 12:10 15:29 18:55 20:17", d("2026-12-01") to "05:12 06:32 12:01 15:04 17:25 18:39",
            d("2026-12-02") to "05:13 06:33 12:01 15:04 17:25 18:39", d("2026-12-03") to "05:13 06:33 12:01 15:04 17:25 18:40")),
        S("QA", GeoPoint(25.2854, 51.5310), "Asia/Qatar", listOf(
            d("2026-07-07") to "03:20 04:49 11:40 15:03 18:30 20:00", d("2026-07-08") to "03:20 04:50 11:40 15:04 18:30 20:00",
            d("2026-07-09") to "03:21 04:50 11:40 15:04 18:30 20:00", d("2026-12-06") to "04:43 06:06 11:26 14:25 16:46 18:16",
            d("2026-12-07") to "04:44 06:06 11:26 14:25 16:46 18:16", d("2026-12-08") to "04:45 06:07 11:27 14:25 16:46 18:16")),
        S("PS", GeoPoint(31.7761, 35.2358), "Etc/GMT-2", listOf(
            d("2026-06-01") to "02:56 04:31 11:36 15:17 18:46 20:17", d("2026-06-07") to "02:54 04:30 11:37 15:18 18:49 20:21",
            d("2026-06-15") to "02:53 04:30 11:39 15:19 18:52 20:25", d("2026-01-01") to "05:12 06:36 11:42 14:27 16:52 18:13",
            d("2026-01-07") to "05:13 06:37 11:45 14:32 16:57 18:17", d("2026-01-15") to "05:13 06:37 11:48 14:38 17:04 18:23")),
    )

    private val angles: List<Double?> = listOf<Double?>(null) + (30..41).map { it / 2.0 }

    @Test
    fun probe() {
        val out = StringBuilder("\nPROBE cc | method fajrA ishaA | offsets F S D A M I | max residual (after offsets) | raw max(auto)\n")
        for (s in all) {
            val cc = s.cc.take(2)
            val tz = TimeZone.of(s.zone)
            val official = s.rows.map { (dt, t) -> dt to t.split(" ").map { val (h, m) = it.split(":").map(String::toInt); h * 60 + m } }
            fun diffs(calc: PrayerTimesCalculator, settings: CalcSettings) = official.map { (dt, o) ->
                val t = calc.dayTimes(s.p, dt, settings)
                Prayer.entries.mapIndexed { i, p -> val l = t[p].toLocalDateTime(tz); l.hour * 60 + l.minute - o[i] }
            }
            val autoMax = diffs(PrayerTimesCalculator(), CalcSettings(countryCode = cc)).flatten().maxOf { abs(it) }
            data class R(val label: String, val off: List<Int>, val res: Int, val cost: Int)
            val results = mutableListOf<R>()
            for (m in CalcMethod.entries) for (fa in angles) for (ia in angles) {
                val cfg = PrayerMethodsConfig(1, "probe", mapOf(cc to PrayerMethodCorrection(
                    method = m, verified = false, sourceRef = "probe", fajrAngle = fa, ishaAngle = ia,
                    adjustments = MethodAdjustments(0, 0, 0, 0, 0, 0))))
                val ds = diffs(PrayerTimesCalculator(corrections = cfg), CalcSettings(countryCode = cc))
                val off = (0 until 6).map { i -> val c = ds.map { it[i] }.sorted(); -((c.first() + c.last()) / 2.0).roundToInt() }
                val res = ds.maxOf { row -> row.indices.maxOf { abs(row[it] + off[it]) } }
                val cost = off.sumOf { abs(it) } * 10 + (if (fa != null) 1 else 0) + (if (ia != null) 1 else 0)
                results += R("$m ${fa ?: "-"} ${ia ?: "-"}", off, res, cost)
            }
            out.append("${s.cc} rawAuto=$autoMax\n")
            results.sortedWith(compareBy({ it.res }, { it.cost })).take(4).forEach {
                out.append("    ${it.label} | ${it.off.joinToString(" ")} | res=${it.res}\n")
            }
        }
        fail(out.toString())
    }
}
