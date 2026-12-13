package com.mahyay.core.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** أوقات اليوم الستة. الشروق للعرض فقط، ولا أذان له. */
enum class Prayer(val hasAdhan: Boolean) {
    FAJR(true),
    SUNRISE(false),
    DHUHR(true),
    ASR(true),
    MAGHRIB(true),
    ISHA(true);

    companion object {
        val adhanPrayers: List<Prayer> = entries.filter { it.hasAdhan }
    }
}

/** ما يحدث عند دخول وقت الصلاة. يطابق قنوات الإشعار الثلاث (قرار ت-هـ) + الإيقاف. */
enum class AdhanMode { TAKBIR, FULL, SILENT, OFF }

data class GeoPoint(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude out of range: $latitude" }
        require(longitude in -180.0..180.0) { "longitude out of range: $longitude" }
    }
}

/** أوقات يوم واحد بالتوقيت العالمي، مثبّتة على الدقيقة. */
data class DayTimes(val date: LocalDate, val times: Map<Prayer, Instant>) {
    operator fun get(prayer: Prayer): Instant = times.getValue(prayer)
}

/** تاريخ هجري بعد تطبيق تعديل المستخدم. الشهر 1..12 (9 = رمضان). */
data class HijriDate(val year: Int, val month: Int, val day: Int) {
    init {
        require(month in 1..12) { "month out of range: $month" }
        require(day in 1..30) { "day out of range: $day" }
    }

    val isRamadan: Boolean get() = month == 9
}
