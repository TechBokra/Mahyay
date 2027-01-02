package com.mahyay.core.domain.khatma

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * خطة ختم: [khatmas] ختمة في [days] يوماً بدءاً من [start].
 * سجل القراءة [log] بالشكل نفسه لحقل dailyQuran في 1.3.1: تاريخ ← صفحات قُرئت ذلك اليوم ([MushafPages.id]).
 * [mushaf]: عدد صفحات المصحف الذي تُحسب به الخطة. [offset]: فرق الموضع عن عدد المسجّل بعد الانتقال من مصحف إلى آخر،
 * فالسجل القديم يبقى كما قُرئ ولا يُعاد ترقيمه.
 */
@Serializable
data class KhatmaState(
    val start: LocalDate,
    val days: Int,
    val khatmas: Int = 1,
    val log: Map<LocalDate, List<Int>> = emptyMap(),
    val mushaf: Int = MushafPages.MADANI,
    val offset: Int = 0,
    val moved: Moved? = null,
) {
    init {
        require(days >= 1) { "days: $days" }
        require(khatmas >= 1) { "khatmas: $khatmas" }
        require(mushaf == MushafPages.MADANI || mushaf == MushafPages.SHAMARLY) { "mushaf: $mushaf" }
    }

    /** آخر انتقال بين المصحفين: كان المقروء [from] فصار [to]. الرجوع بلا قراءة يعيد [from] نفسه لا أقرب صفحة إليه. */
    @Serializable
    data class Moved(val from: Int, val to: Int)

    val end: LocalDate get() = start.plus(days - 1, DateTimeUnit.DAY)
    val totalPages: Int get() = mushaf * khatmas
    fun label(page: Int): Int = MushafPages.label(mushaf, page)
}

/** ورد اليوم: صفحات متتالية من [from] (قد يلتف بعد آخر المصحف إلى 1 في الختمة التالية). */
data class KhatmaToday(
    val dayIndex: Int,
    val readTotal: Int,
    val readToday: Int,
    val targetToday: Int,
    val pages: List<Int>,
    val finished: Boolean,
) {
    val leftToday: Int get() = (targetToday - readToday).coerceAtLeast(0)
}

object Khatma {
    fun readTotal(state: KhatmaState): Int = (state.offset + state.log.values.sumOf { it.distinct().size }).coerceAtLeast(0)

    /** الصفحة التالية في المصحف بعد ما قُرئ. */
    fun nextPage(state: KhatmaState): Int = readTotal(state) % state.mushaf + 1

    /**
     * ورد [date]: الباقي مقسوماً على الأيام الباقية (تشمل اليوم) مقرّباً لأعلى، فالتأخير يُوزَّع تلقائياً.
     * ما قُرئ اليوم لا يُنقص الهدف أثناء اليوم.
     */
    fun today(state: KhatmaState, date: LocalDate): KhatmaToday {
        val total = readTotal(state)
        val readToday = state.log[date]?.distinct()?.size ?: 0
        val before = (total - readToday).coerceAtLeast(0)
        val dayIndex = state.start.daysUntil(date).coerceIn(0, state.days - 1)
        val daysLeft = (state.days - dayIndex).coerceAtLeast(1)
        val remaining = (state.totalPages - before).coerceAtLeast(0)
        val target = if (date < state.start) 0 else (remaining + daysLeft - 1) / daysLeft
        val first = before % state.mushaf
        val pages = List(target) { (first + it) % state.mushaf + 1 }
        return KhatmaToday(dayIndex, total, readToday, target, pages, total >= state.totalPages)
    }

    /** يسجّل صفحات في يوم [date] (تُهمل المكررة في اليوم نفسه وما خارج المصحف). */
    fun record(state: KhatmaState, date: LocalDate, pages: Iterable<Int>): KhatmaState {
        val add = pages.filter { it in 1..state.mushaf }.map { MushafPages.id(state.mushaf, it) }
        if (add.isEmpty()) return state
        val merged = ((state.log[date] ?: emptyList()) + add).distinct()
        return state.copy(log = state.log + (date to merged))
    }

    /** يسجّل التالي حتى الصفحة [upTo] شاملة. */
    fun recordUpTo(state: KhatmaState, date: LocalDate, upTo: Int): KhatmaState {
        require(upTo in 1..state.mushaf)
        val from = nextPage(state)
        val pages = if (upTo >= from) (from..upTo).toList() else (from..state.mushaf) + (1..upTo)
        return record(state, date, pages)
    }

    /** «قرأت ورد اليوم»: ما بقي منه وحده. */
    fun recordToday(state: KhatmaState, date: LocalDate): KhatmaState {
        val t = today(state, date)
        val done = state.log[date].orEmpty()
        return record(state, date, t.pages.filter { MushafPages.id(state.mushaf, it) !in done }.takeLast(t.leftToday))
    }

    /** ينقل الخطة إلى مصحف آخر عند الموضع نفسه: [read] عدد صفحات المصحف الجديد المقروءة. الأيام والبداية والسجل كما هي. */
    fun moveTo(state: KhatmaState, mushaf: Int, read: Int): KhatmaState {
        val now = readTotal(state)
        val to = state.moved?.takeIf { it.to == now }?.from ?: read
        return state.copy(mushaf = mushaf, offset = to - state.log.values.sumOf { it.distinct().size }, moved = KhatmaState.Moved(now, to))
    }

    /** يقسم ورد اليوم على الصلوات الخمس بالتساوي قدر الإمكان (الأوائل يأخذون الزيادة). */
    fun splitByPrayers(pages: List<Int>, parts: Int = 5): List<List<Int>> {
        require(parts > 0)
        val base = pages.size / parts
        val extra = pages.size % parts
        var i = 0
        return List(parts) { p ->
            val n = base + if (p < extra) 1 else 0
            pages.subList(i, i + n).also { i += n }
        }
    }
}

object KhatmaStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    fun encode(state: KhatmaState): String = json.encodeToString(KhatmaState.serializer(), state)
    fun decode(raw: String?): KhatmaState? =
        raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(KhatmaState.serializer(), it) }.getOrNull() }
}
