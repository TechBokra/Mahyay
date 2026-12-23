package com.mahyay.core.content

import com.mahyay.core.model.SourcedText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * «المختصر في التفسير» لمركز تفسير للدراسات القرآنية (CC BY 4.0)، العمود العربي من حزمة
 * tafsir-mcp-data عند dbbfa77. سطر JSON لكل آية: {"s":سورة,"a":آية,"t":نص}. يُعرض النص كما هو.
 */
class QuranTafsir private constructor(private val entries: Map<AyahRef, String>, val sourceId: String) {
    val size: Int get() = entries.size

    /** null = لا تعليق في هذا التفسير على الآية (الوجيز لا يعلّق على كل آية). */
    fun ofOrNull(ref: AyahRef): SourcedText? = entries[ref]?.let { SourcedText(text = it, sourceId = sourceId, reference = "${ref.surah}:${ref.ayah}") }

    fun of(ref: AyahRef): SourcedText = SourcedText(
        text = entries.getValue(ref),
        sourceId = sourceId,
        reference = "${ref.surah}:${ref.ayah}",
    )

    companion object {
        const val SOURCE_ID = "tafsircenter-mukhtasar"
        const val ATTRIBUTION = "Tafsir Center for Quranic Studies (https://tafsir.net)"
        /** «الوجيز في تفسير الكتاب العزيز» للواحدي (ت 468هـ)، ملكية عامة، من QUL. */
        const val WAJIZ_SOURCE_ID = "qul-wajiz-wahidi"

        fun parse(raw: String, sourceId: String = SOURCE_ID): QuranTafsir {
            val map = HashMap<AyahRef, String>(6300)
            raw.lineSequence().filter { it.isNotBlank() }.forEach { line ->
                val o = Json.parseToJsonElement(line).jsonObject
                val ref = AyahRef(o.getValue("s").jsonPrimitive.int, o.getValue("a").jsonPrimitive.int)
                val text = o.getValue("t").jsonPrimitive.content
                require(text.isNotBlank()) { "تفسير فارغ $ref" }
                require(map.put(ref, text) == null) { "مكرر $ref" }
            }
            return QuranTafsir(map, sourceId)
        }
    }
}
