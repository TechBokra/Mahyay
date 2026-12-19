package com.mahyay.core.content

import com.mahyay.core.model.SourcedText

/**
 * نص المصحف العثماني من Tanzil (الإصدار 1.1) بصيغة «سورة|آية|نص».
 * يُنقل حرفياً: لا تعديل على الحروف أو العلامات (شرط ترخيص Tanzil). إشعار الحقوق في آخر الملف
 * يُحفظ كما هو ويُعرض في صفحة المصادر.
 */
class QuranText private constructor(
    private val verses: Map<AyahRef, String>,
    val notice: String,
) {
    val size: Int get() = verses.size

    fun ayah(ref: AyahRef): SourcedText = SourcedText(
        text = verses.getValue(ref),
        sourceId = SOURCE_ID,
        reference = "${ref.surah}:${ref.ayah}",
    )

    fun page(page: Int): List<Pair<AyahRef, String>> {
        val range = QuranIndex.pageRange(page)
        return verses.entries.filter { it.key >= range.first && it.key <= range.last }
            .sortedBy { it.key }.map { it.key to it.value }
    }

    companion object {
        const val SOURCE_ID = "tanzil"
        const val VERSION = "Uthmani 1.1"

        fun parse(raw: String): QuranText {
            val verses = LinkedHashMap<AyahRef, String>(6300)
            val notice = StringBuilder()
            for (line in raw.lineSequence()) {
                if (line.isEmpty()) continue
                if (line.startsWith("#")) { notice.appendLine(line); continue }
                val first = line.indexOf('|')
                val second = line.indexOf('|', first + 1)
                require(first > 0 && second > first) { "سطر غير صالح: ${line.take(20)}" }
                val ref = AyahRef(line.substring(0, first).toInt(), line.substring(first + 1, second).toInt())
                require(verses.put(ref, line.substring(second + 1)) == null) { "آية مكررة $ref" }
            }
            return QuranText(verses, notice.toString().trimEnd())
        }
    }
}
