package com.mahyay.core.domain.occasions

import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.domain.tracking.FirestoreRest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * مناسبة من مجموعة occasions (لوحة إدارة 1.3.1): الاسم والوصف واليوم (اختياري) والشهر الهجري.
 * الحقول الإضافية لـ 2.0 اختيارية، و1.3.1 يتجاهلها (تعديله بـ update يحفظها):
 * [evidence] نص الدليل منقولاً حرفياً، و[evidenceSource] مصدره ورقمه، و[remindDaysBefore] للتذكير.
 */
data class Occasion(
    val id: String,
    val name: String,
    val description: String,
    val hijriDay: Int?,
    val hijriMonth: Int,
    val evidence: String? = null,
    val evidenceSource: String? = null,
    val remindDaysBefore: Int? = null,
) {
    /** الحقول كما تُكتب في Firestore (حقول 1.3.1 بالأسماء نفسها). */
    fun fields(): Map<String, Any?> = mapOf(
        "name" to name,
        "description" to description,
        "hijriMonth" to hijriMonth,
        "hijriDay" to hijriDay,
        "evidence" to evidence?.takeIf { it.isNotBlank() },
        "evidenceSource" to evidenceSource?.takeIf { it.isNotBlank() },
        "remindDaysBefore" to remindDaysBefore,
    )
}

/** مناسبة من القائمة المعتمدة لم تُضف بعد، و[likelyDuplicate] إن شابهت مناسبة موجودة بالاسم أو باليوم نفسه. */
data class SeedCandidate(val occasion: Occasion, val likelyDuplicate: Boolean)

/** مناسبة بموعدها القادم. */
data class UpcomingOccasion(val occasion: Occasion, val date: LocalDate, val daysLeft: Int)

object Occasions {
    private val json = Json { ignoreUnknownKeys = true }

    /** صيغة الحفظ المحلي: مصفوفة كائنات بالحقول نفسها ومعها id. */
    fun parse(raw: String): List<Occasion> =
        runCatching { json.parseToJsonElement(raw).jsonArray }.getOrNull().orEmpty().mapNotNull { e -> (e as? JsonObject)?.let(::fromObject) }

    fun encode(list: List<Occasion>): String = buildJsonArray {
        list.forEach { o ->
            add(buildJsonObject {
                put("id", o.id)
                put("name", o.name)
                put("description", o.description)
                o.hijriDay?.let { put("hijriDay", it) }
                put("hijriMonth", o.hijriMonth)
                o.evidence?.let { put("evidence", it) }
                o.evidenceSource?.let { put("evidenceSource", it) }
                o.remindDaysBefore?.let { put("remindDaysBefore", it) }
            })
        }
    }.toString()

    /** رد قائمة REST العامة لمجموعة occasions. */
    fun fromRest(raw: String): List<Occasion> {
        val docs = (json.parseToJsonElement(raw).jsonObject["documents"] as? JsonArray).orEmpty()
        return docs.mapNotNull { d ->
            val doc = d.jsonObject
            val fields = JsonObject((doc["fields"] as? JsonObject).orEmpty().mapValues { FirestoreRest.plain(it.value) })
            val id = doc.getValue("name").jsonPrimitive.content.substringAfterLast('/')
            fromObject(JsonObject(fields + ("id" to JsonPrimitive(id))))
        }
    }

    fun fromObject(o: JsonObject): Occasion? {
        fun str(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
        fun int(k: String) = (o[k] as? JsonPrimitive)?.let { it.intOrNull ?: it.content.toDoubleOrNull()?.toInt() }
        val id = str("id") ?: return null
        val month = int("hijriMonth")?.takeIf { it in 1..12 } ?: return null
        return Occasion(
            id = id,
            name = str("name")?.trim().orEmpty().ifEmpty { return null },
            description = str("description").orEmpty(),
            hijriDay = int("hijriDay")?.takeIf { it in 1..30 },
            hijriMonth = month,
            evidence = str("evidence")?.takeIf { it.isNotBlank() },
            evidenceSource = str("evidenceSource")?.takeIf { it.isNotBlank() },
            remindDaysBefore = int("remindDaysBefore")?.takeIf { it in 0..30 },
        )
    }

    /** أقرب موعد للمناسبة من [from] (شاملاً)، خلال سنة هجرية. مناسبة الشهر كله تبدأ بأول الشهر. */
    fun nextDate(o: Occasion, from: LocalDate, calendar: HijriCalendar, offset: Int): LocalDate? =
        (0..390).asSequence().map { from.plus(it, DateTimeUnit.DAY) }.firstOrNull { d ->
            val h = Hijri.forDate(calendar, d, offset)
            h.month == o.hijriMonth && h.day == (o.hijriDay ?: 1)
        }

    fun upcoming(list: List<Occasion>, from: LocalDate, calendar: HijriCalendar, offset: Int): List<UpcomingOccasion> =
        list.mapNotNull { o -> nextDate(o, from, calendar, offset)?.let { UpcomingOccasion(o, it, from.daysUntil(it)) } }
            .sortedWith(compareBy({ it.daysLeft }, { it.occasion.name }))

    /** مناسبات يوم هجري معيّن (مناسبات الشهر كله تظهر في أول يوم منه). */
    fun on(list: List<Occasion>, month: Int, day: Int): List<Occasion> =
        list.filter { it.hijriMonth == month && (it.hijriDay ?: 1) == day }

    /** الاسم بلا تشكيل ولا تطويل ولا مسافات ولا «ال» التعريف، للمقارنة فقط. */
    fun normalizedName(name: String): String =
        name.filterNot { it in '\u064B'..'\u065F' || it == '\u0670' || it == '\u0640' || it.isWhitespace() || it in "()—-«»" }
            .replace("ال", "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا').replace('ة', 'ه').replace('ى', 'ي')

    /**
     * ما في القائمة المعتمدة [seed] وليس في [existing]: يُستبعد ما يطابق اسمه اسماً موجوداً،
     * ويُعلَّم احتمال التكرار إن احتوى أحد الاسمين الآخر، أو وافق يوماً محدداً موجوداً في الشهر نفسه.
     */
    fun seedCandidates(seed: List<Occasion>, existing: List<Occasion>): List<SeedCandidate> {
        val names = existing.map { normalizedName(it.name) }
        return seed.filter { normalizedName(it.name) !in names }.map { o ->
            val n = normalizedName(o.name)
            val similarName = names.any { it.isNotEmpty() && (it in n || n in it) }
            val sameDay = o.hijriDay != null && existing.any { it.hijriMonth == o.hijriMonth && it.hijriDay == o.hijriDay }
            SeedCandidate(o, similarName || sameDay)
        }
    }
}
