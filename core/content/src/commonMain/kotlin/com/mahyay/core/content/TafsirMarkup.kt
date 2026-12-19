package com.mahyay.core.content

/**
 * المختصر يحيط ألفاظ الآية المفسَّرة بشرطتين سفليتين (_مثل هذا_). هذه علامة تنسيق في المصدر لا جزء
 * من الكلام: تُعرض الألفاظ مميزة وتُخفى الشرطتان. الأحرف نفسها لا تتغير. شرطة بلا زوج تبقى كما هي.
 */
object TafsirMarkup {
    data class Segment(val text: String, val quoted: Boolean)

    fun segments(text: String): List<Segment> {
        val marks = text.indices.filter { text[it] == '_' }
        val paired = if (marks.size % 2 == 0) marks else marks.dropLast(1)
        if (paired.isEmpty()) return listOf(Segment(text, false))
        val out = mutableListOf<Segment>()
        var cursor = 0
        paired.chunked(2).forEach { (open, close) ->
            if (open > cursor) out += Segment(text.substring(cursor, open), false)
            if (close > open + 1) out += Segment(text.substring(open + 1, close), true)
            cursor = close + 1
        }
        if (cursor < text.length) out += Segment(text.substring(cursor), false)
        return out
    }
}
