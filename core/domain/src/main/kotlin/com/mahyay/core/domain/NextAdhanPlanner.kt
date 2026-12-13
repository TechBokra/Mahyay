package com.mahyay.core.domain

import com.mahyay.core.model.AdhanMode
import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.Prayer
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * منطق الجدولة الخالص: موعد كل خانة أذان. لا AlarmManager هنا، فيُختبر كله باختبارات وحدة.
 * المواعيد تُحسب بالمنطقة الزمنية الحالية، فتغيّرها (أو التوقيت الصيفي) يُعالَج بإعادة الاستدعاء.
 */
object NextAdhanPlanner {

    /** أقرب موعد لـ [prayer] بعد [now] تماماً: اليوم أو غداً أو بعد غد. */
    fun nextOccurrence(
        prayer: Prayer,
        now: Instant,
        zone: TimeZone,
        timesFor: (LocalDate) -> DayTimes,
    ): Instant {
        require(prayer.hasAdhan) { "$prayer has no adhan" }
        val today = now.toLocalDateTime(zone).date
        for (offset in 0..2) {
            val t = timesFor(today.plus(offset, DateTimeUnit.DAY))[prayer]
            if (t > now) return t
        }
        error("no upcoming $prayer within 3 days of $now")
    }

    /** خطة الخانات: لكل صلاة مفعّلة موعدها القادم. المعطّلة (OFF) لا خانة لها. */
    fun plan(
        modes: Map<Prayer, AdhanMode>,
        now: Instant,
        zone: TimeZone,
        timesFor: (LocalDate) -> DayTimes,
    ): Map<Prayer, Instant> {
        val cache = HashMap<LocalDate, DayTimes>()
        val cached: (LocalDate) -> DayTimes = { d -> cache.getOrPut(d) { timesFor(d) } }
        return Prayer.adhanPrayers
            .filter { (modes[it] ?: AdhanMode.TAKBIR) != AdhanMode.OFF }
            .associateWith { nextOccurrence(it, now, zone, cached) }
    }
}
