package com.mahyay.core.domain.tracking

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** ملخص الإحصائيات لآخر [days] يوماً تنتهي في [today]، من سجلات بشكل 1.3.1. */
data class StatsSummary(
    val days: List<DayStat>,
    val prayersDone: Int,
    val prayersOnTime: Int,
    val prayersLogged: Int,
    val pagesRead: Int,
    val activeDays: Int,
    /** أيام المدة دون أيام العذر التي لا نشاط فيها. */
    val countedDays: Int = days.size,
) {
    val onTimeRate: Int get() = if (prayersLogged == 0) 0 else prayersOnTime * 100 / prayersLogged
}

data class DayStat(val date: LocalDate, val prayersDone: Int, val pages: Int)

object Statistics {
    fun summarize(
        today: LocalDate,
        days: Int,
        prayers: Map<LocalDate, Map<String, String>>,
        quran: Map<LocalDate, List<Int>>,
        excused: Set<LocalDate> = emptySet(),
    ): StatsSummary {
        require(days > 0)
        val range = (days - 1 downTo 0).map { today.minus(it, DateTimeUnit.DAY) }
        val stats = range.map { d ->
            val st = prayers[d].orEmpty().values.mapNotNull { PrayerStatus.of(it) }
            DayStat(d, st.count { it != PrayerStatus.MISSED }, quran[d].orEmpty().distinct().size)
        }
        val all = range.flatMap { d -> prayers[d].orEmpty().values.mapNotNull { PrayerStatus.of(it) } }
        return StatsSummary(
            days = stats,
            prayersDone = all.count { it != PrayerStatus.MISSED },
            prayersOnTime = all.count { it == PrayerStatus.EARLY || it == PrayerStatus.ON_TIME },
            prayersLogged = all.size,
            pagesRead = stats.sumOf { it.pages },
            activeDays = stats.count { it.prayersDone > 0 || it.pages > 0 },
            countedDays = stats.count { it.date !in excused || it.prayersDone > 0 || it.pages > 0 },
        )
    }
}
