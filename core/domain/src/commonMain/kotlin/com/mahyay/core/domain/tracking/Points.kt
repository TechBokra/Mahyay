package com.mahyay.core.domain.tracking

/** نقاط الأعمال: مصدر واحد للحساب وللشرح المعروض للمستخدم. نقاط الصلاة في [PrayerStatus]، والسنن والنوافل في ملفاتها. */
object Points {
    const val QURAN_PAGE = 5
    const val DHIKR = 5
}

/** نسبة الجزء من الكل مقربةً، من 0 إلى 100. لا تبلغ 100 قبل التمام. */
fun percent(part: Int, whole: Int): Int = when {
    part <= 0 -> 0
    whole <= 0 || part >= whole -> 100
    else -> ((part * 200L + whole) / (2L * whole)).toInt().coerceAtMost(99)
}
