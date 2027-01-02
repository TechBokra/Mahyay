package com.mahyay.core.domain.account

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * ما يعرضه 2.0 من مستند users/{uid} الذي كتبته 1.3.1 (القراءة فقط هنا).
 * التواريخ مفاتيح yyyy-MM-dd كما في 1.3.1. أي حقل غائب أو بنوع غير متوقع يُهمل ولا يُسقط الملف.
 */
data class UserProfile(
    val displayName: String?,
    val email: String?,
    val points: Int,
    val streak: Int,
    val maxStreak: Int,
    val quranPagesRead: Int,
    val lastQuranPage: Int,
    val dailyQuran: Map<LocalDate, List<Int>>,
    val dailyPrayers: Map<LocalDate, Map<String, String>>,
    val dailyAzkar: Map<LocalDate, List<String>>,
    /** نقاط كل شهر هجري (المفتاح yyyy-MM) كما في 1.3.1. */
    val monthlyHijriPoints: Map<String, Int> = emptyMap(),
    /** السنن المسجّلة: تاريخ ← «صلاة:نوع» (checked = true فقط). */
    val dailySunnah: Map<LocalDate, Set<String>> = emptyMap(),
    /** معرّفات المكافآت الممنوحة في كل يوم (dailyRewards)، ومنها nawafil_<id>. */
    val dailyRewards: Map<LocalDate, Set<String>> = emptyMap(),
    /** دور المستخدم في 1.3.1: «admin» يفتح لوحة التحكم (القواعد تحمي الكتابة على أي حال). */
    val role: String = "user",
    /** أقسام المزامنة بين أجهزة الشخص (deviceSync): القسم ← محتواه وإصداره. */
    val deviceSync: Map<String, com.mahyay.core.domain.sync.SyncPart> = emptyMap(),
) {
    val isAdmin: Boolean get() = role == "admin"

    companion object {
        fun from(doc: JsonObject): UserProfile {
            val stats = doc["stats"] as? JsonObject ?: JsonObject(emptyMap())
            return UserProfile(
                displayName = doc.text("displayName"),
                role = doc.text("role") ?: "user",
                email = doc.text("email"),
                points = stats.int("points"),
                streak = stats.int("streak"),
                maxStreak = stats.int("maxStreak"),
                quranPagesRead = stats.int("quranPagesRead"),
                lastQuranPage = stats.int("lastQuranPage", 1),
                dailyQuran = doc.byDate("dailyQuran") { v -> (v as? JsonArray)?.mapNotNull { it.asInt() }?.filter { com.mahyay.core.domain.khatma.MushafPages.valid(it) } },
                dailyPrayers = doc.byDate("dailyPrayers") { v ->
                    (v as? JsonObject)?.mapNotNull { (prayer, entry) ->
                        ((entry as? JsonObject)?.text("status"))?.let { prayer to it }
                    }?.toMap()
                },
                dailyAzkar = doc.byDate("dailyAzkar") { v -> (v as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content } },
                dailySunnah = doc.byDate("dailySunnah") { v ->
                    (v as? JsonObject)?.flatMap { (prayer, types) ->
                        (types as? JsonObject)?.mapNotNull { (t, e) ->
                            val checked = ((e as? JsonObject)?.get("checked") as? JsonPrimitive)?.content == "true"
                            if (checked) "$prayer:$t" else null
                        }.orEmpty()
                    }?.toSet()
                },
                dailyRewards = doc.byDate("dailyRewards") { v -> (v as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }?.toSet() },
                deviceSync = (doc["deviceSync"] as? JsonObject)?.mapNotNull { (k, v) ->
                    val o = v as? JsonObject ?: return@mapNotNull null
                    val data = (o["data"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
                    val at = (o["at"] as? JsonPrimitive)?.let { it.longOrNull ?: it.content.toDoubleOrNull()?.toLong() } ?: return@mapNotNull null
                    k to com.mahyay.core.domain.sync.SyncPart(data, at)
                }?.toMap().orEmpty(),
                monthlyHijriPoints = (doc["monthlyHijriPoints"] as? JsonObject)?.mapNotNull { (k, v) -> v.asInt()?.let { k to it } }?.toMap().orEmpty(),
            )
        }

        private fun JsonObject.text(key: String): String? =
            (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

        private fun JsonElement.asInt(): Int? = (this as? JsonPrimitive)?.let { it.intOrNull ?: it.longOrNull?.toInt() ?: it.content.toDoubleOrNull()?.toInt() }

        private fun JsonObject.int(key: String, default: Int = 0): Int = this[key]?.asInt() ?: default

        private fun <T> JsonObject.byDate(key: String, value: (JsonElement) -> T?): Map<LocalDate, T> {
            val obj = this[key] as? JsonObject ?: return emptyMap()
            return obj.mapNotNull { (k, v) ->
                val date = runCatching { LocalDate.parse(k) }.getOrNull() ?: return@mapNotNull null
                value(v)?.let { date to it }
            }.toMap()
        }
    }
}

/** مستخدم مسجّل الدخول. */
/** [passwordSignIn]: الحساب له كلمة مرور (دخول بالبريد)، فيمكن تغييرها من التطبيق. حساب Google وحده لا يملكها. */
data class AccountUser(val uid: String, val email: String?, val displayName: String?, val passwordSignIn: Boolean = false)

/** نتيجة عملية حساب. الرسالة تُختار في الواجهة من [error]. */
sealed interface AccountResult {
    data object Ok : AccountResult
    data class Failed(val error: AccountError) : AccountResult
}

enum class AccountError { INVALID_CREDENTIALS, EMAIL_IN_USE, WEAK_PASSWORD, INVALID_EMAIL, NETWORK, CANCELLED, UNAVAILABLE, OTHER }
