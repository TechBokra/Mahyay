package com.mahyay.core.content

/**
 * توزيع كلمات المصحف المدني (طبعة مجمع الملك فهد 1421هـ: 604 صفحة × 15 سطراً) على الأسطر.
 * المصدر: QUL (Tarteel)، «Digital Khatt (KFGQPC V2 1421H print) layout»، CC BY 4.0، محوَّلاً إلى ترقيم كلمات Tanzil
 * بـ tools/quran/build_madani_layout.py. نص الكلمات نفسه يبقى نص Tanzil حرفياً.
 *
 * والصيغة نفسها لتوزيع مصحف الشمرلي (521 صفحة، `shamarly-lines.tsv`، tools/quran/build_shamarly_layout.py).
 */
class MadaniLayout private constructor(private val pages: List<List<Line>>) {
    /** موضع كلمة: رقمها في آية Tanzil (1..n)، وn+1 = علامة نهاية الآية. */
    data class WordRef(val surah: Int, val ayah: Int, val word: Int)

    sealed interface Line {
        data class SurahName(val surah: Int) : Line
        /** السطر الثاني من إطار اسم السورة في الشمرلي. */
        data object Blank : Line
        data object Basmala : Line
        data class Words(val start: WordRef, val end: WordRef, val centered: Boolean) : Line
    }

    /** رمز في سطر: كلمة من Tanzil، أو علامة نهاية آية. */
    sealed interface Token {
        val ayah: AyahRef
        data class Word(override val ayah: AyahRef, val text: String, val waqf: String = "") : Token
        /** نجمة بداية الربع قبل أول الآية. */
        data class Rub(override val ayah: AyahRef) : Token
        data class Sajda(override val ayah: AyahRef) : Token
        data class End(override val ayah: AyahRef) : Token
    }

    val pageCount: Int get() = pages.size

    fun page(n: Int): List<Line> = pages[n - 1]

    private val words: List<List<Line.Words>> = pages.map { p -> p.filterIsInstance<Line.Words>() }
    private val starts: List<WordRef> = words.map { it.first().start }

    /** آية أول كلمة في الصفحة، وقد تكون تتمة آية من الصفحة السابقة (الشمرلي). */
    fun first(page: Int): AyahRef = starts[page - 1].let { AyahRef(it.surah, it.ayah) }
    fun last(page: Int): AyahRef = words[page - 1].last().end.let { AyahRef(it.surah, it.ayah) }

    /** الصفحة التي فيها أول كلمة من الآية. */
    fun pageOf(ref: AyahRef): Int =
        starts.indexOfLast { s -> AyahRef(s.surah, s.ayah).let { it < ref || (it == ref && s.word == 1) } } + 1

    /** نهاية كل صفحة بعدد كلمات المصحف من أوله. */
    private fun ends(text: QuranText): IntArray {
        val before = HashMap<AyahRef, Int>()
        var total = 0
        for (s in 1..QuranIndex.surahCount) for (a in 1..QuranIndex.ayahCount(s)) {
            val ref = AyahRef(s, a)
            before[ref] = total
            total += ayahWords(text, ref).size + 1
        }
        return IntArray(pageCount) { p -> starts.getOrNull(p + 1)?.let { before.getValue(AyahRef(it.surah, it.ayah)) + it.word - 1 } ?: total }
    }

    /**
     * [read] صفحة قُرئت بهذا المصحف كم صفحة تساوي في [other]؟ أقرب نهاية صفحة إلى الموضع نفسه.
     * ختمة كاملة تبقى كاملة، وما دونها لا يصير ختمة.
     */
    fun convertRead(read: Int, other: MadaniLayout, text: QuranText): Int {
        val rest = read % pageCount
        val whole = read / pageCount * other.pageCount
        if (rest == 0) return whole
        val at = ends(text)[rest - 1]
        val nearest = other.ends(text).withIndex().minBy { (_, e) -> kotlin.math.abs(e - at) }.index + 1
        return whole + nearest.coerceAtMost(other.pageCount - 1)
    }

    companion object {
        const val SOURCE_ID = "qul-madani-layout"
        const val PAGES = 604
        const val LINES = 15
        private const val BASMALA_WORDS = 4

        const val SHAMARLY_SOURCE_ID = "shamarly-layout"
        const val SHAMARLY_PAGES = 521

        fun parse(raw: String, pages: Int = PAGES): MadaniLayout {
            val byPage = HashMap<Int, MutableList<Pair<Int, Line>>>()
            for (row in raw.lineSequence()) {
                if (row.isBlank() || row.startsWith("#")) continue
                val c = row.split('\t')
                require(c.size == 7) { "سطر غير صالح: ${row.take(30)}" }
                val page = c[0].toInt()
                val line = c[1].toInt()
                val parsed: Line = when (c[2]) {
                    "surah_name" -> Line.SurahName(c[4].toInt())
                    "basmallah" -> Line.Basmala
                    "blank" -> Line.Blank
                    "ayah" -> Line.Words(ref(c[5]), ref(c[6]), c[3] == "1")
                    else -> error("نوع سطر غير معروف: ${c[2]}")
                }
                byPage.getOrPut(page) { mutableListOf() } += line to parsed
            }
            require(byPage.keys == (1..pages).toSet()) { "عدد الصفحات ${byPage.size}" }
            return MadaniLayout((1..pages).map { p -> byPage.getValue(p).sortedBy { it.first }.map { it.second } })
        }

        private fun ref(s: String): WordRef = s.split(':').let { WordRef(it[0].toInt(), it[1].toInt(), it[2].toInt()) }

        /** كلمات الآية في Tanzil بلا البسملة المضمومة إلى أول السورة (عدا الفاتحة والتوبة). */
        fun ayahWords(text: QuranText, ref: AyahRef): List<String> {
            return ayahWords(ref, text.ayah(ref).text.split(' '))
        }

        internal fun ayahWords(ref: AyahRef, words: List<String>): List<String> =
            if (ref.ayah == 1 && ref.surah != 1 && ref.surah != 9) words.drop(BASMALA_WORDS) else words

        /** رموز السطر بالترتيب، من نص Tanzil. */
        fun tokens(text: QuranText, line: Line.Words, marks: MushafMarks = MushafMarks.NONE): List<Token> {
            val out = ArrayList<Token>()
            var s = line.start.surah
            var a = line.start.ayah
            var w = line.start.word
            while (true) {
                val ref = AyahRef(s, a)
                val words = ayahWords(text, ref)
                val last = if (s == line.end.surah && a == line.end.ayah) line.end.word else words.size + 1
                while (w <= last) {
                    if (w == 1 && ref in marks.rubs) out += Token.Rub(ref)
                    out += if (w <= words.size) Token.Word(ref, words[w - 1], marks.waqf(ref, w)) else Token.End(ref)
                    if (marks.isSajda(ref, w)) out += Token.Sajda(ref)
                    w++
                }
                if (s == line.end.surah && a == line.end.ayah) return out
                if (a < QuranIndex.ayahCount(s)) a++ else { s++; a = 1 }
                w = 1
            }
        }
    }
}
