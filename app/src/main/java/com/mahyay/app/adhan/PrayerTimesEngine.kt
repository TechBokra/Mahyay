package com.mahyay.app.adhan

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date

data class GeoPoint(val latitude: Double, val longitude: Double) {
    companion object {
        /** نفس الافتراضي في 1.3.1 عند غياب الموقع. */
        val CAIRO = GeoPoint(30.0444, 31.2357)
    }
}

/**
 * يحسب المواقيت على الجهاز بلا إنترنت، بنفس إعدادات 1.3.1:
 * الهيئة المصرية العامة للمساحة (Aladhan method=5)، والعصر شافعي.
 * المكتبة Adhan (Batoul Apps) هي نفسها التي يستخدمها 1.3.1 بنسخة Dart.
 */
class PrayerTimesEngine(private val zoneProvider: () -> ZoneId = { ZoneId.systemDefault() }) {

    fun timesFor(location: GeoPoint, date: LocalDate): Map<AdhanPrayer, Instant> {
        val params = CalculationMethod.EGYPTIAN.parameters.apply { madhab = Madhab.SHAFI }
        val times = PrayerTimes(
            Coordinates(location.latitude, location.longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params,
        )
        return mapOf(
            AdhanPrayer.FAJR to times.fajr.minute(),
            AdhanPrayer.DHUHR to times.dhuhr.minute(),
            AdhanPrayer.ASR to times.asr.minute(),
            AdhanPrayer.MAGHRIB to times.maghrib.minute(),
            AdhanPrayer.ISHA to times.isha.minute(),
        )
    }

    /** المكتبة تقرّب للدقيقة لكنها تترك أجزاء الثانية من ساعة الجهاز؛ نثبّتها. */
    private fun Date.minute(): Instant = toInstant().plusSeconds(30).truncatedTo(ChronoUnit.MINUTES)

    /** أقرب موعد قادم لهذه الصلاة بعد [now] (اليوم أو غدًا أو بعد غد). */
    fun nextOccurrence(prayer: AdhanPrayer, location: GeoPoint, now: Instant): Instant {
        val zone = zoneProvider()
        val today = now.atZone(zone).toLocalDate()
        for (offset in 0L..2L) {
            val t = timesFor(location, today.plusDays(offset))[prayer]!!
            if (t.isAfter(now)) return t
        }
        error("no upcoming $prayer within 3 days")
    }
}
