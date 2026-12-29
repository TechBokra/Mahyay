package com.mahyay.core.domain.palm

import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.PrayerStatus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * نخلة يوم واحد. [logged]: ما أُنجز في اليوم نفسه، دون هدف الأسبوع الذي اكتمل قبله. الصلوات الخمس [prayers] هي الجذع: فرض ثابت لا يُختار منه عدد ولا يدخل التحدي.
 * السعف: [early] صلاة في أول وقتها، و[goalsDone] من أهداف اليوم [goals].
 */
data class PalmDay(val date: LocalDate, val prayers: Int, val early: Int, val goalsDone: Int, val goals: Int, val challenge: Int, val logged: Int = goalsDone, val excused: Boolean = false) {
    val fronds: Int get() = early + goalsDone
    val slots: Int get() = PRAYERS + goals

    /** تُثمر بثلاثة معاً: الخمس، وتحدي أول الوقت، وهدف واحد على الأقل إن كانت له أهداف. */
    /** يوم العذر: لا تقصير فيه، ويُثمر بهدف واحد. */
    val fruitful: Boolean get() = if (excused) goalsDone > 0 else prayers == PRAYERS && early >= challenge && (goals == 0 || goalsDone > 0)

    companion object { const val PRAYERS = 5 }
}

/** ملخص بستان شهر حتى اليوم. */
data class PalmMonth(val days: List<PalmDay>) {
    val fruitful: Int get() = days.count { it.fruitful }
    val early: Int get() = days.sumOf { it.early }
    val goalsDone: Int get() = days.sumOf { it.logged }
}

/** النخلة تُحسب كلها من سجل الصلاة وصفحة «أهدافي»: لا تسجيل خاص بها ولا نسخة ثانية من البيانات. */
object PalmTree {
    const val MAX_GOALS = 5
    const val DEFAULT_CHALLENGE = 1

    /** أهداف [date]: المتكررة الظاهرة التي أُنشئت قبله ولم تنتهِ، والمخفي لاحقاً يبقى في يوم أُنجز فيه. */
    fun goalsOn(goals: List<Goal>, date: LocalDate, zone: TimeZone): List<Goal> = goals.filter { g ->
        val born = g.createdAt?.toLocalDateTime(zone)?.date
        g.isDaily && (g.doneOn(date) || (!g.isHidden && g.status == "active" && !g.expired(date) && (born == null || born <= date)))
    }.sortedByDescending { it.doneOn(date) }.take(MAX_GOALS)

    /** اكتمل هدف الأسبوع أو الشهر قبل اليوم: لا يُطلب منه اليوم شيء. */
    fun doneFor(goal: Goal, date: LocalDate): Boolean =
        goal.doneOn(date) || (goal.period != Goal.PERIOD_DAY && goal.periodRange(date).let { r -> goal.completedDays.count { it in r && it <= date } } >= goal.timesPerPeriod)

    fun day(date: LocalDate, prayers: Map<String, String>, goals: List<Goal>, challenge: Int, zone: TimeZone, excused: Boolean = false): PalmDay {
        val st = prayers.values.mapNotNull { PrayerStatus.of(it) }
        val today = goalsOn(goals, date, zone)
        return PalmDay(
            date,
            prayers = if (excused) PalmDay.PRAYERS else st.count { it != PrayerStatus.MISSED }.coerceAtMost(PalmDay.PRAYERS),
            early = st.count { it == PrayerStatus.EARLY }.coerceAtMost(PalmDay.PRAYERS),
            goalsDone = today.count { doneFor(it, date) }, goals = today.size, challenge = challenge,
            excused = excused,
            logged = today.count { it.doneOn(date) },
        )
    }

    /** أيام الشهر الذي فيه [date] حسب [key] (مفتاح الشهر الهجري لليوم). */
    fun monthOf(date: LocalDate, key: (LocalDate) -> String): List<LocalDate> {
        val k = key(date)
        fun walk(step: Int) = generateSequence(date.plus(step, DateTimeUnit.DAY)) { it.plus(step, DateTimeUnit.DAY) }.take(31).takeWhile { key(it) == k }.toList()
        return walk(-1).reversed() + date + walk(1)
    }

    /** أول يوم في كل شهر من آخر [count] أشهر، الأقدم أولاً. */
    fun lastMonths(today: LocalDate, count: Int, key: (LocalDate) -> String): List<LocalDate> =
        generateSequence(monthOf(today, key).first()) { monthOf(it.minus(1, DateTimeUnit.DAY), key).first() }.take(count).toList().reversed()

    /**
     * التحدي يُحفظ بتاريخ بدئه («2026-12-29:1;2027-01-10:3») فلا يغيّر رفعُه نخلات الأيام الماضية.
     */
    fun challengeOn(raw: String?, date: LocalDate): Int =
        parse(raw).lastOrNull { it.first <= date }?.second ?: DEFAULT_CHALLENGE

    fun withChallenge(raw: String?, today: LocalDate, value: Int): String =
        (parse(raw).filter { it.first < today } + (today to value.coerceIn(1, PalmDay.PRAYERS))).takeLast(60).joinToString(";") { "${it.first}:${it.second}" }

    private fun parse(raw: String?): List<Pair<LocalDate, Int>> = raw.orEmpty().split(';').mapNotNull { part ->
        val (d, n) = part.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
        val date = runCatching { LocalDate.parse(d) }.getOrNull() ?: return@mapNotNull null
        n.toIntOrNull()?.takeIf { it in 1..PalmDay.PRAYERS }?.let { date to it }
    }.sortedBy { it.first }
}
