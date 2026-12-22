package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import com.mahyay.core.domain.Cities
import com.mahyay.core.domain.PrayerMethodsCache
import com.mahyay.core.domain.PrayerTimesCalculator
import com.mahyay.core.domain.TimeZoneCountry
import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.prayer_asr
import com.mahyay.shared.ui.res.prayer_dhuhr
import com.mahyay.shared.ui.res.prayer_fajr
import com.mahyay.shared.ui.res.prayer_isha
import com.mahyay.shared.ui.res.prayer_maghrib
import com.mahyay.shared.ui.res.prayer_sunrise
import com.mahyay.shared.ui.res.time_am
import com.mahyay.shared.ui.res.time_pm
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Instant

/**
 * أوقات يوم للموقع المحفوظ بإعدادات المستخدم: الحساب نفسه على المنصتين.
 * null = لا موقع والمنصة لا تحسب للقاهرة بدلاً منه.
 */
fun MahyayPlatform.dayTimes(date: LocalDate): DayTimes? {
    val point = location ?: (if (fallbackToCairo) CAIRO else return null)
    return PrayerTimesCalculator(hijriCalendar, PrayerMethodsCache.parse(readPref(PrayerMethodsCache.PREF_KEY))).dayTimes(point, date, calcSettings())
}

/**
 * المنطقة الزمنية لعرض المواقيت: مدينة مختارة تُعرض بتوقيتها (الرياض بتوقيت الرياض ولو كان الجهاز في القاهرة)،
 * وإلا توقيت الجهاز (الموقع من GPS يكون عادةً حيث الجهاز).
 */
fun MahyayPlatform.displayZone(): TimeZone =
    Cities.byId(cityId)
        ?.let { TimeZoneCountry.zoneFor(it.countryCode) }
        ?.let { zoneFor(it) }
        ?: timeZone()

/** أقرب صلاة لها أذان بعد [now]، اليوم أو غداً. */
fun MahyayPlatform.nextPrayer(now: Instant): Pair<Prayer, Instant>? {
    val today = now.toLocalDateTime(displayZone()).date
    for (offset in 0..1) {
        val times = dayTimes(today.plus(offset, DateTimeUnit.DAY)) ?: return null
        Prayer.adhanPrayers.map { it to times[it] }.firstOrNull { it.second > now }?.let { return it }
    }
    return null
}

@Composable
fun prayerName(p: Prayer): String = stringResource(
    when (p) {
        Prayer.FAJR -> Res.string.prayer_fajr
        Prayer.SUNRISE -> Res.string.prayer_sunrise
        Prayer.DHUHR -> Res.string.prayer_dhuhr
        Prayer.ASR -> Res.string.prayer_asr
        Prayer.MAGHRIB -> Res.string.prayer_maghrib
        Prayer.ISHA -> Res.string.prayer_isha
    },
)

/** «5:08 ص» بأرقام لاتينية، كما في النسخة الحالية. */
@Composable
fun formatTime(at: Instant, zone: TimeZone): String {
    val t = at.toLocalDateTime(zone)
    val h12 = (t.hour % 12).let { if (it == 0) 12 else it }
    val suffix = stringResource(if (t.hour < 12) Res.string.time_am else Res.string.time_pm)
    return "$h12:${t.minute.toString().padStart(2, '0')} $suffix"
}

/** «30.054، 31.537» بلا String.format (غير متاح في الكود المشترك). */
fun formatCoord(lat: Double, lng: Double): String = "${fmt3(lat)}، ${fmt3(lng)}"

private fun fmt3(d: Double): String {
    val scaled = abs(d * 1000).roundToLong()
    val sign = if (d < 0) "-" else ""
    return "$sign${scaled / 1000}.${(scaled % 1000).toString().padStart(3, '0')}"
}
