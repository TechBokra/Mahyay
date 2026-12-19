package com.mahyay.core.content

import com.mahyay.core.model.SourcedText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * بيانات السورة كما وردت في جدولي surah_stats وsurah_content (عمود surahGoals) لمركز تفسير
 * (tafsir-mcp-data عند dbbfa77، CC BY 4.0). كل النصوص تُعرض كما هي دون صياغة منّا.
 */
data class SurahFacts(
    val surah: Int,
    /** ترتيب النزول كما في المصدر. */
    val revelationOrder: Int,
    /** «مكية» أو «مدنية» كما في المصدر. */
    val type: String,
    /** قسمها: الطوال، المئين، المثاني، المفصل… */
    val section: String,
    /** «لا» أو «نعم، الآية …» كما في المصدر. */
    val sujud: String,
    val ayahCount: Int,
    val wordCount: Int,
    val letterCount: Int,
    /** نوع افتتاحها: ثناء، حروف مقطعة، قسم… */
    val opening: String,
    /** مقصد السورة بنصه. */
    val goal: SourcedText,
)

class SurahInfo private constructor(private val entries: List<SurahFacts>) {
    val size: Int get() = entries.size

    fun of(surah: Int): SurahFacts = entries[surah - 1]

    companion object {
        const val SOURCE_ID = "tafsircenter-surah-info"

        fun parse(raw: String): SurahInfo {
            val list = raw.lineSequence().filter { it.isNotBlank() }.map { line ->
                val o = Json.parseToJsonElement(line).jsonObject
                fun int(k: String) = o.getValue(k).jsonPrimitive.int
                fun str(k: String) = o.getValue(k).jsonPrimitive.content.also { require(it.isNotBlank()) { "حقل فارغ $k" } }
                val s = int("s")
                SurahFacts(
                    surah = s,
                    revelationOrder = int("nuzul"),
                    type = str("type"),
                    section = str("class"),
                    sujud = str("sujud"),
                    ayahCount = int("ayahs"),
                    wordCount = int("words"),
                    letterCount = int("letters"),
                    opening = str("begin"),
                    goal = SourcedText(text = str("goal"), sourceId = SOURCE_ID, reference = "surah:$s"),
                )
            }.toList()
            require(list.map { it.surah } == (1..list.size).toList()) { "ترتيب السور غير متصل" }
            return SurahInfo(list)
        }
    }
}
