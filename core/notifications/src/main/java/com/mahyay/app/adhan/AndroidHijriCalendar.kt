package com.mahyay.app.adhan

import android.icu.util.Calendar
import android.icu.util.GregorianCalendar
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.model.HijriDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** تقويم أم القرى من ICU في أندرويد، دون تعديل المستخدم (يُطبَّق في core:domain). */
object AndroidHijriCalendar : HijriCalendar {
    override fun toHijri(date: LocalDate): HijriDate {
        val utc = TimeZone.getTimeZone("UTC")
        val g = GregorianCalendar(utc).apply {
            clear()
            set(date.year, date.month.number - 1, date.day, 12, 0, 0)
        }
        val h = IslamicCalendar(utc, ULocale.ROOT).apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            timeInMillis = g.timeInMillis
        }
        return HijriDate(
            year = h.get(Calendar.YEAR),
            month = h.get(Calendar.MONTH) + 1,
            day = h.get(Calendar.DAY_OF_MONTH),
        )
    }
}
