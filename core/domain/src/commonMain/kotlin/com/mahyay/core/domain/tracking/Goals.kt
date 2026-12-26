package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.time.Instant

/**
 * هدف من users/{uid}/goals/{id} في 1.3.1. الأنواع: daily وtarget وprayer_goal وquran_reading وduha_prayer وwitr_prayer.
 * الأيام المنجزة completedDays طوابع زمنية لمنتصف ليل اليوم بتوقيت الجهاز.
 */
data class Goal(
    val id: String,
    val title: String,
    val icon: String,
    val type: String,
    val targetAmount: Int,
    val unit: String,
    val currentProgress: Int,
    val completedDays: Set<LocalDate>,
    val status: String,
    val isHidden: Boolean,
    val createdAt: Instant?,
    /** حقول 2.0 (تتجاهلها 1.3.1 وتعرض الهدف يومياً): الدورة day/week/month، وعدد المرات فيها، وربط تلقائي، ونهاية المدة. */
    val period: String = PERIOD_DAY,
    val timesPerPeriod: Int = 1,
    val link: String? = null,
    val endDate: LocalDate? = null,
) {
    /** هدف القراءة اليومي من أهداف النظام مربوط بـ«ورد القراءة» وإن لم يُكتب له ربط. */
    val effectiveLink: String? get() = link ?: if (type == "quran_reading") LINK_KHATMA else null

    /** قسم النافلة (subType) الذي يقابله هدف النظام: الضحى والوتر مرتبطان بنافلتيهما وإن لم يُكتب ربط. */
    private val systemNafilah: String? get() = when (type) {
        "duha_prayer" -> "صلاة الضحى"
        "witr_prayer" -> "صلاة الوتر"
        else -> null
    }
    val linkedToQuran: Boolean get() = effectiveLink == LINK_KHATMA
    val linkedToNawafil: Boolean get() = if (link != null) link.startsWith(LINK_NAWAFIL_PREFIX) else systemNafilah != null

    fun linksTo(item: NawafilItem): Boolean =
        if (link != null) link == LINK_NAWAFIL_PREFIX + item.id else systemNafilah != null && systemNafilah == item.subType

    /**
     * صفحات اليوم التي يكتمل بها هدف القراءة. الهدف المكتوب بالصفحات يكتمل بعددها، أو بإتمام ورد الخطة إن كان أقل؛
     * وغيره يكتمل بورد الخطة، فإن لم توجد خطة فبكمية الهدف. [wirdPages]: ورد اليوم في الخطة، أو null بلا خطة.
     */
    fun quranPagesNeeded(wirdPages: Int?): Int {
        val wird = wirdPages?.takeIf { it > 0 }
        return if ("صفح" in unit) minOf(targetAmount, wird ?: targetAmount) else wird ?: targetAmount
    }

    /** أيام الدورة الحالية التي فيها [today]: يوم، أو أسبوع يبدأ السبت، أو شهر ميلادي. */
    fun periodRange(today: LocalDate): ClosedRange<LocalDate> = when (period) {
        PERIOD_WEEK -> {
            val back = (today.dayOfWeek.ordinal - kotlinx.datetime.DayOfWeek.SATURDAY.ordinal + 7) % 7
            val start = today.minus(back, kotlinx.datetime.DateTimeUnit.DAY)
            start..start.plus(6, kotlinx.datetime.DateTimeUnit.DAY)
        }
        PERIOD_MONTH -> {
            val start = LocalDate(today.year, today.month, 1)
            start..start.plus(1, kotlinx.datetime.DateTimeUnit.MONTH).minus(1, kotlinx.datetime.DateTimeUnit.DAY)
        }
        else -> today..today
    }

    fun doneInPeriod(today: LocalDate): Int = periodRange(today).let { r -> completedDays.count { it in r } }

    /** اكتمل هدف هذه الدورة (اليومي: أُنجز اليوم). */
    fun periodComplete(today: LocalDate): Boolean = if (period == PERIOD_DAY) doneOn(today) else doneInPeriod(today) >= timesPerPeriod

    fun expired(today: LocalDate): Boolean = endDate != null && today > endDate

    /** الأهداف اليومية (كل الأنواع عدا target) تُنجز يومياً؛ target له تقدم حتى الهدف. */
    val isDaily: Boolean get() = type != TYPE_TARGET
    val isSystem: Boolean get() = id.startsWith("system_")
    fun doneOn(date: LocalDate): Boolean = date in completedDays

    companion object {
        const val TYPE_DAILY = "daily"
        const val TYPE_TARGET = "target"
        const val PERIOD_DAY = "day"
        const val PERIOD_WEEK = "week"
        const val PERIOD_MONTH = "month"
        const val LINK_KHATMA = "khatma"
        const val LINK_NAWAFIL_PREFIX = "nawafil:"

        /** [zone] لتحويل طوابع completedDays إلى أيام. */
        fun from(id: String, doc: JsonObject, zone: TimeZone): Goal {
            fun text(k: String, d: String) = (doc[k] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: d
            fun int(k: String, d: Int) = (doc[k] as? JsonPrimitive)?.let { it.intOrNull ?: it.content.toDoubleOrNull()?.toInt() } ?: d
            fun instant(e: kotlinx.serialization.json.JsonElement?) =
                (e as? JsonPrimitive)?.takeIf { it.isString }?.content?.let { runCatching { Instant.parse(it) }.getOrNull() }
            return Goal(
                id = id,
                title = text("title", ""),
                icon = text("icon", "🎯"),
                type = text("type", TYPE_DAILY),
                targetAmount = int("targetAmount", 1),
                unit = text("unit", ""),
                currentProgress = int("currentProgress", 0),
                completedDays = (doc["completedDays"] as? JsonArray)?.mapNotNull { instant(it)?.toLocalDateTime(zone)?.date }?.toSet().orEmpty(),
                status = text("status", "active"),
                isHidden = (doc["isHidden"] as? JsonPrimitive)?.booleanOrNull ?: false,
                createdAt = instant(doc["createdAt"]),
                period = text("period", PERIOD_DAY).takeIf { it in setOf(PERIOD_DAY, PERIOD_WEEK, PERIOD_MONTH) } ?: PERIOD_DAY,
                timesPerPeriod = int("timesPerPeriod", 1).coerceAtLeast(1),
                link = text("link", "").ifBlank { null },
                endDate = instant(doc["endDate"])?.toLocalDateTime(zone)?.date,
            )
        }

        /** الأهداف التي تنشئها 1.3.1 لكل مستخدم إن غابت (EnsureSystemGoalsUseCase). */
        val SYSTEM = listOf(
            SystemGoal("system_quran_reading_daily", "هدف قراءة القرآن اليومي", "📖", "quran_reading", 10, "صفحة"),
            SystemGoal("system_duha_prayer", "هدف الضحى", "☀️", "duha_prayer", 4, "ركعة"),
            SystemGoal("system_witr_prayer", "هدف الوتر", "🌙", "witr_prayer", 3, "ركعة"),
        )
    }
}

data class SystemGoal(val id: String, val title: String, val icon: String, val type: String, val targetAmount: Int, val unit: String)

/** هدف جديد يكتبه المستخدم. [period] و[timesPerPeriod] و[link] و[endDate] من حقول 2.0. */
data class NewGoal(
    val title: String,
    val icon: String,
    val type: String,
    val targetAmount: Int,
    val unit: String,
    val period: String = Goal.PERIOD_DAY,
    val timesPerPeriod: Int = 1,
    val link: String? = null,
    val endDate: LocalDate? = null,
) {
    init {
        require(title.isNotBlank())
        require(targetAmount >= 1)
        require(timesPerPeriod >= 1)
        require(type == Goal.TYPE_DAILY || type == Goal.TYPE_TARGET)
        require(period in setOf(Goal.PERIOD_DAY, Goal.PERIOD_WEEK, Goal.PERIOD_MONTH))
    }
}
