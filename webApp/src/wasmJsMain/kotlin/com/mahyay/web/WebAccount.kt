package com.mahyay.web

import com.mahyay.core.domain.account.AccountError
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.account.AccountUser
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.occasions.Occasion
import com.mahyay.core.domain.tracking.ActivityDays
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.NawafilItem
import com.mahyay.core.domain.tracking.NewGoal
import com.mahyay.core.domain.tracking.Points
import com.mahyay.core.domain.tracking.PrayerRecord
import com.mahyay.core.domain.tracking.Streak
import com.mahyay.core.domain.tracking.Sunnah
import com.mahyay.shared.ui.AccountService
import com.mahyay.shared.ui.ErrorReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Clock

/**
 * الحساب في الويب: نفس مستند users/{uid} ونفس قواعد الكتابة في FirebaseAccount (أندرويد)، عبر جسر account.js.
 * أي تغيير في شكل البيانات هناك يُعكس هنا.
 */
class WebAccount(private val zone: () -> TimeZone) : AccountService {
    private val state = MutableStateFlow<AccountUser?>(null)
    override val available: Boolean = accountConfigured()
    override val googleAvailable: Boolean get() = available && accountGoogleAllowed()
    override val user: StateFlow<AccountUser?> get() = state

    // أثناء الدخول لا يُعلن المستخدم حتى يكتمل مستنده، وإلا بدأت المزامنة على مستند غير موجود.
    private var entering = false
    private var latest: AccountUser? = null

    init {
        if (available) accountWatch { latest = parseUser(it); if (!entering) state.value = latest }
    }

    private suspend fun enter(name: String? = null, block: suspend () -> JsonElement): AccountResult {
        entering = true
        val r = guarded { signedIn(block(), name) }
        entering = false
        if (r !is AccountResult.Ok) state.value = latest
        return r
    }

    private class RemoteError(val code: String) : Exception(code)

    private fun parseUser(raw: String): AccountUser? = (Json.parseToJsonElement(raw) as? JsonObject)?.let {
        AccountUser(it.text("uid") ?: return null, it.text("email"), it.text("name"), (it["password"] as? JsonPrimitive)?.contentOrNull == "true")
    }

    private suspend fun call(op: String, args: Map<String, Any?> = emptyMap()): JsonElement = suspendCancellableCoroutine { cont ->
        accountCall(op, json(args).toString(),
            onOk = { if (cont.isActive) cont.resume(Json.parseToJsonElement(it)) },
            onFail = { if (cont.isActive) cont.resumeWithException(RemoteError(it)) })
    }

    private fun uid(): String = state.value?.uid ?: throw RemoteError("signed-out")
    private fun me() = "users/${uid()}"
    private suspend fun fresh(): JsonObject = call("get", mapOf("path" to me(), "server" to true)) as? JsonObject ?: JsonObject(emptyMap())
    private suspend fun update(path: String, data: Map<String, Any?>) { call("update", mapOf("path" to path, "data" to data)) }
    private suspend fun merge(path: String, data: Map<String, Any?>) { call("merge", mapOf("path" to path, "data" to data)) }
    private suspend fun add(path: String, data: Map<String, Any?>) { call("add", mapOf("path" to path, "data" to data)) }
    private fun today(): LocalDate = Clock.System.now().toLocalDateTime(zone()).date
    private fun midnight(d: LocalDate) = time(d.atStartOfDayIn(zone()).toString())

    // ── الدخول ──

    override suspend fun signIn(email: String, password: String) = enter { call("signIn", mapOf("email" to email, "password" to password)) }

    override suspend fun signUp(name: String, email: String, password: String) =
        enter(name) { call("signUp", mapOf("name" to name, "email" to email, "password" to password)) }

    override suspend fun signInWithGoogle() = enter { call("google") }
    override suspend fun resetPassword(email: String) = guarded { call("reset", mapOf("email" to email)) }
    override suspend fun signOut() { runCatching { call("signOut") } }
    override suspend fun changePassword(current: String, new: String) = guarded { call("changePassword", mapOf("current" to current, "next" to new)) }

    override suspend fun updateDisplayName(name: String) = guarded {
        val u = parseUser(call("rename", mapOf("name" to name)).toString())
        merge(me(), mapOf("displayName" to name, "updatedAt" to NOW))
        state.value = u
    }

    override suspend fun requestDeletion() = guarded {
        val u = state.value ?: throw RemoteError("signed-out")
        add("account_deletion_requests", mapOf(
            "userId" to u.uid, "email" to u.email, "userName" to u.displayName, "status" to "pending", "source" to "mahyay-2.0-web", "createdAt" to NOW,
        ))
    }

    /** كـ ensureUserDoc في أندرويد: المستند يُنشأ بحقول 1.3.1 إن غاب، ولا يُكتب role. */
    private suspend fun signedIn(raw: JsonElement, name: String? = null) {
        val u = parseUser(raw.toString()) ?: throw RemoteError("signed-out")
        val path = "users/${u.uid}"
        val doc = call("get", mapOf("path" to path, "server" to true)) as? JsonObject
        val base = mutableMapOf<String, Any?>("email" to u.email, "updatedAt" to NOW)
        (name ?: u.displayName)?.takeIf { it.isNotBlank() }?.let { base["displayName"] = it }
        if (doc?.get("stats") !is JsonObject) {
            base["stats"] = mapOf(
                "points" to 0, "streak" to 0, "maxStreak" to 0, "quranPagesRead" to 0,
                "lastQuranPage" to 1, "nextReadingStartPage" to 1, "lastMemorizedPage" to 0,
                "nextMemorizationStartPage" to 1, "isMemorizationGoalEnabled" to true,
                "lastActivityDate" to NOW, "level" to 1,
                "dailyWirdTarget" to 10, "weeklyMemorizationTarget" to 7, "lastKnownHijriMonthKey" to null,
            )
            val t = today()
            base["weeklyPrayers"] = (6 downTo 0).associate { t.minus(it, DateTimeUnit.DAY).toString() to mapOf("completed" to 0, "total" to 5) }
            base["dailyProgress"] = emptyMap<String, Any>()
            base["monthlyHijriPoints"] = emptyMap<String, Any>()
            base["createdAt"] = NOW
        }
        merge(path, base)
        // بعد اكتمال المستند: من هنا تبدأ مزامنة ما سجّله الضيف.
        state.value = u.copy(displayName = name ?: u.displayName)
    }

    // ── سجل العبادات ──

    override suspend fun loadProfile(): UserProfile? = quiet { UserProfile.from(call("get", mapOf("path" to me())) as? JsonObject ?: JsonObject(emptyMap())) }

    override suspend fun recordPrayer(record: PrayerRecord, hijriMonthKey: String) = guarded {
        val date = record.date.toString()
        merge(me(), mapOf(
            "dailyPrayers" to mapOf(date to mapOf(record.key to mapOf("status" to record.status.key, "timestamp" to NOW))),
            "weeklyPrayers" to mapOf(date to mapOf("completed" to record.completedToday, "total" to 5)),
        ))
        if (record.pointsToAdd > 0) {
            update(me(), points(record.pointsToAdd, hijriMonthKey))
            updateStreak()
        }
    }

    override suspend fun recordQuranPages(date: LocalDate, pages: List<Int>, hijriMonthKey: String) = guarded {
        val key = date.toString()
        val existing = fresh().dayList("dailyQuran", key).mapNotNull { (it as? JsonPrimitive)?.intOrNull }.toSet()
        val new = pages.filter { com.mahyay.core.domain.khatma.MushafPages.valid(it) && it !in existing }.distinct()
        if (new.isEmpty()) return@guarded
        update(me(), points(Points.QURAN_PAGE * new.size, hijriMonthKey) + mapOf(
            "dailyQuran.$key" to union(new),
            "dailyRewards.$key" to union(new.map { "quran_page_$it" }),
            "stats.quranPagesRead" to inc(new.size),
            "stats.lastActivityDate" to NOW,
        ) + new.lastOrNull { it <= com.mahyay.core.domain.khatma.MushafPages.MADANI }?.let { mapOf("stats.lastQuranPage" to it) }.orEmpty() + new.associate { "dailyRewardPoints.$key.quran_page_$it" to Points.QURAN_PAGE })
        updateStreak()
    }

    override suspend fun recordAdhkar(date: LocalDate, completionId: String, hijriMonthKey: String) = guarded {
        val key = date.toString()
        val doc = fresh()
        if (completionId in doc.dayTexts("dailyAzkar", key)) return@guarded
        val reward = "azkar_$completionId"
        val first = reward !in doc.dayTexts("dailyRewards", key)
        update(me(), mapOf("dailyAzkar.$key" to union(listOf(completionId)), "stats.lastActivityDate" to NOW) +
            if (first) reward(key, reward, Points.DHIKR, hijriMonthKey) else emptyMap())
        updateStreak()
    }

    override suspend fun recordSunnah(date: LocalDate, sunnah: Sunnah, hijriMonthKey: String) = guarded {
        val key = date.toString()
        merge(me(), mapOf("dailySunnah" to mapOf(key to mapOf(sunnah.prayerKey to mapOf(sunnah.type.key to mapOf(
            "checked" to true, "type" to sunnah.type.key, "rakats" to sunnah.rakats,
            "rewardPoints" to sunnah.rewardPoints, "description" to sunnah.description, "timestamp" to NOW,
        ))))))
        val id = sunnah.rewardId(date)
        if (sunnah.rewardPoints <= 0 || id in fresh().dayTexts("dailyRewards", key)) return@guarded
        update(me(), reward(key, id, sunnah.rewardPoints, hijriMonthKey) + mapOf("stats.lastActivityDate" to NOW))
        updateStreak()
    }

    override suspend fun recordNawafil(date: LocalDate, item: NawafilItem, hijriMonthKey: String) = guarded {
        val key = date.toString()
        if (item.points <= 0 || item.rewardId in fresh().dayTexts("dailyRewards", key)) return@guarded
        update(me(), reward(key, item.rewardId, item.points, hijriMonthKey))
        updateStreak()
    }

    override suspend fun undoNawafil(date: LocalDate, rewardIds: Set<String>, hijriMonthKey: String) = guarded {
        val key = date.toString()
        val doc = fresh()
        val granted = doc.dayTexts("dailyRewards", key).filter { it in rewardIds }.distinct()
        if (granted.isEmpty()) return@guarded
        val given = (doc["dailyRewardPoints"] as? JsonObject)?.get(key) as? JsonObject
        val total = granted.sumOf { (given?.get(it) as? JsonPrimitive)?.intOrNull ?: 0 }
        update(me(), mapOf(
            "stats.points" to inc(-total),
            "monthlyHijriPoints.$hijriMonthKey" to inc(-total),
            "dailyRewards.$key" to mapOf("\$remove" to granted),
        ) + granted.associate { "dailyRewardPoints.$key.$it" to DELETE })
        updateStreak()
    }

    private fun points(n: Int, month: String): Map<String, Any?> =
        mapOf("stats.points" to inc(n), "monthlyHijriPoints.$month" to inc(n), "stats.lastKnownHijriMonthKey" to month)

    private fun reward(day: String, id: String, n: Int, month: String): Map<String, Any?> =
        points(n, month) + mapOf("dailyRewards.$day" to union(listOf(id)), "dailyRewardPoints.$day.$id" to n)

    private suspend fun updateStreak() {
        val doc = fresh()
        val streak = Streak.calculate(ActivityDays.from(doc), today())
        val stats = doc["stats"] as? JsonObject
        val stored = (stats?.get("streak") as? JsonPrimitive)?.intOrNull
        val storedMax = (stats?.get("maxStreak") as? JsonPrimitive)?.intOrNull ?: 0
        val max = maxOf(storedMax, streak)
        if (stored != streak || storedMax != max) update(me(), mapOf("stats.streak" to streak, "stats.maxStreak" to max, "stats.lastActivityDate" to NOW))
    }

    // ── الأهداف والمناسبات والبلاغات ──

    override suspend fun loadGoals(): List<Goal>? = quiet {
        val path = "${me()}/goals"
        suspend fun read() = (call("list", mapOf("path" to path)) as JsonArray).map { it as JsonObject }
        var docs = read()
        val missing = Goal.SYSTEM.filter { s -> docs.none { it.text("id") == s.id } }
        if (missing.isNotEmpty()) {
            missing.forEach { s ->
                merge("$path/${s.id}", mapOf("title" to s.title, "icon" to s.icon, "type" to s.type, "targetAmount" to s.targetAmount, "unit" to s.unit, "endDate" to null) + NEW_GOAL)
            }
            docs = read()
        }
        docs.mapNotNull { d -> Goal.from(d.text("id")!!, d["data"] as JsonObject, zone()) }.sortedByDescending { it.createdAt }
    }

    override suspend fun setGoalDone(goalId: String, date: LocalDate, done: Boolean) = guarded {
        val day = listOf(midnight(date))
        update("${me()}/goals/$goalId", mapOf("completedDays" to if (done) union(day) else mapOf("\$remove" to day), "isDoneToday" to done))
    }

    override suspend fun setGoalProgress(goalId: String, progress: Int) = guarded { update("${me()}/goals/$goalId", mapOf("currentProgress" to progress.coerceAtLeast(0))) }

    override suspend fun createGoal(goal: NewGoal) = guarded {
        add("${me()}/goals", mapOf(
            "title" to goal.title, "icon" to goal.icon, "type" to goal.type, "targetAmount" to goal.targetAmount, "unit" to goal.unit,
            "endDate" to goal.endDate?.let { midnight(it) }, "period" to goal.period, "timesPerPeriod" to goal.timesPerPeriod, "link" to goal.link,
        ) + NEW_GOAL)
    }

    override suspend fun saveDeviceSync(section: String, part: com.mahyay.core.domain.sync.SyncPart) = guarded {
        merge(me(), mapOf("deviceSync" to mapOf(section to mapOf("data" to part.data, "at" to part.at))))
    }

    override suspend fun hideGoal(goalId: String) = guarded { update("${me()}/goals/$goalId", mapOf("isHidden" to true, "hiddenAt" to NOW)) }

    override suspend fun loadOccasions(): List<Occasion>? = quiet {
        uid()
        (call("list", mapOf("path" to "occasions")) as JsonArray).mapNotNull { e ->
            val d = (e as JsonObject)["data"] as JsonObject
            fun int(k: String) = (d[k] as? JsonPrimitive)?.intOrNull
            Occasion(
                id = e.text("id")!!, name = d.text("name")?.trim().orEmpty().ifEmpty { return@mapNotNull null },
                description = d.text("description").orEmpty(),
                hijriDay = int("hijriDay")?.takeIf { it in 1..30 }, hijriMonth = int("hijriMonth")?.takeIf { it in 1..12 } ?: return@mapNotNull null,
                evidence = d.text("evidence")?.takeIf { it.isNotBlank() }, evidenceSource = d.text("evidenceSource")?.takeIf { it.isNotBlank() },
                remindDaysBefore = int("remindDaysBefore"),
            )
        }
    }

    override suspend fun sendReport(report: ErrorReport) = guarded {
        val u = state.value ?: throw RemoteError("signed-out")
        val message = listOf("الموضع: ${report.place}", "الخطأ: ${report.problem}", "التصحيح: ${report.correction}").filterNot { it.endsWith(": ") }.joinToString("\n")
        add("feedbacks", mapOf(
            "userId" to u.uid, "email" to u.email, "message" to message, "type" to "error_report",
            "place" to report.place, "problem" to report.problem, "correction" to report.correction,
            "image" to report.imageDataUrl, "appVersion" to report.appVersion.ifBlank { "web" }, "source" to "mahyay-2.0-web", "createdAt" to NOW,
        ).filterValues { it != null })
    }

    // ── الأخطاء ──

    private suspend fun <T> quiet(block: suspend () -> T): T? = try {
        if (state.value == null) null else block()
    } catch (e: CancellationException) { throw e } catch (e: Exception) { println("account: ${e.message}"); null }

    private suspend fun guarded(block: suspend () -> Unit): AccountResult = try {
        if (!available) AccountResult.Failed(AccountError.UNAVAILABLE) else { block(); AccountResult.Ok }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        println("account: ${e.message}")
        AccountResult.Failed(
            when ((e as? RemoteError)?.code?.removePrefix("auth/")) {
                "invalid-credential", "wrong-password", "user-not-found", "invalid-login-credentials" -> AccountError.INVALID_CREDENTIALS
                "email-already-in-use" -> AccountError.EMAIL_IN_USE
                "weak-password" -> AccountError.WEAK_PASSWORD
                "invalid-email", "missing-email" -> AccountError.INVALID_EMAIL
                "network-request-failed", "unavailable" -> AccountError.NETWORK
                "popup-closed-by-user", "cancelled-popup-request" -> AccountError.CANCELLED
                else -> AccountError.OTHER
            },
        )
    }

    private companion object {
        val NOW = mapOf("\$now" to true)
        val DELETE = mapOf("\$del" to true)
        fun inc(n: Int) = mapOf("\$inc" to n)
        fun union(l: List<Any>) = mapOf("\$union" to l)
        fun time(iso: String) = mapOf("\$time" to iso)
        val NEW_GOAL = mapOf(
            "currentProgress" to 0, "completedDays" to emptyList<Any>(), "status" to "active", "createdAt" to NOW,
            "completedAt" to null, "isDoneToday" to false, "isHidden" to false, "hiddenAt" to null,
        )

        fun json(v: Any?): JsonElement = when (v) {
            null -> JsonNull
            is Boolean -> JsonPrimitive(v)
            is Number -> JsonPrimitive(v)
            is Map<*, *> -> JsonObject(v.entries.associate { (k, x) -> k.toString() to json(x) })
            is List<*> -> JsonArray(v.map { json(it) })
            else -> JsonPrimitive(v.toString())
        }

        fun JsonObject.text(k: String): String? = (this[k] as? JsonPrimitive)?.contentOrNull
        fun JsonObject.dayList(field: String, day: String): List<JsonElement> = ((this[field] as? JsonObject)?.get(day) as? JsonArray).orEmpty()
        fun JsonObject.dayTexts(field: String, day: String): List<String> = dayList(field, day).mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
    }
}
