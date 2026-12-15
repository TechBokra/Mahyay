package com.mahyay.core.domain.hifz

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class Memory(
    val ref: AyahRef,
    val learned: LocalDate,
    val lastReview: LocalDate = learned,
    val reinforce: Boolean = false,
)

@Serializable
enum class Part { FRESH, RECENT, DISTANT }

@Serializable
data class HifzState(
    val plan: HifzPlan,
    val date: LocalDate,
    val memories: List<Memory> = emptyList(),
    val pending: List<AyahRef> = emptyList(),
    val debt: Int = 0,
    val done: Set<Part> = emptySet(),
    val planRevision: Long = 0,
)

@Serializable
sealed interface HifzEvent {
    val date: LocalDate

    @Serializable
    data class Advance(override val date: LocalDate) : HifzEvent

    @Serializable
    data class Assess(
        override val date: LocalDate,
        val part: Part,
        val rating: Rating,
        val planRevision: Long,
        val refs: List<AyahRef>,
    ) : HifzEvent

    @Serializable
    data class Change(override val date: LocalDate, val plan: HifzPlan) : HifzEvent
}

@Serializable
data class Completion(val date: LocalDate, val hijriYear: Int, val hijriMonth: Int, val hijriDay: Int)
