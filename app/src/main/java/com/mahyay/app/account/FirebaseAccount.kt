package com.mahyay.app.account

import android.app.Activity
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.mahyay.app.BuildConfig
import com.mahyay.core.domain.account.AccountError
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.account.AccountUser
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.tracking.ActivityDays
import com.mahyay.core.domain.tracking.PrayerRecord
import com.mahyay.core.domain.tracking.Streak
import com.mahyay.shared.ui.AccountService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate

/**
 * الحساب على Firebase Auth، والبيانات في users/{uid} بالشكل الذي تكتبه 1.3.1.
 * عند أول دخول لحساب بلا مستند يُنشأ المستند بنفس حقول 1.3.1 (initializeStats)، ولا يُكتب role.
 */
class FirebaseAccount(private val activity: Activity) : AccountService {
    private val configured = FirebaseSetup.ensure(activity)
    private val auth: FirebaseAuth? = if (configured) FirebaseAuth.getInstance() else null
    private val db: FirebaseFirestore? = if (configured) FirebaseFirestore.getInstance() else null
    private val state = MutableStateFlow(auth?.currentUser?.toAccount())

    init {
        auth?.addAuthStateListener { state.value = it.currentUser?.toAccount() }
    }

    override val available: Boolean get() = configured
    override val googleAvailable: Boolean get() = configured && BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()
    override val user: StateFlow<AccountUser?> get() = state

    override suspend fun signIn(email: String, password: String) = guarded {
        val user = auth!!.signInWithEmailAndPassword(email, password).await().user!!
        ensureUserDoc(user)
    }

    override suspend fun signUp(name: String, email: String, password: String) = guarded {
        val user = auth!!.createUserWithEmailAndPassword(email, password).await().user!!
        user.updateProfile(userProfileChangeRequest { displayName = name }).await()
        ensureUserDoc(user, name)
    }

    override suspend fun resetPassword(email: String) = guarded { auth!!.sendPasswordResetEmail(email).await() }

    override suspend fun changePassword(current: String, new: String) = guarded {
        val user = auth!!.currentUser ?: error("no user")
        val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(user.email ?: error("no email"), current)
        user.reauthenticate(credential).await()
        user.updatePassword(new).await()
    }

    override suspend fun updateDisplayName(name: String) = guarded {
        val user = auth!!.currentUser ?: error("no user")
        user.updateProfile(userProfileChangeRequest { displayName = name }).await()
        db!!.collection("users").document(user.uid)
            .set(mapOf("displayName" to name, "updatedAt" to FieldValue.serverTimestamp()), com.google.firebase.firestore.SetOptions.merge()).await()
        state.value = user.toAccount()
    }

    override suspend fun signInWithGoogle() = guarded {
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .setFilterByAuthorizedAccounts(false)
            .build()
        val response = CredentialManager.create(activity)
            .getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(option).build())
        val credential = response.credential
        require(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val user = auth!!.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user!!
        ensureUserDoc(user)
    }

    override suspend fun requestDeletion() = guarded {
        val user = auth?.currentUser ?: throw IllegalStateException("not signed in")
        db!!.collection("account_deletion_requests").add(
            mapOf(
                "userId" to user.uid,
                "email" to user.email,
                "userName" to user.displayName,
                "status" to "pending",
                "source" to "mahyay-2.0",
                "createdAt" to Timestamp.now(),
            ),
        ).await()
    }

    override suspend fun signOut() {
        auth?.signOut()
        runCatching { CredentialManager.create(activity).clearCredentialState(androidx.credentials.ClearCredentialStateRequest()) }
    }

    override suspend fun loadProfile(): UserProfile? {
        val uid = auth?.currentUser?.uid ?: return null
        return try {
            val snap = db!!.collection("users").document(uid).get(Source.DEFAULT).await()
            UserProfile.from(snap.data?.toJson() ?: JsonObject(emptyMap()))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "loadProfile", e)
            null
        }
    }

    override suspend fun recordPrayer(record: PrayerRecord, hijriMonthKey: String) = guarded {
        val uid = auth?.currentUser?.uid ?: throw IllegalStateException("not signed in")
        val ref = db!!.collection("users").document(uid)
        val date = record.date.toString()
        ref.set(
            mapOf(
                "dailyPrayers" to mapOf(date to mapOf(record.key to mapOf("status" to record.status.key, "timestamp" to FieldValue.serverTimestamp()))),
                "weeklyPrayers" to mapOf(date to mapOf("completed" to record.completedToday, "total" to 5)),
            ),
            SetOptions.merge(),
        ).await()
        if (record.pointsToAdd > 0) {
            ref.update(
                mapOf(
                    "stats.points" to FieldValue.increment(record.pointsToAdd.toLong()),
                    "monthlyHijriPoints.$hijriMonthKey" to FieldValue.increment(record.pointsToAdd.toLong()),
                    "stats.lastKnownHijriMonthKey" to hijriMonthKey,
                ),
            ).await()
            updateStreak(ref)
        }
    }

    override suspend fun recordQuranPages(date: kotlinx.datetime.LocalDate, pages: List<Int>, hijriMonthKey: String) = guarded {
        val uid = auth?.currentUser?.uid ?: throw IllegalStateException("not signed in")
        val ref = db!!.collection("users").document(uid)
        val key = date.toString()
        @Suppress("UNCHECKED_CAST")
        val existing = ((ref.get(Source.SERVER).await().get("dailyQuran") as? Map<String, Any?>)?.get(key) as? List<Any?>)
            ?.mapNotNull { (it as? Number)?.toInt() }?.toSet().orEmpty()
        val fresh = pages.filter { com.mahyay.core.domain.khatma.MushafPages.valid(it) && it !in existing }.distinct()
        if (fresh.isEmpty()) return@guarded
        val points = com.mahyay.core.domain.tracking.Points.QURAN_PAGE.toLong() * fresh.size
        val updates = mutableMapOf<String, Any>(
            "dailyQuran.$key" to FieldValue.arrayUnion(*fresh.toTypedArray()),
            "dailyRewards.$key" to FieldValue.arrayUnion(*fresh.map { "quran_page_$it" }.toTypedArray()),
            "stats.points" to FieldValue.increment(points),
            "monthlyHijriPoints.$hijriMonthKey" to FieldValue.increment(points),
            "stats.lastKnownHijriMonthKey" to hijriMonthKey,
            "stats.quranPagesRead" to FieldValue.increment(fresh.size.toLong()),
            "stats.lastActivityDate" to FieldValue.serverTimestamp(),
        )
        // رقم صفحة مصحف المدينة وحدها، كما كان في 1.3.1.
        fresh.lastOrNull { it <= com.mahyay.core.domain.khatma.MushafPages.MADANI }?.let { updates["stats.lastQuranPage"] = it }
        fresh.forEach { updates["dailyRewardPoints.$key.quran_page_$it"] = 5 }
        ref.update(updates).await()
        updateStreak(ref)
    }

    override suspend fun recordAdhkar(date: kotlinx.datetime.LocalDate, completionId: String, hijriMonthKey: String) = guarded {
        val uid = auth?.currentUser?.uid ?: throw IllegalStateException("not signed in")
        val ref = db!!.collection("users").document(uid)
        val key = date.toString()
        val data = ref.get(Source.SERVER).await().data.orEmpty()
        fun listAt(field: String): List<Any?> = ((data[field] as? Map<*, *>)?.get(key) as? List<*>).orEmpty()
        if (completionId in listAt("dailyAzkar")) return@guarded
        val rewardId = "azkar_$completionId"
        val updates = mutableMapOf<String, Any>(
            "dailyAzkar.$key" to FieldValue.arrayUnion(completionId),
            "stats.lastActivityDate" to FieldValue.serverTimestamp(),
        )
        if (rewardId !in listAt("dailyRewards")) {
            updates["stats.points"] = FieldValue.increment(ADHKAR_POINTS)
            updates["monthlyHijriPoints.$hijriMonthKey"] = FieldValue.increment(ADHKAR_POINTS)
            updates["stats.lastKnownHijriMonthKey"] = hijriMonthKey
            updates["dailyRewards.$key"] = FieldValue.arrayUnion(rewardId)
            updates["dailyRewardPoints.$key.$rewardId"] = ADHKAR_POINTS
        }
        ref.update(updates).await()
        updateStreak(ref)
    }

    override suspend fun recordSunnah(date: kotlinx.datetime.LocalDate, sunnah: com.mahyay.core.domain.tracking.Sunnah, hijriMonthKey: String) = guarded {
        val uid = auth?.currentUser?.uid ?: throw IllegalStateException("not signed in")
        val ref = db!!.collection("users").document(uid)
        val key = date.toString()
        ref.set(
            mapOf(
                "dailySunnah" to mapOf(
                    key to mapOf(
                        sunnah.prayerKey to mapOf(
                            sunnah.type.key to mapOf(
                                "checked" to true, "type" to sunnah.type.key, "rakats" to sunnah.rakats,
                                "rewardPoints" to sunnah.rewardPoints, "description" to sunnah.description, "timestamp" to Timestamp.now(),
                            ),
                        ),
                    ),
                ),
            ),
            SetOptions.merge(),
        ).await()
        if (sunnah.rewardPoints <= 0) return@guarded
        val rewardId = sunnah.rewardId(date)
        val rewards = ((ref.get(Source.SERVER).await().get("dailyRewards") as? Map<*, *>)?.get(key) as? List<*>).orEmpty()
        if (rewardId in rewards) return@guarded
        val pts = sunnah.rewardPoints.toLong()
        ref.update(
            mapOf(
                "stats.points" to FieldValue.increment(pts),
                "monthlyHijriPoints.$hijriMonthKey" to FieldValue.increment(pts),
                "stats.lastKnownHijriMonthKey" to hijriMonthKey,
                "dailyRewards.$key" to FieldValue.arrayUnion(rewardId),
                "dailyRewardPoints.$key.$rewardId" to pts,
                "stats.lastActivityDate" to FieldValue.serverTimestamp(),
            ),
        ).await()
        updateStreak(ref)
    }

    override suspend fun recordNawafil(date: kotlinx.datetime.LocalDate, item: com.mahyay.core.domain.tracking.NawafilItem, hijriMonthKey: String) = guarded {
        if (item.points <= 0) return@guarded
        val uid = auth?.currentUser?.uid ?: throw IllegalStateException("not signed in")
        val ref = db!!.collection("users").document(uid)
        val key = date.toString()
        val rewards = ((ref.get(Source.SERVER).await().get("dailyRewards") as? Map<*, *>)?.get(key) as? List<*>).orEmpty()
        if (item.rewardId in rewards) return@guarded
        val pts = item.points.toLong()
        ref.update(
            mapOf(
                "stats.points" to FieldValue.increment(pts),
                "monthlyHijriPoints.$hijriMonthKey" to FieldValue.increment(pts),
                "stats.lastKnownHijriMonthKey" to hijriMonthKey,
                "dailyRewards.$key" to FieldValue.arrayUnion(item.rewardId),
                "dailyRewardPoints.$key.${item.rewardId}" to pts,
            ),
        ).await()
        updateStreak(ref)
    }

    override suspend fun undoNawafil(date: kotlinx.datetime.LocalDate, rewardIds: Set<String>, hijriMonthKey: String) = guarded {
        val uid = auth?.currentUser?.uid ?: throw IllegalStateException("not signed in")
        val ref = db!!.collection("users").document(uid)
        val key = date.toString()
        val data = ref.get(Source.SERVER).await().data.orEmpty()
        val granted = ((data["dailyRewards"] as? Map<*, *>)?.get(key) as? List<*>).orEmpty().filterIsInstance<String>().filter { it in rewardIds }.distinct()
        if (granted.isEmpty()) return@guarded
        val points = (data["dailyRewardPoints"] as? Map<*, *>)?.get(key) as? Map<*, *>
        val total = granted.sumOf { (points?.get(it) as? Number)?.toLong() ?: 0L }
        val updates = mutableMapOf<String, Any>(
            "stats.points" to FieldValue.increment(-total),
            "monthlyHijriPoints.$hijriMonthKey" to FieldValue.increment(-total),
            "dailyRewards.$key" to FieldValue.arrayRemove(*granted.toTypedArray()),
        )
        granted.forEach { updates["dailyRewardPoints.$key.$it"] = FieldValue.delete() }
        ref.update(updates).await()
        updateStreak(ref)
    }

    private fun goals() = db!!.collection("users").document(auth?.currentUser?.uid ?: throw IllegalStateException("not signed in")).collection("goals")

    /** منتصف ليل اليوم بتوقيت الجهاز، كما تكتبه 1.3.1 في completedDays. */
    private fun midnight(date: kotlinx.datetime.LocalDate): Timestamp =
        Timestamp(java.util.Date.from(LocalDate.of(date.year, date.month.ordinal + 1, date.day).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()))

    override suspend fun loadOccasions(): List<com.mahyay.core.domain.occasions.Occasion>? {
        if (auth?.currentUser == null) return null
        return try {
            db!!.collection("occasions").get(Source.SERVER).await().documents.mapNotNull { d ->
                val month = (d.get("hijriMonth") as? Number)?.toInt()?.takeIf { it in 1..12 } ?: return@mapNotNull null
                val name = d.getString("name")?.trim().orEmpty().ifEmpty { return@mapNotNull null }
                com.mahyay.core.domain.occasions.Occasion(
                    id = d.id,
                    name = name,
                    description = d.getString("description").orEmpty(),
                    hijriDay = (d.get("hijriDay") as? Number)?.toInt()?.takeIf { it in 1..30 },
                    hijriMonth = month,
                    evidence = d.getString("evidence")?.takeIf { it.isNotBlank() },
                    evidenceSource = d.getString("evidenceSource")?.takeIf { it.isNotBlank() },
                    remindDaysBefore = (d.get("remindDaysBefore") as? Number)?.toInt(),
                )
            }
        } catch (e: Exception) {
            Log.w("FirebaseAccount", "loadOccasions failed", e)
            null
        }
    }

    override suspend fun sendReport(report: com.mahyay.shared.ui.ErrorReport) = guarded {
        val user = auth?.currentUser ?: throw IllegalStateException("not signed in")
        // message كما تقرؤها لوحتا 1.3.1 و2.0، والحقول المفصّلة للوحة الويب.
        val message = listOf(
            "الموضع: ${report.place}", "الخطأ: ${report.problem}", "التصحيح: ${report.correction}",
        ).filterNot { it.endsWith(": ") }.joinToString("\n")
        db!!.collection("feedbacks").add(
            mapOf(
                "userId" to user.uid, "email" to user.email, "message" to message, "type" to "error_report",
                "place" to report.place, "problem" to report.problem, "correction" to report.correction,
                "image" to report.imageDataUrl, "appVersion" to report.appVersion, "source" to "mahyay-2.0",
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null },
        ).await()
    }

    override suspend fun loadGoals(): List<com.mahyay.core.domain.tracking.Goal>? {
        if (auth?.currentUser == null) return null
        return try {
            val col = goals()
            var snap = col.get(Source.SERVER).await()
            val missing = com.mahyay.core.domain.tracking.Goal.SYSTEM.filter { s -> snap.documents.none { it.id == s.id } }
            if (missing.isNotEmpty()) {
                missing.forEach { s ->
                    col.document(s.id).set(
                        mapOf(
                            "title" to s.title, "icon" to s.icon, "type" to s.type, "targetAmount" to s.targetAmount, "unit" to s.unit,
                            "currentProgress" to 0, "completedDays" to emptyList<Any>(), "endDate" to null, "status" to "active",
                            "createdAt" to Timestamp.now(), "completedAt" to null, "isDoneToday" to false, "isHidden" to false, "hiddenAt" to null,
                        ),
                    ).await()
                }
                snap = col.get(Source.SERVER).await()
            }
            val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
            snap.documents.mapNotNull { d -> d.data?.let { com.mahyay.core.domain.tracking.Goal.from(d.id, it.toJson(), zone) } }
                .sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "loadGoals", e)
            null
        }
    }

    override suspend fun setGoalDone(goalId: String, date: kotlinx.datetime.LocalDate, done: Boolean) = guarded {
        val ts = midnight(date)
        goals().document(goalId).update(
            mapOf(
                "completedDays" to if (done) FieldValue.arrayUnion(ts) else FieldValue.arrayRemove(ts),
                "isDoneToday" to done,
            ),
        ).await()
    }

    override suspend fun setGoalProgress(goalId: String, progress: Int) = guarded {
        goals().document(goalId).update(mapOf("currentProgress" to progress.coerceAtLeast(0))).await()
    }

    override suspend fun createGoal(goal: com.mahyay.core.domain.tracking.NewGoal) = guarded {
        goals().add(
            mapOf(
                "title" to goal.title, "icon" to goal.icon, "type" to goal.type, "targetAmount" to goal.targetAmount, "unit" to goal.unit,
                "currentProgress" to 0, "completedDays" to emptyList<Any>(),
                "endDate" to goal.endDate?.let { d -> Timestamp(java.util.Date.from(java.time.LocalDate.parse(d.toString()).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant())) },
                "status" to "active",
                "period" to goal.period, "timesPerPeriod" to goal.timesPerPeriod, "link" to goal.link,
                "createdAt" to Timestamp.now(), "completedAt" to null, "isDoneToday" to false, "isHidden" to false, "hiddenAt" to null,
            ),
        ).await()
    }

    override suspend fun saveDeviceSync(section: String, part: com.mahyay.core.domain.sync.SyncPart) = guarded {
        val user = auth!!.currentUser ?: error("no user")
        db!!.collection("users").document(user.uid)
            .set(mapOf("deviceSync" to mapOf(section to mapOf("data" to part.data, "at" to part.at))), com.google.firebase.firestore.SetOptions.merge()).await()
    }

    override suspend fun hideGoal(goalId: String) = guarded {
        goals().document(goalId).update(mapOf("isHidden" to true, "hiddenAt" to Timestamp.now())).await()
    }

    /** مثل updateStreak في 1.3.1: تُكتب السلسلة فقط إن تغيّرت. */
    private suspend fun updateStreak(ref: com.google.firebase.firestore.DocumentReference) {
        val data = ref.get(Source.SERVER).await().data ?: return
        val doc = data.toJson()
        val today = kotlinx.datetime.LocalDate.parse(LocalDate.now().toString())
        val streak = Streak.calculate(ActivityDays.from(doc), today)
        @Suppress("UNCHECKED_CAST")
        val stats = data["stats"] as? Map<String, Any?> ?: emptyMap()
        val storedMax = (stats["maxStreak"] as? Number)?.toInt() ?: 0
        val max = maxOf(storedMax, streak)
        if ((stats["streak"] as? Number)?.toInt() != streak || storedMax != max) {
            ref.update(mapOf("stats.streak" to streak, "stats.maxStreak" to max, "stats.lastActivityDate" to FieldValue.serverTimestamp())).await()
        }
    }

    /** مثل 1.3.1: email وdisplayName وupdatedAt بدمج، وstats الأولية إن لم يوجد المستند. */
    private suspend fun ensureUserDoc(user: FirebaseUser, name: String? = null) {
        val ref = db!!.collection("users").document(user.uid)
        val snap = ref.get(Source.SERVER).await()
        val base = mutableMapOf<String, Any?>(
            "email" to user.email,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        (name ?: user.displayName)?.takeIf { it.isNotBlank() }?.let { base["displayName"] = it }
        if (!snap.exists() || snap.get("stats") == null) {
            base["stats"] = mapOf(
                "points" to 0, "streak" to 0, "maxStreak" to 0, "quranPagesRead" to 0,
                "lastQuranPage" to 1, "nextReadingStartPage" to 1, "lastMemorizedPage" to 0,
                "nextMemorizationStartPage" to 1, "isMemorizationGoalEnabled" to true,
                "lastActivityDate" to FieldValue.serverTimestamp(), "level" to 1,
                "dailyWirdTarget" to 10, "weeklyMemorizationTarget" to 7, "lastKnownHijriMonthKey" to null,
            )
            val today = LocalDate.now()
            base["weeklyPrayers"] = (6 downTo 0).associate { today.minusDays(it.toLong()).toString() to mapOf("completed" to 0, "total" to 5) }
            base["dailyProgress"] = emptyMap<String, Any>()
            base["monthlyHijriPoints"] = emptyMap<String, Any>()
            base["createdAt"] = FieldValue.serverTimestamp()
        }
        ref.set(base, SetOptions.merge()).await()
    }

    private suspend fun guarded(block: suspend () -> Unit): AccountResult = try {
        if (!configured) AccountResult.Failed(AccountError.UNAVAILABLE) else { block(); AccountResult.Ok }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "account op failed", e)
        AccountResult.Failed(
            when (e) {
                is GetCredentialCancellationException -> AccountError.CANCELLED
                is GetCredentialException -> AccountError.OTHER
                is FirebaseAuthWeakPasswordException -> AccountError.WEAK_PASSWORD
                is FirebaseAuthUserCollisionException -> AccountError.EMAIL_IN_USE
                is FirebaseAuthInvalidUserException -> AccountError.INVALID_CREDENTIALS
                is FirebaseAuthInvalidCredentialsException ->
                    if (e.errorCode == "ERROR_INVALID_EMAIL") AccountError.INVALID_EMAIL else AccountError.INVALID_CREDENTIALS
                is FirebaseNetworkException -> AccountError.NETWORK
                else -> AccountError.OTHER
            },
        )
    }

    private companion object {
        const val TAG = "FirebaseAccount"
        /** النقاط الافتراضية للذكر في 1.3.1 (rewardPoints غائب في كل الأذكار المنشورة ← 5). */
        const val ADHKAR_POINTS = com.mahyay.core.domain.tracking.Points.DHIKR.toLong()
    }
}

private fun FirebaseUser.toAccount() = AccountUser(uid, email, displayName, providerData.any { it.providerId == "password" })

/** قيم Firestore إلى JSON لتحليلها في الكود المشترك. Timestamp يصبح نص ISO. */
internal fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is String -> JsonPrimitive(this)
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is Timestamp -> JsonPrimitive(toDate().toInstant().toString())
    is Map<*, *> -> JsonObject(entries.associate { (k, v) -> k.toString() to v.toJsonElement() })
    is List<*> -> JsonArray(map { it.toJsonElement() })
    else -> JsonPrimitive(toString())
}

internal fun Map<String, Any?>.toJson(): JsonObject = toJsonElement() as JsonObject
