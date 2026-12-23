package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** السنن الرواتب كما في محتوى 1.3.1 (appSettings/prayers): لكل صلاة قبلية و/أو بعدية. */
enum class SunnahType(val key: String) {
    PRE("pre"), POST("post");

    companion object {
        fun of(key: String): SunnahType? = entries.firstOrNull { it.key == key }
    }
}

data class Sunnah(
    val prayerKey: String,
    val type: SunnahType,
    val rakats: Int,
    val rewardPoints: Int,
    val description: String,
    /** سنة مستحبة غير مؤكدة (مثل قبلية العصر): تُعرض بوسم «مستحبة». */
    val recommendedOnly: Boolean = false,
) {
    /** مفتاح التسجيل في dailySunnah والمكافأة، كما في 1.3.1. */
    val entryKey: String get() = "$prayerKey:${type.key}"
    fun rewardId(date: LocalDate): String = "sunnah_${date}_${prayerKey}_${type.key}"
}

class SunanContent private constructor(private val sunan: Map<String, List<Sunnah>>, private val fadl: Map<String, String>) {
    fun forPrayer(prayerKey: String): List<Sunnah> = sunan[prayerKey].orEmpty().sortedBy { it.type.ordinal }
    fun fadl(prayerKey: String): String? = fadl[prayerKey]
    val all: List<Sunnah> get() = sunan.values.flatten()

    companion object {
        /** files/prayers/sunan-1.3.1.json: {"sunan":{صلاة:{pre|post:{rakats,rewardPoints,description}}},"fadl":{صلاة:نص}} */
        fun parse(raw: String): SunanContent {
            val root = Json.parseToJsonElement(raw).jsonObject
            val sunan = root.getValue("sunan").jsonObject.mapValues { (prayer, types) ->
                types.jsonObject.mapNotNull { (t, v) ->
                    val type = SunnahType.of(t) ?: return@mapNotNull null
                    val o = v.jsonObject
                    Sunnah(prayer, type, o.getValue("rakats").jsonPrimitive.int, o.getValue("rewardPoints").jsonPrimitive.int, o.getValue("description").jsonPrimitive.content,
                        (o["recommendedOnly"] as? kotlinx.serialization.json.JsonPrimitive)?.content == "true")
                }
            }
            val fadl = (root["fadl"] as? JsonObject)?.mapValues { it.value.jsonPrimitive.content }.orEmpty()
            return SunanContent(sunan, fadl)
        }
    }
}

/** سنن الضيف على الجهاز: تاريخ ← مفاتيح «صلاة:نوع». تسجيل مرة واحدة يومياً، بلا إلغاء (مثل 1.3.1). */
@Serializable
data class LocalSunnahLog(val days: Map<LocalDate, Set<String>> = emptyMap()) {
    fun done(date: LocalDate): Set<String> = days[date].orEmpty()
    fun with(date: LocalDate, entryKey: String): LocalSunnahLog = copy(days = days + (date to (done(date) + entryKey)))

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun decode(raw: String?): LocalSunnahLog =
            raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: LocalSunnahLog()
        fun encode(log: LocalSunnahLog): String = json.encodeToString(serializer(), log)
    }
}
