package com.mahyay.core.domain.hifz

import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.HijriCalendar
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

class HifzEngine(private val index: QuranIndex, private val calendar: HijriCalendar) {
    private val refs = buildList {
        var surah = 1
        while (size < index.totalAyahs) {
            val count = index.ayahCount(surah)
            require(count > 0)
            for (ayah in 1..count) add(AyahRef(surah, ayah))
            surah++
        }
        require(size == index.totalAyahs)
    }

    private fun scoped(plan: HifzPlan) =
        refs.filter { plan.scope.juz == null || index.juz(it) == plan.scope.juz }

    private fun groups(plan: HifzPlan, items: List<AyahRef>): List<List<AyahRef>> =
        when (plan.unit) {
            DoseUnit.AYAH -> items.map { listOf(it) }
            DoseUnit.PAGE -> items.groupBy { index.page(it) }.values.toList()
        }

    private fun remaining(state: HifzState): List<List<AyahRef>> {
        val excluded = state.memories.mapTo(mutableSetOf()) { it.ref } + state.pending
        return groups(state.plan, scoped(state.plan).filterNot { it in excluded })
    }

    private fun scheduled(plan: HifzPlan, date: LocalDate) = date.dayOfWeek.isoDayNumber in plan.isoWeekdays

    private fun quota(plan: HifzPlan, date: LocalDate, debt: Int): Int {
        val dose = plan.dose.coerceAtMost(refs.size)
        return when {
            !scheduled(plan, date) -> if (plan.catchUp == CatchUp.REST_DAYS) minOf(debt, dose) else 0
            plan.catchUp == CatchUp.SPREAD -> dose + minOf(debt, dose / 2)
            else -> dose
        }
    }

    private fun extra(plan: HifzPlan, date: LocalDate, taken: Int): Int =
        if (scheduled(plan, date)) maxOf(0, taken - plan.dose) else taken

    private fun advance(state: HifzState, date: LocalDate): HifzState {
        require(date >= state.date)
        if (date == state.date) return state
        val plan = state.plan
        val days = state.date.daysUntil(date)
        val weeks = days / 7
        val partial = (0 until days % 7).count { scheduled(plan, state.date.plus(it, DateTimeUnit.DAY)) }
        val missed = weeks * plan.daysPerWeek + partial -
            if (Part.FRESH in state.done && scheduled(plan, state.date)) 1 else 0
        val debt = minOf(remaining(state).size.toLong(), state.debt + missed.toLong() * plan.dose)
        return state.copy(date = date, debt = debt.toInt(), done = emptySet())
    }

    fun reduce(state: HifzState, event: HifzEvent): HifzState {
        val current = advance(state, event.date)
        return when (event) {
            is HifzEvent.Advance -> current
            is HifzEvent.Change -> {
                val sameTarget = current.plan.scope == event.plan.scope && current.plan.unit == event.plan.unit
                current.copy(
                    plan = event.plan,
                    debt = if (sameTarget) current.debt else 0,
                    planRevision = current.planRevision + 1,
                )
            }
            is HifzEvent.Assess -> {
                val expected = today(current).assessment(event.part, event.rating)
                if (event != expected || event.refs.isEmpty()) state else assess(current, event)
            }
        }
    }

    fun today(state: HifzState): Wird {
        val plan = state.plan
        val fresh = if (Part.FRESH in state.done || state.pending.isNotEmpty()) emptyList()
            else remaining(state).take(quota(plan, state.date, state.debt)).flatten()
        val (near, old) = state.memories.filter { it.lastReview < state.date }.partition {
            it.reinforce || it.learned.daysUntil(state.date) <= 7
        }
        val recent = state.pending + if (Part.RECENT in state.done) emptyList() else near.map { it.ref }
        val distant = if (Part.DISTANT in state.done) emptyList() else {
            val ordered = old.sortedBy { it.lastReview }.map { it.ref }
            groups(plan, ordered).take(plan.dose).flatten()
        }
        return Wird(state.date, fresh, recent, distant, state.planRevision)
    }

    private fun assess(state: HifzState, event: HifzEvent.Assess): HifzState {
        val part = event.part
        val mastered = event.rating == Rating.MASTERED
        val date = state.date
        val done = state.done + part
        if (part == Part.FRESH) {
            val spent = extra(state.plan, date, groups(state.plan, event.refs).size)
            val next = state.copy(
                memories = if (mastered) state.memories + event.refs.map { Memory(it, date) } else state.memories,
                pending = if (mastered) emptyList() else event.refs,
                done = done,
            )
            return next.copy(debt = minOf(state.debt - spent, remaining(next).size))
        }

        val reviewed = event.refs.toSet()
        val promote = part == Part.RECENT && mastered && state.pending.isNotEmpty()
        val updated = state.memories.map {
            if (it.ref in reviewed) it.copy(lastReview = date, reinforce = !mastered) else it
        }
        return state.copy(
            memories = if (promote) updated + state.pending.map { Memory(it, date) } else updated,
            pending = if (promote) emptyList() else state.pending,
            done = done,
        )
    }

    // Assume all remaining assignments succeed, including any pending review today.
    fun completion(state: HifzState, hijriOffset: Int = 0): Completion {
        var date = state.date
        var left = remaining(state).size
        var debt = state.debt
        if (left == 0) {
            val scope = scoped(state.plan).toSet()
            if (state.pending.none { it in scope }) {
                date = state.memories.filter { it.ref in scope }.maxOf { it.learned }
            }
        }
        while (left > 0) {
            if (date != state.date || Part.FRESH !in state.done) {
                val taken = minOf(left, quota(state.plan, date, debt))
                left -= taken
                debt -= extra(state.plan, date, taken)
            }
            if (left > 0) date = date.plus(1, DateTimeUnit.DAY)
        }
        val hijri = Hijri.forDate(calendar, date, hijriOffset)
        return Completion(date, hijri.year, hijri.month, hijri.day)
    }
}
