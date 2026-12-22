package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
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
) {
    /** الأهداف اليومية (كل الأنواع عدا target) تُنجز يومياً؛ target له تقدم حتى الهدف. */
    val isDaily: Boolean get() = type != TYPE_TARGET
    val isSystem: Boolean get() = id.startsWith("system_")
    fun doneOn(date: LocalDate): Boolean = date in completedDays

    companion object {
        const val TYPE_DAILY = "daily"
        const val TYPE_TARGET = "target"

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

/** هدف جديد يكتبه المستخدم. */
data class NewGoal(val title: String, val icon: String, val type: String, val targetAmount: Int, val unit: String) {
    init {
        require(title.isNotBlank())
        require(targetAmount >= 1)
        require(type == Goal.TYPE_DAILY || type == Goal.TYPE_TARGET)
    }
}
