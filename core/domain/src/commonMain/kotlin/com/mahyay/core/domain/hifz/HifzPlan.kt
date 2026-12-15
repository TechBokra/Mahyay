package com.mahyay.core.domain.hifz

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
enum class DoseUnit { AYAH, PAGE }

@Serializable
enum class CatchUp { EXTEND, SPREAD, REST_DAYS }

@Serializable
enum class Rating { MASTERED, REINFORCE }

@Serializable
data class HifzScope(val juz: Int? = null) {
    init { require(juz == null || juz in 1..30) }

    companion object {
        val Amma = HifzScope(30)
        val Tabarak = HifzScope(29)
        val Whole = HifzScope()
    }
}

@Serializable
data class HifzPlan(
    val scope: HifzScope,
    val unit: DoseUnit,
    val dose: Int,
    val isoWeekdays: Set<Int>,
    val catchUp: CatchUp,
) {
    init {
        require(dose > 0)
        require(isoWeekdays.isNotEmpty() && isoWeekdays.all { it in 1..7 })
    }

    val daysPerWeek: Int get() = isoWeekdays.size
}

@Serializable
data class Wird(
    val date: LocalDate,
    val fresh: List<AyahRef>,
    val recent: List<AyahRef>,
    val distant: List<AyahRef>,
    val planRevision: Long,
) {
    fun assessment(part: Part, rating: Rating): HifzEvent.Assess {
        val refs = when (part) {
            Part.FRESH -> fresh
            Part.RECENT -> recent
            Part.DISTANT -> distant
        }
        return HifzEvent.Assess(date, part, rating, planRevision, refs)
    }
}
