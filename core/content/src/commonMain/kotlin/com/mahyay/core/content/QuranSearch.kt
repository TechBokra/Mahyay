package com.mahyay.core.content

/**
 * بحث نصي في القرآن على نص Tanzil «Simple Clean» (إملائي بلا تشكيل)، فالكلمة تُكتب كما يكتبها الناس
 * («الصلاة» لا «الصلوة»). النتائج مراجع آيات تُعرض بالنص العثماني. لا يُعدَّل النص نفسه؛ التطبيع للمقارنة فقط.
 */
class QuranSearch private constructor(private val verses: List<Pair<AyahRef, String>>) {
    val size: Int get() = verses.size

    /** الآيات التي تحتوي [query] (كلمة أو أكثر متتالية). [limit] لأول النتائج بترتيب المصحف. */
    fun search(query: String, limit: Int = 200): SearchResult {
        val q = normalize(query).trim()
        if (q.length < 2) return SearchResult(emptyList(), 0)
        val hits = verses.filter { (_, text) -> q in text }.map { it.first }
        return SearchResult(hits.take(limit), hits.size)
    }

    companion object {
        const val SOURCE_ID = "tanzil-simple-clean"

        fun parse(raw: String): QuranSearch {
            val out = ArrayList<Pair<AyahRef, String>>(6300)
            for (line in raw.lineSequence()) {
                if (line.isEmpty() || line.startsWith("#")) continue
                val a = line.indexOf('|')
                val b = line.indexOf('|', a + 1)
                if (a <= 0 || b <= a) continue
                out += AyahRef(line.substring(0, a).toInt(), line.substring(a + 1, b).toInt()) to normalize(line.substring(b + 1))
            }
            require(out.size == 6236) { "عدد الآيات ${out.size}" }
            return QuranSearch(out)
        }

        /** للمقارنة فقط: بلا تشكيل ولا تطويل، والألفات والياء والتاء المربوطة موحّدة، والمسافات مفردة. */
        fun normalize(s: String): String = buildString(s.length) {
            var space = false
            for (c in s) {
                val m = when (c) {
                    in '\u064B'..'\u065F', '\u0670', '\u0640', in '\u06D6'..'\u06ED' -> null
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى' -> 'ي'
                    'ة' -> 'ه'
                    'ؤ', 'ئ' -> 'ء'
                    else -> c
                } ?: continue
                if (m.isWhitespace()) { if (!space && isNotEmpty()) append(' '); space = true } else { append(m); space = false }
            }
        }
    }
}

data class SearchResult(val refs: List<AyahRef>, val total: Int)
