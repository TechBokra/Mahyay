package com.mahyay.core.domain.fasting

import com.mahyay.core.domain.HijriCalendar
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

sealed interface MakeupDays {
    val count: Int

    data class Count(override val count: Int) : MakeupDays {
        init { require(count >= 0) }
    }

    data class Missed(val dates: Set<LocalDate>) : MakeupDays {
        override val count get() = dates.size
    }
}

sealed interface ScheduleMode {
    data object Automatic : ScheduleMode
    data class Manual(val dates: Set<LocalDate>) : ScheduleMode
}

enum class ScheduleWarning { NONE, TIGHT, INSUFFICIENT }

data class MakeupSchedule(
    val nextRamadan: LocalDate,
    val dates: List<LocalDate>,
    val available: Int,
    val unscheduled: Int,
    val warning: ScheduleWarning,
)

data class FastingReminder(val date: LocalDate, val ids: Set<DayId>)

class FastingScheduler(
    calendar: HijriCalendar,
    hijriOffset: Int = 0,
    private val settings: FastingSettings = FastingSettings(),
) {
    private val calendar = FastingCalendar(calendar, hijriOffset)

    /** The start is inclusive. Manual capacity counts only the selected dates. */
    fun makeup(
        start: LocalDate,
        days: MakeupDays,
        mode: ScheduleMode = ScheduleMode.Automatic,
    ): MakeupSchedule {
        if (days is MakeupDays.Missed) require(days.dates.all { it < start })
        val deadline = calendar.nextRamadan(start)
        val candidates = dates(start, deadline).filter { date ->
            val selected = when (mode) {
                ScheduleMode.Automatic -> date.dayOfWeek in settings.automaticDays
                is ScheduleMode.Manual -> date in mode.dates
            }
            selected && !calendar.day(date).excludedBy(settings)
        }.toList()
        val spare = candidates.size - days.count
        val warning = when {
            days.count == 0 -> ScheduleWarning.NONE
            spare < 0 -> ScheduleWarning.INSUFFICIENT
            spare <= settings.warningMargin -> ScheduleWarning.TIGHT
            else -> ScheduleWarning.NONE
        }
        return MakeupSchedule(deadline, candidates.take(days.count), candidates.size, maxOf(0, -spare), warning)
    }

    /** [start, endExclusive). Count prior completions in the same lunar year up to this window's end. */
    fun reminders(
        start: LocalDate,
        endExclusive: LocalDate,
        completedShawwal: Set<LocalDate> = emptySet(),
    ): List<FastingReminder> {
        require(endExclusive >= start)
        val counts = mutableMapOf<Int, Int>()
        for (date in completedShawwal) {
            if (date >= endExclusive) continue
            val day = calendar.day(date)
            if (DayId.SIX_SHAWWAL in day.reminderIds(settings)) {
                val year = day.hijri.year
                counts[year] = counts.getOrElse(year) { 0 } + 1
            }
        }
        return dates(start, endExclusive).mapNotNull { date ->
            val day = calendar.day(date)
            val ids = day.reminderIds(settings).toMutableSet()
            if (DayId.SIX_SHAWWAL in ids) {
                val year = day.hijri.year
                val used = counts.getOrElse(year) { 0 }
                if (date in completedShawwal || used >= settings.shawwalTarget) {
                    ids.remove(DayId.SIX_SHAWWAL)
                } else if (!settings.showAllShawwalOptions) {
                    counts[year] = used + 1
                }
            }
            if (ids.isEmpty()) null else FastingReminder(date, ids)
        }.toList()
    }

    private fun dates(start: LocalDate, endExclusive: LocalDate) =
        (0 until start.daysUntil(endExclusive)).asSequence().map { start.plus(it, DateTimeUnit.DAY) }
}
