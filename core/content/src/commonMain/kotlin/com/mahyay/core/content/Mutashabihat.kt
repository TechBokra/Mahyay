package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * المتشابهات اللفظية للحفظ («Mutashabihat ul Quran» من QUL/Tarteel، CC BY 4.0): عبارة تتكرر في أكثر من آية.
 * المواضع بترقيم كلمات Tanzil (tools/quran/import_qul.py). النص المعروض يُؤخذ من Tanzil بهذه المواضع.
 */
class Mutashabihat private constructor(private val byAyah: Map<AyahRef, List<Phrase>>) {
    /** [occurrences]: كل آية تتكرر فيها العبارة ومدى الكلمات فيها. [source] موضع العبارة الأصل. */
    data class Phrase(val id: Int, val source: AyahRef, val range: IntRange, val occurrences: Map<AyahRef, List<IntRange>>)

    val ayahCount: Int get() = byAyah.size

    fun of(ref: AyahRef): List<Phrase> = byAyah[ref].orEmpty()

    companion object {
        const val SOURCE_ID = "qul-mutashabihat"

        fun parse(raw: String): Mutashabihat {
            val map = HashMap<AyahRef, MutableList<Phrase>>()
            Json.parseToJsonElement(raw).jsonArray.forEach { el ->
                val o = el.jsonObject
                val occ = o.getValue("ayahs").jsonObject.map { (k, v) ->
                    key(k) to v.jsonArray.map { r -> r.jsonArray.let { it[0].jsonPrimitive.int..it[1].jsonPrimitive.int } }
                }.toMap()
                val r = o.getValue("range").jsonArray
                val phrase = Phrase(o.getValue("id").jsonPrimitive.int, key(o.getValue("source").jsonPrimitive.content), r[0].jsonPrimitive.int..r[1].jsonPrimitive.int, occ)
                occ.keys.forEach { map.getOrPut(it) { mutableListOf() } += phrase }
            }
            return Mutashabihat(map)
        }

        internal fun key(s: String): AyahRef = s.split(':').let { AyahRef(it[0].toInt(), it[1].toInt()) }

        /** كلمات المدى من نص Tanzil للآية (1..n). */
        fun words(text: QuranText, ref: AyahRef, range: IntRange): String =
            text.ayah(ref).text.split(' ').slice((range.first - 1)..(range.last - 1)).joinToString(" ")
    }
}

/** آيات متشابهة في جملتها («Similar Ayah» من QUL/Tarteel، CC BY 4.0)، مرتبة بدرجة التشابه. */
class SimilarAyah private constructor(private val byAyah: Map<AyahRef, List<Match>>) {
    data class Match(val ref: AyahRef, val score: Int, val coverage: Int, val words: List<IntRange>)

    fun of(ref: AyahRef): List<Match> = byAyah[ref].orEmpty()

    companion object {
        const val SOURCE_ID = "qul-similar-ayah"

        fun parse(raw: String): SimilarAyah {
            val map = Json.parseToJsonElement(raw).jsonObject.map { (k, v) ->
                Mutashabihat.key(k) to v.jsonArray.map { m ->
                    val o = m.jsonObject
                    Match(
                        Mutashabihat.key(o.getValue("key").jsonPrimitive.content),
                        o.getValue("score").jsonPrimitive.int,
                        o.getValue("coverage").jsonPrimitive.int,
                        o.getValue("words").jsonArray.map { r -> r.jsonArray.let { it[0].jsonPrimitive.int..it[1].jsonPrimitive.int } },
                    )
                }.sortedByDescending { it.score }
            }.toMap()
            return SimilarAyah(map)
        }
    }
}
