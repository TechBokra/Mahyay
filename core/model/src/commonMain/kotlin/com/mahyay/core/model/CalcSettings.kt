package com.mahyay.core.model

/**
 * طرق الحساب المتاحة للمستخدم. الأولى جاهزة في مكتبة adhan2، والباقي بزوايا
 * من جدول الدول في core:domain. الاسم ثابت لأنه يُحفظ في الإعدادات.
 */
enum class CalcMethod {
    EGYPTIAN,
    UMM_AL_QURA,
    DUBAI,
    KUWAIT,
    QATAR,
    MUSLIM_WORLD_LEAGUE,
    KARACHI,
    TURKEY,
    JORDAN,
    ALGERIA,
    TUNISIA,

    /** فجر 18° وعشاء 18° بلا تعديلات (ليبيا، السودان، فلسطين — قيد التحقق). */
    ANGLES_18_18,
}

enum class AsrSchool { SHAFI, HANAFI }

/** تعديل يدوي بالدقائق لكل صلاة، فوق تعديلات الطريقة نفسها. */
data class MinuteAdjustments(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0,
) {
    operator fun get(prayer: Prayer): Int = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    companion object {
        val NONE = MinuteAdjustments()
    }
}

/**
 * إعدادات الحساب كما يختارها المستخدم. [countryCode] رمز ISO من حرفين
 * (null = غير معروف). [method] null = حسب الدولة آلياً.
 */
data class CalcSettings(
    val countryCode: String? = null,
    val method: CalcMethod? = null,
    val asr: AsrSchool = AsrSchool.SHAFI,
    val adjustments: MinuteAdjustments = MinuteAdjustments.NONE,
    /** تعديل التاريخ الهجري بالأيام: −1 أو 0 أو +1. */
    val hijriOffset: Int = 0,
) {
    init {
        require(hijriOffset in -1..1) { "hijriOffset must be -1..1, was $hijriOffset" }
    }
}
