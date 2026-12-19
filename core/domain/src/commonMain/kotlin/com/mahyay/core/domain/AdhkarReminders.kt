package com.mahyay.core.domain

import com.mahyay.core.content.AdhkarSection
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

data class AdhkarReminder(val section: AdhkarSection, val at: Instant, val prayer: Prayer? = null)

class AdhkarReminders(private val calculator: PrayerTimesCalculator) {
    /** The date identifies the prayer day. A delay can move the reminder past midnight. */
    fun forDay(
        date: LocalDate,
        zone: TimeZone,
        location: GeoPoint,
        settings: CalcSettings,
        morning: LocalTime,
        evening: LocalTime,
        afterPrayerMinutes: Int,
    ): List<AdhkarReminder> {
        require(afterPrayerMinutes >= 0)
        val times = calculator.dayTimes(location, date, settings)
        return buildList {
            add(AdhkarReminder(AdhkarSection.MORNING, LocalDateTime(date, morning).toInstant(zone)))
            add(AdhkarReminder(AdhkarSection.EVENING, LocalDateTime(date, evening).toInstant(zone)))
            for (prayer in Prayer.entries.filter { it.hasAdhan }) {
                add(AdhkarReminder(AdhkarSection.AFTER_PRAYER, times[prayer] + afterPrayerMinutes.minutes, prayer))
            }
        }.sortedBy { it.at }
    }
}
