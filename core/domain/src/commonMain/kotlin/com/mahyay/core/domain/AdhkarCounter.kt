package com.mahyay.core.domain

import com.mahyay.core.content.AdhkarEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

data class AdhkarDay(val date: LocalDate, val counts: Map<String, Int> = emptyMap())

/** Day boundaries follow the supplied local calendar, even on short or long days. */
class AdhkarCounter(entries: List<AdhkarEntry>) {
    private val targets = entries.associate { it.id to it.repetitions }
    private val chapters = entries.groupBy({ it.chapterNumber }, { it.id })

    init {
        require(targets.size == entries.size)
        require(entries.all { it.id.isNotBlank() && it.id == it.id.trim() && it.chapterNumber > 0 && it.repetitions > 0 })
    }

    fun current(state: AdhkarDay?, now: Instant, zone: TimeZone): AdhkarDay {
        val date = now.toLocalDateTime(zone).date
        return state?.takeIf { it.date == date } ?: AdhkarDay(date)
    }

    fun count(state: AdhkarDay?, id: String, now: Instant, zone: TimeZone): Int =
        current(state, now, zone).counts.getOrElse(id) { 0 }.coerceIn(0, targets.getValue(id))

    fun increment(state: AdhkarDay?, id: String, now: Instant, zone: TimeZone): AdhkarDay {
        val today = current(state, now, zone)
        val target = targets.getValue(id)
        val previous = today.counts.getOrElse(id) { 0 }.coerceIn(0, target)
        val next = if (previous == target) target else previous + 1
        return today.copy(counts = today.counts + (id to next))
    }

    fun reset(state: AdhkarDay?, id: String, now: Instant, zone: TimeZone): AdhkarDay {
        require(id in targets)
        val today = current(state, now, zone)
        return today.copy(counts = today.counts - id)
    }

    fun isComplete(state: AdhkarDay?, chapterNumber: Int, now: Instant, zone: TimeZone): Boolean {
        val today = current(state, now, zone)
        return chapters.getValue(chapterNumber).all { id ->
            today.counts.getOrElse(id) { 0 } >= targets.getValue(id)
        }
    }
}
