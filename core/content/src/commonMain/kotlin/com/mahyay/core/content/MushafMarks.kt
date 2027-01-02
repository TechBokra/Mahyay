package com.mahyay.core.content

/**
 * علامات المصحف فوق النص، منفصلة عنه: الوقف والسجدة ونجمة بداية الربع. من نص Tanzil بعلاماته (`quran-marks.tsv`،
 * tools/quran/build_marks.py)، والنص نفسه لا يتغير. [waqf] على الكلمة، و[sajda] بعدها، والنجمة قبل أول الآية.
 */
class MushafMarks private constructor(
    private val waqf: Map<Triple<Int, Int, Int>, String>,
    private val sajda: Set<Triple<Int, Int, Int>>,
    val rubs: Set<AyahRef>,
) {
    fun waqf(ref: AyahRef, word: Int): String = waqf[Triple(ref.surah, ref.ayah, word)].orEmpty()
    fun isSajda(ref: AyahRef, word: Int): Boolean = Triple(ref.surah, ref.ayah, word) in sajda

    /**
     * علامات مصحف الشمرلي المتاحة: نجومه نجوم Tanzil إلا [SHAMARLY_RUB] بدل [TANZIL_RUB] (كما في المطبوع، وفي بيانات التوزيع).
     * علامات وقفه ليست في البيانات، فلا تُعرض علامات مصحف المدينة على أنها علاماته.
     */
    fun shamarly() = MushafMarks(emptyMap(), sajda, rubs - TANZIL_RUB + SHAMARLY_RUB)

    /** نص الآية للعرض المتصل وعليه علاماته. [text] كما في Tanzil، والبسملة المضمومة أول السورة إن وُجدت. */
    fun decorate(ref: AyahRef, text: String): String {
        val words = text.split(' ')
        val skip = words.size - MadaniLayout.ayahWords(ref, words).size
        val body = words.mapIndexed { i, w -> w + waqf(ref, i + 1 - skip) + if (isSajda(ref, i + 1 - skip)) " $SAJDA" else "" }.joinToString(" ")
        return if (ref in rubs) "$RUB $body" else body
    }

    companion object {
        const val RUB = "\u06DE"
        const val SAJDA = "\u06E9"
        internal val TANZIL_RUB = AyahRef(47, 33)
        internal val SHAMARLY_RUB = AyahRef(47, 34)
        val NONE = MushafMarks(emptyMap(), emptySet(), emptySet())

        fun parse(raw: String): MushafMarks {
            val waqf = HashMap<Triple<Int, Int, Int>, String>()
            val sajda = HashSet<Triple<Int, Int, Int>>()
            val rubs = HashSet<AyahRef>()
            for (row in raw.lineSequence()) {
                if (row.isBlank() || row.startsWith("#")) continue
                val c = row.split('\t')
                val at = Triple(c[0].toInt(), c[1].toInt(), c[2].toInt())
                val signs = c[3]
                if (RUB in signs) { require(at.third == 1); rubs += AyahRef(at.first, at.second) }
                if (SAJDA in signs) sajda += at
                signs.replace(RUB, "").replace(SAJDA, "").takeIf { it.isNotEmpty() }?.let { waqf[at] = it }
            }
            return MushafMarks(waqf, sajda, rubs)
        }
    }
}
