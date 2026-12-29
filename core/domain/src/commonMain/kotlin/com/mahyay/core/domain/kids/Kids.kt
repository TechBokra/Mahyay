package com.mahyay.core.domain.kids

import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.model.Prayer
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/** أعمال الشبل غير الصلوات. */
object KidsTask {
    const val QURAN = "quran"
    const val ADHKAR = "adhkar"
    const val DEED = "deed"
    val ALL = listOf(QURAN, ADHKAR, DEED)
}

/** «نخلة اليوم»: سعفة لكل عمل. [fruitful] = بلغ هدف اليوم الذي اتفق عليه مع والده. */
data class Palm(val date: LocalDate, val fronds: Int, val fruitful: Boolean) {
    companion object { const val FRONDS = 8 }
}

/**
 * وضع الطفل، على الجهاز وحده. الاتفاق مع الوالد: كم صلاة في اليوم (تدرّج)، وكم يوماً في الأسبوع، وما الوعد.
 * لا سلسلة تنكسر: ما فات لا يُنقص شيئاً، وكل أسبوع بستان جديد.
 */
@Serializable
data class KidsState(
    val nick: String = "",
    val prayersTarget: Int = 5,
    val daysTarget: Int = 5,
    val promise: String = "",
    val note: String = "",
    val days: Map<LocalDate, Set<String>> = emptyMap(),
) {
    fun tasks(date: LocalDate): Set<String> = days[date].orEmpty()

    fun toggle(date: LocalDate, task: String): KidsState {
        require(task in KidsTask.ALL)
        val now = tasks(date)
        // يكفي آخر شهرين: السجل لا يكبر بلا حد.
        val kept = days.filterKeys { it > date.minus(KEEP_DAYS, DateTimeUnit.DAY) }
        return copy(days = kept + (date to if (task in now) now - task else now + task))
    }

    fun agree(prayers: Int, daysPerWeek: Int, promise: String): KidsState =
        copy(prayersTarget = prayers.coerceIn(1, 5), daysTarget = daysPerWeek.coerceIn(1, 7), promise = promise.trim().take(PROMISE_MAX))

    /** عدد أيام [week] المثمرة وهل بلغ الاتفاق. */
    fun reached(palms: List<Palm>): Boolean = palms.count { it.fruitful } >= daysTarget

    /** [readQuran]: قرأ في المصحف اليوم فتُحسب وحدها. */
    fun palm(date: LocalDate, prayers: Int, readQuran: Boolean): Palm {
        val done = if (readQuran) tasks(date) + KidsTask.QURAN else tasks(date)
        val p = prayers.coerceIn(0, 5)
        return Palm(date, p + done.size, p >= prayersTarget && done.isNotEmpty())
    }

    companion object {
        const val KEEP_DAYS = 62
        const val PROMISE_MAX = 80
        const val NICK_MAX = 20
        private val json = Json { ignoreUnknownKeys = true }
        fun decode(raw: String?): KidsState =
            raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: KidsState()
        fun encode(s: KidsState): String = json.encodeToString(serializer(), s)

        /** أسبوع البستان من السبت إلى الجمعة. */
        fun week(date: LocalDate): List<LocalDate> {
            val start = date.minus((date.dayOfWeek.isoDayNumber + 1) % 7, DateTimeUnit.DAY)
            return (0..6).map { start.plus(it, DateTimeUnit.DAY) }
        }
    }
}

/** لمسة الطفل على الصلاة: في وقتها قبل دخول ما بعدها (والفجر قبل الشروق)، وإلا «متأخرة». null = لم يحن وقتها. */
fun kidPrayerStatus(prayer: Prayer, now: Instant, at: (Prayer) -> Instant): PrayerStatus? {
    if (now < at(prayer)) return null
    val end = Prayer.entries.getOrNull(prayer.ordinal + 1)?.let(at)
    return if (end == null || now < end) PrayerStatus.ON_TIME else PrayerStatus.LATE
}
