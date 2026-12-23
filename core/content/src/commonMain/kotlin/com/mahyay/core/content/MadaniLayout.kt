package com.mahyay.core.content

/**
 * توزيع كلمات المصحف المدني (طبعة مجمع الملك فهد 1421هـ: 604 صفحة × 15 سطراً) على الأسطر.
 * المصدر: QUL (Tarteel)، «Digital Khatt (KFGQPC V2 1421H print) layout»، CC BY 4.0، محوَّلاً إلى ترقيم كلمات Tanzil
 * بـ tools/quran/build_madani_layout.py. نص الكلمات نفسه يبقى نص Tanzil حرفياً.
 */
class MadaniLayout private constructor(private val pages: List<List<Line>>) {
    /** موضع كلمة: رقمها في آية Tanzil (1..n)، وn+1 = علامة نهاية الآية. */
    data class WordRef(val surah: Int, val ayah: Int, val word: Int)

    sealed interface Line {
        data class SurahName(val surah: Int) : Line
        data object Basmala : Line
        data class Words(val start: WordRef, val end: WordRef, val centered: Boolean) : Line
    }

    /** رمز في سطر: كلمة من Tanzil، أو علامة نهاية آية. */
    sealed interface Token {
        val ayah: AyahRef
        data class Word(override val ayah: AyahRef, val text: String) : Token
        data class End(override val ayah: AyahRef) : Token
    }

    val pageCount: Int get() = pages.size

    fun page(n: Int): List<Line> = pages[n - 1]

    companion object {
        const val SOURCE_ID = "qul-madani-layout"
        const val PAGES = 604
        const val LINES = 15
        private const val BASMALA_WORDS = 4

        fun parse(raw: String): MadaniLayout {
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
                    "ayah" -> Line.Words(ref(c[5]), ref(c[6]), c[3] == "1")
                    else -> error("نوع سطر غير معروف: ${c[2]}")
                }
                byPage.getOrPut(page) { mutableListOf() } += line to parsed
            }
            require(byPage.keys == (1..PAGES).toSet()) { "عدد الصفحات ${byPage.size}" }
            return MadaniLayout((1..PAGES).map { p -> byPage.getValue(p).sortedBy { it.first }.map { it.second } })
        }

        private fun ref(s: String): WordRef = s.split(':').let { WordRef(it[0].toInt(), it[1].toInt(), it[2].toInt()) }

        /** كلمات الآية في Tanzil بلا البسملة المضمومة إلى أول السورة (عدا الفاتحة والتوبة). */
        fun ayahWords(text: QuranText, ref: AyahRef): List<String> {
            val words = text.ayah(ref).text.split(' ')
            return if (ref.ayah == 1 && ref.surah != 1 && ref.surah != 9) words.drop(BASMALA_WORDS) else words
        }

        /** رموز السطر بالترتيب، من نص Tanzil. */
        fun tokens(text: QuranText, line: Line.Words): List<Token> {
            val out = ArrayList<Token>()
            var s = line.start.surah
            var a = line.start.ayah
            var w = line.start.word
            while (true) {
                val ref = AyahRef(s, a)
                val words = ayahWords(text, ref)
                val last = if (s == line.end.surah && a == line.end.ayah) line.end.word else words.size + 1
                while (w <= last) {
                    out += if (w <= words.size) Token.Word(ref, words[w - 1]) else Token.End(ref)
                    w++
                }
                if (s == line.end.surah && a == line.end.ayah) return out
                if (a < QuranIndex.ayahCount(s)) a++ else { s++; a = 1 }
                w = 1
            }
        }
    }
}
