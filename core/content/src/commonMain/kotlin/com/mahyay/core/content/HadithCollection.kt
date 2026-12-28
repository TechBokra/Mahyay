package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * «الأحاديث الواردة في التطبيق»: تجميع للنصوص الموجودة أصلاً في محتوى التطبيق كما هي حرفياً،
 * بلا تأليف ولا تلخيص ولا تعديل. كل عنصر يحمل موضعه ومصدره كما سُجّل في ملفه.
 */
object HadithCollection {
    enum class Origin { PRAYER_FADL, SUNAN, NAWAFIL, OCCASIONS, ADHKAR }

    /** [context] مفتاح الموضع (صلاة أو عنوان نافلة أو مناسبة أو باب ذكر)، [text] النص حرفياً، [source] التخريج إن سُجّل منفصلاً. */
    data class Item(val origin: Origin, val context: String, val text: String, val source: String? = null)

    private val markers = listOf("النبي", "رسول الله", "صلى الله عليه وسلم", "صلَّى اللهُ عليه وسلَّم", "ﷺ")

    /** نص فيه إسناد إلى النبي ﷺ (يُستبعد ما كان آية فقط). */
    fun isHadith(text: String): Boolean = markers.any { it in text }

    fun collect(sunanRaw: String?, nawafilRaw: String?, occasionsRaw: String?, adhkarRaw: String?): List<Item> {
        val out = mutableListOf<Item>()
        val order = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        sunanRaw?.let { Json.parseToJsonElement(it).jsonObject }?.let { root ->
            (root["fadl"] as? JsonObject)?.let { f ->
                order.forEach { p -> f.str(p)?.let { out += Item(Origin.PRAYER_FADL, p, it) } }
            }
            (root["sunan"] as? JsonObject)?.let { s ->
                order.forEach { p ->
                    (s[p] as? JsonObject)?.let { types ->
                        listOf("pre", "post").forEach { t -> (types[t] as? JsonObject)?.str("description")?.let { out += Item(Origin.SUNAN, "$p:$t", it) } }
                    }
                }
            }
        }
        nawafilRaw?.let { Json.parseToJsonElement(it) as? JsonArray }?.forEach { e ->
            val o = e as? JsonObject ?: return@forEach
            val ev = o.str("evidence") ?: return@forEach
            out += Item(Origin.NAWAFIL, o.str("title").orEmpty(), ev)
        }
        occasionsRaw?.let { Json.parseToJsonElement(it) as? JsonArray }?.forEach { e ->
            val o = e as? JsonObject ?: return@forEach
            val ev = o.str("evidence") ?: return@forEach
            out += Item(Origin.OCCASIONS, o.str("name").orEmpty(), ev, o.str("evidenceSource"))
        }
        adhkarRaw?.let { Json.parseToJsonElement(it).jsonObject }?.let { root ->
            val chapters = (root["chapters"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
                .associate { (it["number"] as? JsonPrimitive)?.content to it.str("title").orEmpty() }
            (root["entries"] as? JsonArray).orEmpty().forEach { e ->
                val o = e as? JsonObject ?: return@forEach
                if (o.str("hidden") != null) return@forEach
                val note = o.str("note") ?: return@forEach
                out += Item(Origin.ADHKAR, chapters[(o["chapterNumber"] as? JsonPrimitive)?.content].orEmpty(), note, listOfNotNull(o.str("takhrij"), o.str("grade")).joinToString(" — ").ifBlank { null })
            }
        }
        return out.filter { it.text.isNotBlank() && isHadith(it.text) }.distinctBy { it.origin to it.text.trim() }
    }

    /** بحث بلا تشكيل ولا اختلاف همزات (نفس تطبيع بحث القرآن). */
    fun filter(items: List<Item>, query: String): List<Item> {
        val q = QuranSearch.normalize(query).trim()
        if (q.isEmpty()) return items
        return items.filter { QuranSearch.normalize(it.text + " " + it.context + " " + it.source.orEmpty()).contains(q) }
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
}
