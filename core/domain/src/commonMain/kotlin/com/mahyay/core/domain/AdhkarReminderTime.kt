package com.mahyay.core.domain

import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * موعد تذكير أذكار يضبطه المستخدم: بعد صلاة (أو الشروق) بعدد دقائق، أو في وقت ثابت.
 * يُحفظ نصاً "ANCHOR|offset|HH:MM" في التفضيلات، ويقرؤه مجدول أندرويد والواجهة معاً.
 */
data class AdhkarReminderTime(val anchor: Prayer?, val offsetMinutes: Int, val fixed: LocalTime) {
    init {
        require(offsetMinutes in MIN_OFFSET..MAX_OFFSET) { "offset: $offsetMinutes" }
    }

    /** null في [anchor] = وقت ثابت. */
    val isFixed: Boolean get() = anchor == null

    fun at(day: DayTimes, zone: TimeZone): Instant =
        anchor?.let { day[it] + offsetMinutes.minutes } ?: LocalDateTime(day.date, fixed).toInstant(zone)

    fun encode(): String =
        "${anchor?.name ?: FIXED}|$offsetMinutes|${fixed.hour.pad()}:${fixed.minute.pad()}"

    companion object {
        const val FIXED = "FIXED"
        const val MIN_OFFSET = 0
        const val MAX_OFFSET = 300
        val MORNING_DEFAULT = AdhkarReminderTime(Prayer.FAJR, 20, LocalTime(6, 0))
        val EVENING_DEFAULT = AdhkarReminderTime(Prayer.ASR, 20, LocalTime(16, 30))

        fun decode(raw: String?, fallback: AdhkarReminderTime): AdhkarReminderTime {
            val parts = raw?.split('|') ?: return fallback
            if (parts.size != 3) return fallback
            return runCatching {
                val anchor = if (parts[0] == FIXED) null else Prayer.valueOf(parts[0])
                val (h, m) = parts[2].split(':').map { it.toInt() }
                AdhkarReminderTime(anchor, parts[1].toInt(), LocalTime(h, m))
            }.getOrDefault(fallback)
        }

        private fun Int.pad() = toString().padStart(2, '0')
    }
}
