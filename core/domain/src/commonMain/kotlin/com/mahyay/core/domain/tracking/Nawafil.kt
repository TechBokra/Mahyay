package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** أقسام النوافل في 1.3.1 (حقل type في nawafil_items). */
enum class NawafilType(val key: String) {
    PRAYER("prayer"), FASTING("fasting"), SADAQAH("sadaqah"), ZIKR("zikr");

    companion object {
        fun of(key: String): NawafilType? = entries.firstOrNull { it.key == key }
    }
}

/** عنصر من nawafil_items كما في 1.3.1. المعرّف هو معرّف المستند، وعليه تُبنى المكافأة. */
data class NawafilItem(
    val id: String,
    val type: NawafilType,
    val subType: String,
    val title: String,
    val evidence: String,
    val points: Int,
    val isActive: Boolean,
    val order: Int,
    val prayerTime: String? = null,
    val minimumCount: Int? = null,
    val preferredCount: Int? = null,
    val rakaaCount: Int? = null,
    val timeDescription: String? = null,
    val descriptionText: String? = null,
    val exampleText: String? = null,
    val repetitionCount: Int? = null,
) {
    /** معرّف المكافأة في dailyRewards كما في 1.3.1. */
    val rewardId: String get() = "nawafil_$id"

    internal val completeness: Int
        get() = listOf(evidence.isNotEmpty(), prayerTime != null, minimumCount != null, preferredCount != null, rakaaCount != null,
            timeDescription != null, descriptionText != null, exampleText != null, repetitionCount != null).count { it }
}

class NawafilContent(val items: List<NawafilItem>) {
    /**
     * مثل getNawafilByType في 1.3.1: مستند واحد لكل subType (الأكمل)، ثم المفعّل فقط، ثم الترتيب.
     * العناصر بلا subType تُميَّز بمعرّفها فلا تُدمج.
     */
    fun byType(type: NawafilType, activeOnly: Boolean = true): List<NawafilItem> {
        val seen = LinkedHashMap<String, NawafilItem>()
        for (item in items.filter { it.type == type }) {
            val key = item.subType.ifEmpty { item.id }
            val existing = seen[key]
            if (existing == null || item.completeness > existing.completeness) seen[key] = item
        }
        return seen.values.filter { !activeOnly || it.isActive }.sortedBy { it.order }
    }

    fun byRewardId(rewardId: String): NawafilItem? = items.firstOrNull { it.rewardId == rewardId }

    companion object {
        fun parse(raw: String): NawafilContent = NawafilContent(
            Json.parseToJsonElement(raw).jsonArray.mapNotNull { e ->
                val o = e.jsonObject
                val type = NawafilType.of(o.str("type") ?: "prayer") ?: return@mapNotNull null
                NawafilItem(
                    id = o.str("id") ?: return@mapNotNull null,
                    type = type,
                    subType = o.str("subType").orEmpty(),
                    title = o.str("title").orEmpty(),
                    evidence = o.str("evidence").orEmpty(),
                    points = o.int("points") ?: 0,
                    isActive = (o["isActive"] as? JsonPrimitive)?.booleanOrNull ?: true,
                    order = o.int("order") ?: 0,
                    prayerTime = o.str("prayerTime"),
                    minimumCount = o.int("minimumCount"),
                    preferredCount = o.int("preferredCount"),
                    rakaaCount = o.int("rakaaCount"),
                    timeDescription = o.str("timeDescription"),
                    descriptionText = o.str("descriptionText"),
                    exampleText = o.str("exampleText"),
                    repetitionCount = o.int("repetitionCount"),
                )
            },
        )

        private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
        private fun JsonObject.int(k: String) = (this[k] as? JsonPrimitive)?.intOrNull
    }
}

/** نوافل الضيف على الجهاز: تاريخ ← معرّفات المكافأة (nawafil_<id>)، مرة يومياً كما في 1.3.1. */
@Serializable
data class LocalNawafilLog(val days: Map<LocalDate, Set<String>> = emptyMap()) {
    fun done(date: LocalDate): Set<String> = days[date].orEmpty()
    fun with(date: LocalDate, rewardId: String): LocalNawafilLog = copy(days = days + (date to (done(date) + rewardId)))
    fun without(date: LocalDate, rewardIds: Set<String>): LocalNawafilLog = copy(days = days + (date to (done(date) - rewardIds)))

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun decode(raw: String?): LocalNawafilLog =
            raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: LocalNawafilLog()
        fun encode(log: LocalNawafilLog): String = json.encodeToString(serializer(), log)
    }
}
