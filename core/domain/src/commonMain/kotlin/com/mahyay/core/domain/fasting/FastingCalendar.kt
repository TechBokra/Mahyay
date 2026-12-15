package com.mahyay.core.domain.fasting

import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.model.HijriDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

internal data class FastingDay(val date: LocalDate, val hijri: HijriDate) {
    fun matches(pattern: DayPattern) = pattern.matches(date.dayOfWeek, hijri)

    fun excludedBy(settings: FastingSettings) = settings.excluded.values.any { matches(it) }

    fun reminderIds(settings: FastingSettings): Set<DayId> =
        if (excludedBy(settings)) emptySet() else settings.reminders.filterValues { matches(it) }.keys
}

internal class FastingCalendar(private val calendar: HijriCalendar, private val offset: Int) {
    init { require(offset in -1..1) }

    fun day(date: LocalDate) = FastingDay(date, Hijri.forDate(calendar, date, offset))

    // A start within Ramadan targets the following year's boundary.
    fun nextRamadan(start: LocalDate): LocalDate {
        val first = day(start).hijri
        val targetYear = if (first.month < 9) first.year else first.year + 1
        // Bound the search even if a platform calendar repeats a date.
        for (delta in 1..360) {
            val date = start.plus(delta, DateTimeUnit.DAY)
            val lunar = day(date).hijri
            require(lunar.year <= targetYear)
            if (lunar.year == targetYear && lunar.isRamadan) {
                require(lunar.day == 1)
                return date
            }
        }
        throw IllegalArgumentException()
    }
}
