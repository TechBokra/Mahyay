package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/** علامات المستخدم على الآيات مع ملاحظة اختيارية. تُحفظ على الجهاز فقط. */
object AyahMarks {
    fun decode(raw: String?): Map<AyahRef, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val list = runCatching { Json.parseToJsonElement(raw).jsonArray }.getOrNull() ?: return emptyMap()
        val out = LinkedHashMap<AyahRef, String>()
        for (e in list) {
            val o = e as? JsonObject ?: continue
            val s = o["s"]?.jsonPrimitive?.intOrNull ?: continue
            val a = o["a"]?.jsonPrimitive?.intOrNull ?: continue
            if (s !in 1..QuranIndex.surahCount || a !in 1..QuranIndex.ayahCount(s)) continue
            out[AyahRef(s, a)] = o["n"]?.jsonPrimitive?.contentOrNull.orEmpty()
        }
        return out
    }

    fun encode(marks: Map<AyahRef, String>): String = JsonArray(
        marks.entries.sortedBy { it.key }.map {
            JsonObject(mapOf("s" to JsonPrimitive(it.key.surah), "a" to JsonPrimitive(it.key.ayah), "n" to JsonPrimitive(it.value.trim())))
        },
    ).toString()
}
