package com.mahyay.core.domain.tracking

import com.mahyay.core.model.Prayer
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** حالات تسجيل الصلاة ونقاطها كما في 1.3.1 (prayer_tracking_screen). */
enum class PrayerStatus(val key: String, val points: Int) {
    EARLY("early", 15),
    ON_TIME("on_time", 10),
    LATE("late", 5),
    MISSED("missed", 0);

    companion object {
        fun of(key: String?): PrayerStatus? = entries.firstOrNull { it.key == key }
    }
}

/** مفاتيح الصلوات في 1.3.1. */
val Prayer.trackingKey: String?
    get() = when (this) {
        Prayer.FAJR -> "fajr"
        Prayer.DHUHR -> "dhuhr"
        Prayer.ASR -> "asr"
        Prayer.MAGHRIB -> "maghrib"
        Prayer.ISHA -> "isha"
        Prayer.SUNRISE -> null
    }

/** ما يُكتب عند تسجيل صلاة: الحالة، وعدد ما أُدّي اليوم (weeklyPrayers)، والنقاط (أول تسجيل فقط). */
data class PrayerRecord(val date: LocalDate, val key: String, val status: PrayerStatus, val completedToday: Int, val pointsToAdd: Int)

object PrayerTracking {
    /**
     * [today] حالات اليوم قبل التغيير (مفتاح ← حالة). يعيد null إن لم يتغير شيء.
     * مثل 1.3.1: النقاط تُمنح عند أول تسجيل للصلاة فقط، وتغيير الحالة لاحقاً لا يزيد ولا يُنقص.
     * «أُدّيت» = أي حالة غير missed.
     */
    fun record(date: LocalDate, prayer: Prayer, status: PrayerStatus, today: Map<String, PrayerStatus>): PrayerRecord? {
        val key = prayer.trackingKey ?: return null
        val previous = today[key]
        if (previous == status) return null
        val after = today + (key to status)
        val completed = after.values.count { it != PrayerStatus.MISSED }
        val points = if (previous == null) status.points else 0
        return PrayerRecord(date, key, status, completed, points)
    }
}

/** السلسلة كما في 1.3.1 (StreakCalculator): أيام متتالية تنتهي اليوم أو أمس. */
object Streak {
    /** [excused]: أيام عذر تُتجاوز فلا تقطع السلسلة ولا تزيدها. */
    fun calculate(days: Set<LocalDate>, today: LocalDate, excused: Set<LocalDate> = emptySet()): Int {
        if (days.isEmpty()) return 0
        var expected = today
        // اليوم لم ينتهِ بعد، فغيابه لا يقطع.
        if (expected !in days) expected = expected.minus(1, DateTimeUnit.DAY)
        var n = 0
        while (expected in days || expected in excused) {
            if (expected in days) n++
            expected = expected.minus(1, DateTimeUnit.DAY)
        }
        return n
    }
}

/** سجل الضيف على الجهاز بالشكل نفسه (dailyPrayers)، ليُدمج في الحساب عند الدخول. */
@Serializable
data class LocalPrayerLog(val days: Map<LocalDate, Map<String, String>> = emptyMap()) {
    fun statuses(date: LocalDate): Map<String, PrayerStatus> =
        days[date].orEmpty().mapNotNull { (k, v) -> PrayerStatus.of(v)?.let { k to it } }.toMap()

    fun with(r: PrayerRecord): LocalPrayerLog = copy(days = days + (r.date to (days[r.date].orEmpty() + (r.key to r.status.key))))

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun decode(raw: String?): LocalPrayerLog =
            raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: LocalPrayerLog()
        fun encode(log: LocalPrayerLog): String = json.encodeToString(serializer(), log)
    }
}

/** أيام النشاط المحتسبة للسلسلة من مستند 1.3.1 (extractActivityDates). */
object ActivityDays {
    fun from(doc: kotlinx.serialization.json.JsonObject): Set<LocalDate> {
        fun keys(field: String): List<String> = (doc[field] as? kotlinx.serialization.json.JsonObject)?.keys?.toList().orEmpty()
        val weekly = (doc["weeklyPrayers"] as? kotlinx.serialization.json.JsonObject)?.filter { (_, v) ->
            val c = ((v as? kotlinx.serialization.json.JsonObject)?.get("completed") as? kotlinx.serialization.json.JsonPrimitive)?.content?.toDoubleOrNull() ?: 0.0
            c > 0
        }?.keys.orEmpty()
        return (keys("dailyQuran") + keys("dailyAzkar") + weekly + keys("dailyRewards"))
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
    }
}

/** مفتاح الشهر الهجري في monthlyHijriPoints كما في 1.3.1: yyyy-MM. */
fun hijriMonthKey(year: Int, month: Int): String = "$year-${month.toString().padStart(2, '0')}"
