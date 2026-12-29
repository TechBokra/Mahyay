package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate

/**
 * أيام العذر التي تعلّمها المرأة بنفسها. على الجهاز وحده: لا تُرفع إلى الحساب ولا تدخل المزامنة ولا أي ملخص.
 * أثرها ألا يُحسب اليوم تقصيراً في النخلة والإحصائيات والسلسلة. لا حكم شرعياً هنا ولا توقّع لأيام قادمة.
 */
object ExcusedDays {
    private const val MAX = 400

    fun decode(raw: String?): Set<LocalDate> =
        raw.orEmpty().split(',').mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }.toSet()

    fun encode(days: Set<LocalDate>): String = days.sorted().takeLast(MAX).joinToString(",")

    fun toggle(days: Set<LocalDate>, day: LocalDate): Set<LocalDate> = if (day in days) days - day else days + day
}
