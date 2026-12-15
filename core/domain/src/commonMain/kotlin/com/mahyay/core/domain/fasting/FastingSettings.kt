package com.mahyay.core.domain.fasting

import com.mahyay.core.model.HijriDate
import kotlinx.datetime.DayOfWeek

enum class DayId {
    RAMADAN, EID_FITR, EID_ADHA, TASHRIQ, MONDAY, THURSDAY, WHITE_DAYS,
    ARAFAH, TASUA, ASHURA, SIX_SHAWWAL,
}

sealed interface DayPattern {
    fun matches(weekday: DayOfWeek, date: HijriDate): Boolean

    data class Weekly(val day: DayOfWeek) : DayPattern {
        override fun matches(weekday: DayOfWeek, date: HijriDate) = weekday == day
    }

    data class Lunar(val month: Int?, val days: IntRange) : DayPattern {
        init {
            require(month == null || month in 1..12)
            require(!days.isEmpty() && days.first >= 1 && days.last <= 30)
        }

        override fun matches(weekday: DayOfWeek, date: HijriDate) =
            (month == null || month == date.month) && date.day in days
    }
}

data class FastingSettings(
    val excluded: Map<DayId, DayPattern> = mapOf(
        DayId.RAMADAN to DayPattern.Lunar(9, 1..30), // TODO(ق3)
        DayId.EID_FITR to DayPattern.Lunar(10, 1..1), // TODO(ق3)
        DayId.EID_ADHA to DayPattern.Lunar(12, 10..10), // TODO(ق3)
        DayId.TASHRIQ to DayPattern.Lunar(12, 11..13), // TODO(ق3)
    ),
    val reminders: Map<DayId, DayPattern> = mapOf(
        DayId.MONDAY to DayPattern.Weekly(DayOfWeek.MONDAY), // TODO(ق3)
        DayId.THURSDAY to DayPattern.Weekly(DayOfWeek.THURSDAY), // TODO(ق3)
        DayId.WHITE_DAYS to DayPattern.Lunar(null, 13..15), // TODO(ق3)
        DayId.ARAFAH to DayPattern.Lunar(12, 9..9), // TODO(ق3)
        DayId.TASUA to DayPattern.Lunar(1, 9..9), // TODO(ق3)
        DayId.ASHURA to DayPattern.Lunar(1, 10..10), // TODO(ق3)
        DayId.SIX_SHAWWAL to DayPattern.Lunar(10, 2..30), // TODO(ق3)
    ),
    val automaticDays: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY, // TODO(ق3)
        DayOfWeek.THURSDAY, // TODO(ق3)
    ),
    val warningMargin: Int = 0,
    val shawwalTarget: Int = 6, // TODO(ق3)
    val showAllShawwalOptions: Boolean = false,
) {
    init {
        require(warningMargin >= 0)
        require(shawwalTarget in 0..30)
    }
}
