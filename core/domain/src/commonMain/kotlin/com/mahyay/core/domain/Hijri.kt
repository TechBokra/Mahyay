package com.mahyay.core.domain

import com.mahyay.core.model.HijriDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * تقويم أم القرى دون تعديل. kotlinx-datetime لا يدعم الهجري، فالتنفيذ من المنصة:
 * على أندرويد android.icu.util.IslamicCalendar (UMALQURA)، وعلى iOS لاحقاً NSCalendar.
 */
fun interface HijriCalendar {
    fun toHijri(date: LocalDate): HijriDate
}

object Hijri {
    /** التاريخ الهجري بعد تعديل المستخدم ([offset] بالأيام، −1..+1). */
    fun forDate(calendar: HijriCalendar, date: LocalDate, offset: Int): HijriDate {
        require(offset in -1..1) { "offset must be -1..1, was $offset" }
        return calendar.toHijri(if (offset == 0) date else date.plus(offset, DateTimeUnit.DAY))
    }
}

/**
 * إعداد 1.3.1: `flutter.hijri_adjustment` يحفظ اسم دولة (enum HijriAdjustment في Dart)،
 * ولكل دولة تعديل ثابت. ننقل منه الدولة والتعديل معاً، والدولة تصلح بذرةً لطريقة الحساب.
 */
object LegacyHijriSetting {

    data class Migrated(val countryCode: String?, val hijriOffset: Int)

    private val table: Map<String, Migrated> = mapOf(
        "saudiArabia" to Migrated("SA", 0),
        "egypt" to Migrated("EG", 0),
        "morocco" to Migrated("MA", -1),
        "tunisia" to Migrated("TN", -1),
        "algeria" to Migrated("DZ", -1),
        "libya" to Migrated("LY", -1),
        "jordan" to Migrated("JO", 0),
        "palestine" to Migrated("PS", 0),
        "syria" to Migrated("SY", 0),
        "lebanon" to Migrated("LB", 0),
        "uae" to Migrated("AE", -1),
        "kuwait" to Migrated("KW", 0),
        "qatar" to Migrated("QA", 0),
        "bahrain" to Migrated("BH", 0),
        "oman" to Migrated("OM", -1),
        "turkey" to Migrated("TR", 0),
        "iran" to Migrated("IR", -1),
        "pakistan" to Migrated("PK", -1),
        "indonesia" to Migrated("ID", -1),
        "malaysia" to Migrated("MY", -1),
        "world" to Migrated(null, 0),
    )

    /** null إن لم يكن هناك إعداد أو كانت القيمة غير معروفة. */
    fun migrate(flutterValue: String?): Migrated? = flutterValue?.let { table[it] }
}
