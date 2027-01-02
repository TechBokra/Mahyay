package com.mahyay.core.domain.tracking

import com.mahyay.core.domain.khatma.Khatma
import com.mahyay.core.domain.khatma.KhatmaState
import com.mahyay.core.domain.khatma.MushafPages
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** صفحات قُرئت في المصحف على هذا الجهاز: تاريخ ← صفحات (شكل dailyQuran في 1.3.1)، سواء وُجدت خطة ورد أم لا. الأرقام [MushafPages.id]. */
@Serializable
data class LocalQuranLog(val days: Map<LocalDate, Set<Int>> = emptyMap()) {
    fun pages(date: LocalDate): Set<Int> = days[date].orEmpty()
    fun with(date: LocalDate, pages: Iterable<Int>): LocalQuranLog {
        val add = pages.filter { MushafPages.valid(it) }
        return if (add.isEmpty()) this else copy(days = days + (date to (pages(date) + add)))
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun decode(raw: String?): LocalQuranLog =
            raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: LocalQuranLog()
        fun encode(log: LocalQuranLog): String = json.encodeToString(serializer(), log)
    }
}

/**
 * صفحة قُرئت (برقمها في مصحف الخطة) تُحسب من ورد الخطة إن كانت من صفحات اليوم أو التالية لما قُرئ.
 * غيرها (تصفح سورة أخرى مثلاً) لا يحرّك الخطة، لأن موضعها يُحسب من عدد ما قُرئ.
 */
fun Khatma.recordFromMushaf(state: KhatmaState, date: LocalDate, page: Int): KhatmaState {
    if (date < state.start) return state
    val t = today(state, date)
    if (t.finished || MushafPages.id(state.mushaf, page) in state.log[date].orEmpty()) return state
    return if (page in t.pages || page == nextPage(state)) record(state, date, listOf(page)) else state
}
