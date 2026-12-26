package com.mahyay.core.domain.fasting

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * خطة قضاء رمضان على الجهاز: عدد الأيام، وأيام الأسبوع المفضّلة للصيام (ISO 1..7)، وما صامه المستخدم.
 * الجدولة نفسها من [FastingScheduler] (تستبعد رمضان والعيدين والتشريق، وتنتهي قبل رمضان القادم).
 */
@Serializable
data class QadaPlan(
    val total: Int,
    val weekdays: Set<Int> = setOf(DayOfWeek.MONDAY.isoNumber, DayOfWeek.THURSDAY.isoNumber),
    val done: Set<String> = emptySet(),
) {
    init {
        require(total in 1..60)
        require(weekdays.isNotEmpty() && weekdays.all { it in 1..7 })
    }

    val doneDates: Set<LocalDate> get() = done.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
    val remaining: Int get() = (total - doneDates.size).coerceAtLeast(0)

    fun markDone(date: LocalDate): QadaPlan = copy(done = done + date.toString())
    fun unmark(date: LocalDate): QadaPlan = copy(done = done - date.toString())

    /** الأيام القادمة المقترحة بدءاً من [start] (ويُستبعد يوم صامه المستخدم). */
    fun schedule(scheduler: (Set<DayOfWeek>) -> FastingScheduler, start: LocalDate): MakeupSchedule {
        val days = weekdays.map { iso -> DayOfWeek.entries.first { it.isoNumber == iso } }.toSet()
        val from = if (start in doneDates) start.plus(1, kotlinx.datetime.DateTimeUnit.DAY) else start
        return scheduler(days).makeup(from, MakeupDays.Count(remaining))
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun decode(raw: String?): QadaPlan? = raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }
        fun encode(plan: QadaPlan?): String = plan?.let { json.encodeToString(serializer(), it) }.orEmpty()
    }
}

private val DayOfWeek.isoNumber: Int get() = ordinal + 1

