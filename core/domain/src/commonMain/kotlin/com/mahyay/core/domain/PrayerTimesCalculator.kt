package com.mahyay.core.domain

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import com.mahyay.core.model.AsrSchool
import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlin.time.Instant

/**
 * يحسب المواقيت على الجهاز بلا إنترنت بمكتبة adhan2 (Batoul Apps).
 * [hijri] يُستخدم لمعرفة رمضان (عشاء أم القرى 120 دقيقة)؛ null = لا تمديد.
 */
class PrayerTimesCalculator(
    private val hijri: HijriCalendar? = null,
    corrections: PrayerMethodsConfig? = null,
) {
    // Preserve the original trailing-lambda constructor for HijriCalendar.
    constructor(hijri: HijriCalendar) : this(hijri, null)

    private val methods = corrections?.let { CountryMethodTable.merged(it).associateBy { row -> row.countryCode } }

    private fun automaticEntry(settings: CalcSettings): CountryMethodTable.Entry? {
        if (settings.method != null) return null
        val code = settings.countryCode?.uppercase() ?: return null
        return methods?.get(code) ?: CountryMethodTable.entryFor(code)
    }

    fun resolvedMethod(settings: CalcSettings): CalcMethod =
        settings.method ?: automaticEntry(settings)?.method ?: CountryMethodTable.DEFAULT

    fun dayTimes(location: GeoPoint, date: LocalDate, settings: CalcSettings): DayTimes {
        val method = resolvedMethod(settings)
        val ramadan = hijri?.let { Hijri.forDate(it, date, settings.hijriOffset).isRamadan } ?: false
        val params = parameters(method, settings, ramadan)
        val pt = PrayerTimes(
            Coordinates(location.latitude, location.longitude),
            DateComponents(date.year, date.month.number, date.day),
            params,
        )
        return DayTimes(
            date,
            mapOf(
                Prayer.FAJR to pt.fajr.toMinute(),
                Prayer.SUNRISE to pt.sunrise.toMinute(),
                Prayer.DHUHR to pt.dhuhr.toMinute(),
                Prayer.ASR to pt.asr.toMinute(),
                Prayer.MAGHRIB to pt.maghrib.toMinute(),
                Prayer.ISHA to pt.isha.toMinute(),
            ),
        )
    }

    internal fun parameters(method: CalcMethod, settings: CalcSettings, ramadan: Boolean): CalculationParameters {
        val base: CalculationParameters = when (method) {
            // المكتبة تضيف دقيقة للظهر في الطريقة المصرية؛ جداول دار الإفتاء لا تضيفها (OfficialTimesTest).
            CalcMethod.EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters.copy(methodAdjustments = PrayerAdjustments())
            CalcMethod.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
            CalcMethod.DUBAI -> CalculationMethod.DUBAI.parameters
            CalcMethod.KUWAIT -> CalculationMethod.KUWAIT.parameters
            CalcMethod.QATAR -> CalculationMethod.QATAR.parameters
            CalcMethod.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalcMethod.KARACHI -> CalculationMethod.KARACHI.parameters
            CalcMethod.TURKEY -> CalculationMethod.TURKEY.parameters
            CalcMethod.JORDAN -> CalculationParameters(
                fajrAngle = 18.0, ishaAngle = 18.0,
                methodAdjustments = PrayerAdjustments(maghrib = 5),
            )
            CalcMethod.ALGERIA -> CalculationParameters(
                fajrAngle = 18.0, ishaAngle = 17.0,
                methodAdjustments = PrayerAdjustments(maghrib = 3),
            )
            CalcMethod.TUNISIA -> CalculationParameters(fajrAngle = 18.0, ishaAngle = 18.0)
            CalcMethod.ANGLES_18_18 -> CalculationParameters(fajrAngle = 18.0, ishaAngle = 18.0)
        }
        val a = settings.adjustments
        val withUser = base.copy(
            madhab = if (settings.asr == AsrSchool.HANAFI) Madhab.HANAFI else Madhab.SHAFI,
            prayerAdjustments = PrayerAdjustments(
                fajr = a.fajr, sunrise = a.sunrise, dhuhr = a.dhuhr,
                asr = a.asr, maghrib = a.maghrib, isha = a.isha,
            ),
        )
        val standard = if (method == CalcMethod.UMM_AL_QURA && ramadan) withUser.copy(ishaInterval = 120) else withUser
        // تصحيحات الصف (زوايا ودقائق) تُطبَّق من الجدول المدمج أو من ملف التصحيحات، للطريقة الآلية فقط.
        val entry = automaticEntry(settings) ?: return standard
        if (entry.fajrAngle == null && entry.ishaAngle == null && entry.adjustments == MethodAdjustments()) return standard
        val offsets = entry.adjustments
        val defaults = standard.methodAdjustments
        return standard.copy(
            fajrAngle = entry.fajrAngle ?: standard.fajrAngle,
            ishaAngle = entry.ishaAngle ?: standard.ishaAngle,
            // A positive interval would make adhan2 ignore the explicit angle.
            ishaInterval = if (entry.ishaAngle != null) 0 else standard.ishaInterval,
            methodAdjustments = PrayerAdjustments(
                fajr = offsets.fajr ?: defaults.fajr,
                sunrise = offsets.sunrise ?: defaults.sunrise,
                dhuhr = offsets.dhuhr ?: defaults.dhuhr,
                asr = offsets.asr ?: defaults.asr,
                maghrib = offsets.maghrib ?: defaults.maghrib,
                isha = offsets.isha ?: defaults.isha,
            ),
        )
    }

    private fun Instant.toMinute(): Instant =
        Instant.fromEpochSeconds((epochSeconds + 30).floorDiv(60L) * 60L)
}
