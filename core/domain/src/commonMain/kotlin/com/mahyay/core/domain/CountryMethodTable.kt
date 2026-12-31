package com.mahyay.core.domain

import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.GeoPoint

/**
 * جدول الدولة ← طريقة الحساب. بيانات لا شروط متفرقة، ولكل صف حالته.
 * [verified] = true فقط بعد مقابلة الصف بالجدول الرسمي للدولة في اختبار ذهبي.
 * الصفوف غير المتحقَّق منها مرشحة، والمستخدم يستطيع تغيير الطريقة يدوياً دائماً.
 */
object CountryMethodTable {

    data class Entry(
        val countryCode: String,
        val method: CalcMethod,
        val verified: Boolean,
        val note: String,
        val fajrAngle: Double? = null,
        val ishaAngle: Double? = null,
        val adjustments: MethodAdjustments = MethodAdjustments(),
    )

    val DEFAULT: CalcMethod = CalcMethod.MUSLIM_WORLD_LEAGUE

    val entries: List<Entry> = listOf(
        Entry("EG", CalcMethod.EGYPTIAN, verified = true, note = "نفس 1.3.1 (Aladhan method=5)"),
        Entry("SA", CalcMethod.UMM_AL_QURA, verified = true, note = "مكة ±1 مع تقويم أم القرى؛ العشاء 120 دقيقة في رمضان"),
        Entry(
            "AE", CalcMethod.DUBAI, verified = true, note = "دبي ±1 شتاءً وصيفاً ورمضان 2026 مع دائرة الشؤون الإسلامية",
            adjustments = MethodAdjustments(fajr = 0, sunrise = -4, dhuhr = 2, asr = 1, maghrib = 3, isha = 0),
        ),
        Entry("KW", CalcMethod.KUWAIT, verified = false, note = ""),
        Entry(
            "QA", CalcMethod.QATAR, verified = true, note = "الدوحة ±1 شتاءً وصيفاً مع دار التقويم القطري",
            fajrAngle = 18.5, adjustments = MethodAdjustments(fajr = 1, sunrise = 0, dhuhr = 1, asr = 1, maghrib = 2, isha = 2),
        ),
        Entry("BH", CalcMethod.ANGLES_18_18, verified = true, note = "18°/18° — المنامة ±1 مع إمساكية الوزارة"),
        Entry(
            "OM", CalcMethod.ANGLES_18_18, verified = true, note = "مسقط ±1 شتاءً وصيفاً مع الوزارة: 18°/18° و+5 للظهر والعصر والمغرب",
            adjustments = MethodAdjustments(fajr = 0, sunrise = 0, dhuhr = 5, asr = 5, maghrib = 5, isha = 0),
        ),
        Entry(
            "JO", CalcMethod.JORDAN, verified = true, note = "عمّان ±1 شتاءً وصيفاً مع الوزارة: الشروق −7 والمغرب +7",
            adjustments = MethodAdjustments(fajr = -1, sunrise = -7, dhuhr = 0, asr = 0, maghrib = 7, isha = 0),
        ),
        Entry(
            "MA", CalcMethod.MUSLIM_WORLD_LEAGUE, verified = false,
            note = "الدار البيضاء ±1 شتاءً فقط (فجر 19° كما في نص الوزارة)؛ ينتظر عينة صيفية رسمية",
            fajrAngle = 19.0, adjustments = MethodAdjustments(fajr = -1, sunrise = -3, dhuhr = 5, asr = 1, maghrib = 5, isha = 0),
        ),
        Entry("DZ", CalcMethod.ALGERIA, verified = true, note = "18°/17° والمغرب +3 — الجلفة ±1 مع رزنامة الوزارة"),
        Entry("TN", CalcMethod.TUNISIA, verified = false, note = "18°/18°"),
        Entry("LY", CalcMethod.ANGLES_18_18, verified = false, note = ""),
        Entry("SD", CalcMethod.ANGLES_18_18, verified = false, note = ""),
        Entry(
            "PS", CalcMethod.ANGLES_18_18, verified = true, note = "الأقصى ±1 شتاءً وصيفاً مع دار الإفتاء الفلسطينية",
            adjustments = MethodAdjustments(fajr = -1, sunrise = -3, dhuhr = -1, asr = -1, maghrib = 6, isha = -1),
        ),
        Entry("IQ", CalcMethod.MUSLIM_WORLD_LEAGUE, verified = false, note = "مبدئي"),
        Entry("SY", CalcMethod.MUSLIM_WORLD_LEAGUE, verified = false, note = "مبدئي"),
        Entry("LB", CalcMethod.MUSLIM_WORLD_LEAGUE, verified = false, note = "مبدئي"),
        Entry("YE", CalcMethod.MUSLIM_WORLD_LEAGUE, verified = false, note = "مبدئي"),
        Entry("TR", CalcMethod.TURKEY, verified = false, note = ""),
        Entry("PK", CalcMethod.KARACHI, verified = false, note = ""),
    )

    private val byCountry: Map<String, Entry> = entries.associateBy { it.countryCode }

    /** Keeps the built-in order, appending codes introduced by the file. */
    fun merged(config: PrayerMethodsConfig?): List<Entry> {
        if (config == null || config.countries.isEmpty()) return entries
        val result = byCountry.toMutableMap()
        for ((code, row) in config.countries) {
            result[code] = Entry(
                code, row.method, row.verified, row.sourceRef,
                row.fajrAngle, row.ishaAngle, row.adjustments,
            )
        }
        return result.values.toList()
    }

    fun entryFor(countryCode: String?): Entry? = countryCode?.uppercase()?.let { byCountry[it] }

    fun methodFor(countryCode: String?): CalcMethod = entryFor(countryCode)?.method ?: DEFAULT
}

/**
 * الدولة من معرّف المنطقة الزمنية للجهاز، فلا يُرسل الموقع إلى أحد لمعرفتها.
 * يغطي الدول العربية وما يجاورها فقط. المعرّف المشترك بين دولتين لا يُذكر.
 */
object TimeZoneCountry {
    private val zones: Map<String, String> = mapOf(
        "Africa/Cairo" to "EG",
        "Asia/Riyadh" to "SA",
        "Asia/Dubai" to "AE",
        "Asia/Kuwait" to "KW",
        "Asia/Qatar" to "QA",
        "Asia/Bahrain" to "BH",
        "Asia/Muscat" to "OM",
        "Asia/Amman" to "JO",
        "Asia/Damascus" to "SY",
        "Asia/Beirut" to "LB",
        "Asia/Baghdad" to "IQ",
        "Asia/Gaza" to "PS",
        "Asia/Hebron" to "PS",
        "Asia/Aden" to "YE",
        "Africa/Casablanca" to "MA",
        "Africa/El_Aaiun" to "MA",
        "Africa/Algiers" to "DZ",
        "Africa/Tunis" to "TN",
        "Africa/Tripoli" to "LY",
        "Africa/Khartoum" to "SD",
        "Africa/Nouakchott" to "MR",
        "Europe/Istanbul" to "TR",
        "Asia/Karachi" to "PK",
    )

    fun countryFor(zoneId: String?): String? = zoneId?.let { zones[it] }

    /** المنطقة الزمنية الرئيسية لدولة (أول ما يُذكر لها)، لعرض مواقيت مدينة مختارة بتوقيتها. */
    fun zoneFor(countryCode: String?): String? =
        countryCode?.uppercase()?.let { cc -> zones.entries.firstOrNull { it.value == cc }?.key }
}

/** دولة من حدّد موقعه بالجهاز، بلا أي اتصال. */
object CountryGuess {
    /** ما يُحفظ مع الموقع: null حين تكفي المنطقة الزمنية (وتُتابَع إن سافر)، وإلا دولة أقرب مدينة معروفة، أو null. */
    fun fallback(zoneId: String?, point: GeoPoint): String? =
        if (TimeZoneCountry.countryFor(zoneId) != null) null else Cities.nearest(point)?.countryCode
}
