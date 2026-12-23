package com.mahyay.core.domain.tracking

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * محتوى التتبع من Firestore (قراءة عامة عبر REST، بلا بيانات اعتماد): يحوّل رد REST إلى صيغ الملفات المضمّنة
 * حتى يصل ما يعدّله صاحب المنتج في لوحة إدارة 1.3.1 إلى 2.0 دون تحديث.
 */
object FirestoreRest {
    const val BASE = "https://firestore.googleapis.com/v1/projects/mahyay-445fd/databases/(default)/documents"
    const val NAWAFIL_URL = "$BASE/nawafil_items?pageSize=300"
    const val PRAYERS_URL = "$BASE/appSettings/prayers"

    /** قيمة Firestore المنمّطة ← JSON عادي. */
    fun plain(v: JsonElement): JsonElement {
        val o = v as? JsonObject ?: return JsonNull
        o["mapValue"]?.let { m -> return JsonObject(((m as? JsonObject)?.get("fields") as? JsonObject).orEmpty().mapValues { plain(it.value) }) }
        o["arrayValue"]?.let { a -> return JsonArray(((a as? JsonObject)?.get("values") as? JsonArray).orEmpty().map { plain(it) }) }
        o["integerValue"]?.let { return JsonPrimitive(it.jsonPrimitive.content.toLongOrNull() ?: 0) }
        o["doubleValue"]?.let { return it }
        o["booleanValue"]?.let { return it }
        o["stringValue"]?.let { return it }
        o["timestampValue"]?.let { return it }
        return JsonNull
    }

    private fun fields(doc: JsonObject): JsonObject = JsonObject((doc["fields"] as? JsonObject).orEmpty().mapValues { plain(it.value) })

    /** رد قائمة nawafil_items ← مصفوفة الملف المضمّن (مع id). يُزال الرمز النقطي الدخيل U+F0B7 كما في الملف المضمّن. */
    fun nawafilFromRest(raw: String): String {
        val docs = (kotlinx.serialization.json.Json.parseToJsonElement(raw).jsonObject["documents"] as? JsonArray).orEmpty()
        return buildJsonArray {
            for (d in docs) {
                val doc = d.jsonObject
                val f = fields(doc).toMutableMap()
                f["id"] = JsonPrimitive(doc.getValue("name").jsonPrimitive.content.substringAfterLast('/'))
                (f["prayerTime"] as? JsonPrimitive)?.takeIf { it.isString }?.let { f["prayerTime"] = JsonPrimitive(it.content.replace("\uF0B7", "").trim()) }
                add(JsonObject(f))
            }
        }.toString()
    }

    /**
     * يدمج سنن appSettings/prayers مع الملف المضمّن: يحل البعيد محل المضمّن لكل سنة فقط إن عُدّلت بعد لقطة الملف
     * (updatedAt أو createdAt أحدث من snapshotAt)، فلا تعود نصوص سبقت مراجعة صاحب المنتج. الوسوم المحلية (recommendedOnly) تبقى.
     */
    fun mergeSunan(bundled: String, rawDoc: String): String {
        val b = kotlinx.serialization.json.Json.parseToJsonElement(bundled).jsonObject
        val pt = (fields(kotlinx.serialization.json.Json.parseToJsonElement(rawDoc).jsonObject)["prayerTracking"] as? JsonObject) ?: return bundled
        val remote = ((pt["sunan"] as? JsonObject)?.takeIf { it.isNotEmpty() } ?: pt["sunanQabliyah"] as? JsonObject).orEmpty()
        val local = b["sunan"]?.jsonObject.orEmpty()
        val prayers = (local.keys + remote.keys)
        val sunan = buildJsonObject {
            for (p in prayers) {
                val l = local[p] as? JsonObject
                val r = remote[p] as? JsonObject
                val types = buildJsonObject {
                    for (t in listOf("pre", "post")) {
                        val lt = l?.get(t) as? JsonObject
                        val rt = r?.get(t) as? JsonObject
                        val chosen = when {
                            rt == null -> if (r == null) lt else null
                            lt == null -> rt
                            stamp(rt) > (lt["snapshotAt"] as? JsonPrimitive)?.content.orEmpty() ->
                                JsonObject(rt + listOfNotNull(lt["recommendedOnly"]?.let { "recommendedOnly" to it }))
                            else -> lt
                        } ?: continue
                        put(t, buildJsonObject {
                            chosen["rakats"]?.let { put("rakats", it) }
                            chosen["rewardPoints"]?.let { put("rewardPoints", it) }
                            chosen["description"]?.let { put("description", it) }
                            chosen["recommendedOnly"]?.let { put("recommendedOnly", it) }
                            put("snapshotAt", (chosen["snapshotAt"] as? JsonPrimitive)?.content ?: stamp(chosen))
                        })
                    }
                }
                if (types.isNotEmpty()) put(p, types)
            }
        }
        val fadl = (pt["fadlAlSalah"] as? JsonObject)?.let { fa ->
            JsonObject(fa.mapNotNull { (k, v) -> (v as? JsonObject)?.get("text")?.let { k to it } }.toMap())
        } ?: b["fadl"] ?: JsonObject(emptyMap())
        return buildJsonObject { put("sunan", sunan); put("fadl", fadl) }.toString()
    }

    private fun stamp(o: JsonObject): String =
        ((o["updatedAt"] ?: o["createdAt"]) as? JsonPrimitive)?.content.orEmpty()
}
