package com.mahyay.app.adhan

import android.content.Context
import com.mahyay.core.domain.PrayerMethodsCache
import com.mahyay.core.domain.PrayerMethodsConfig
import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.domain.PrayerTimesCalculator
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.Prayer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import com.mahyay.core.model.GeoPoint as DomainPoint

data class GeoPoint(val latitude: Double, val longitude: Double) {
    companion object {
        /** نفس الافتراضي في 1.3.1 عند غياب الموقع. */
        val CAIRO = GeoPoint(30.0444, 31.2357)
    }
}

/**
 * غلاف رقيق حول محرك core:domain (adhan2) بواجهة java.time التي يستخدمها مجدول الأذان.
 * طريقة الحساب حسب الدولة، والعصر، والتعديلات، والهجري: من [settings].
 * الافتراضي (للاختبارات): مصر، أي نفس حساب 1.3.1.
 */
class PrayerTimesEngine(
    private val settings: CalcSettings = CalcSettings(countryCode = "EG"),
    hijri: HijriCalendar? = null,
    corrections: PrayerMethodsConfig? = null,
    private val zoneProvider: () -> ZoneId = { ZoneId.systemDefault() },
) {
    private val calculator = PrayerTimesCalculator(hijri, corrections)

    fun timesFor(location: GeoPoint, date: LocalDate): Map<AdhanPrayer, Instant> {
        val day = calculator.dayTimes(
            DomainPoint(location.latitude, location.longitude),
            kotlinx.datetime.LocalDate(date.year, date.monthValue, date.dayOfMonth),
            settings,
        )
        return AdhanPrayer.entries.associateWith { p -> Instant.ofEpochSecond(day[p.toDomain()].epochSeconds) }
    }

    /** أقرب موعد قادم لهذه الصلاة بعد [now] (اليوم أو غدًا أو بعد غد). */
    fun nextOccurrence(prayer: AdhanPrayer, location: GeoPoint, now: Instant): Instant {
        val zone = zoneProvider()
        val today = now.atZone(zone).toLocalDate()
        for (offset in 0L..2L) {
            val t = timesFor(location, today.plusDays(offset)).getValue(prayer)
            if (t.isAfter(now)) return t
        }
        error("no upcoming $prayer within 3 days")
    }

    companion object {
        /** المحرك بإعدادات المستخدم المحفوظة، والهجري من المنصة (لعشاء أم القرى في رمضان). */
        fun forContext(context: Context): PrayerTimesEngine =
            PrayerTimesEngine(AdhanStore(context).calcSettings(), AndroidHijriCalendar, corrections = corrections(context))

        /**
         * ملف التصحيحات الذي حفظته الواجهة (نفس تفضيلات mahyay_ui).
         * هذه التفضيلات لا تُقرأ قبل فتح القفل أول مرة بعد التشغيل (يرمي النظام استثناءً)، فيُحسب بلا تصحيح
         * حتى لا يضيع أذان من أعاد تشغيل هاتفه ونام، ثم تُعاد الجدولة به بعد الفتح (BOOT_COMPLETED).
         */
        fun corrections(context: Context): PrayerMethodsConfig? = if (!LockState.isUnlocked(context)) null else PrayerMethodsCache.parse(
            context.getSharedPreferences(AdhkarReminders.UI_PREFS, Context.MODE_PRIVATE).getString(PrayerMethodsCache.PREF_KEY, null),
        )
    }
}

fun AdhanPrayer.toDomain(): Prayer = when (this) {
    AdhanPrayer.FAJR -> Prayer.FAJR
    AdhanPrayer.DHUHR -> Prayer.DHUHR
    AdhanPrayer.ASR -> Prayer.ASR
    AdhanPrayer.MAGHRIB -> Prayer.MAGHRIB
    AdhanPrayer.ISHA -> Prayer.ISHA
}
