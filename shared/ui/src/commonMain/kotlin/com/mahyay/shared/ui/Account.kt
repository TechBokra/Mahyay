package com.mahyay.shared.ui

import com.mahyay.core.domain.account.AccountError
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.account.AccountUser
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.NewGoal
import com.mahyay.core.domain.tracking.PrayerRecord
import com.mahyay.core.domain.tracking.Sunnah
import com.mahyay.core.domain.occasions.Occasion
import com.mahyay.core.domain.tracking.NawafilItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.flow.StateFlow

/**
 * إشعار مجدول من الإدارة: يرسله سير عمل GitHub (tools/push/scheduled_push.py) لموضوع all_users من مجموعة admin_push_schedule عند حلول [sendAtMs].
 * [repeat]: none أو daily أو weekly. بعد الإرسال يتقدم الموعد للتكرار، أو يصير [active] = false.
 */
data class ScheduledNotice(
    val id: String,
    val title: String,
    val body: String,
    val sendAtMs: Long,
    val repeat: String = "none",
    val active: Boolean = true,
    val lastSentAtMs: Long? = null,
)

/**
 * الحساب (اختياري): Google والبريد فقط. الحساب نفسه مستند users/{uid} الذي تستخدمه 1.3.1.
 * منصة بلا Firebase مضبوط (الويب الآن، أو بناء بلا أسرار) تعطي [available] = false فتختفي الشاشة.
 */
interface AccountService {
    val available: Boolean
    val googleAvailable: Boolean
    val user: StateFlow<AccountUser?>
    suspend fun signIn(email: String, password: String): AccountResult
    suspend fun signUp(name: String, email: String, password: String): AccountResult
    suspend fun resetPassword(email: String): AccountResult
    suspend fun signInWithGoogle(): AccountResult
    suspend fun signOut()

    /** تغيير كلمة المرور بعد التحقق من الحالية (لحسابات البريد فقط). */
    suspend fun changePassword(current: String, new: String): AccountResult = AccountResult.Failed(AccountError.UNAVAILABLE)

    /** تغيير الاسم الظاهر في الحساب ومستند المستخدم. */
    suspend fun updateDisplayName(name: String): AccountResult = AccountResult.Failed(AccountError.UNAVAILABLE)

    /** طلب حذف الحساب بطريقة 1.3.1: مستند في account_deletion_requests بحالة pending، وتنفّذه الإدارة. */
    suspend fun requestDeletion(): AccountResult

    /** قراءة مستند المستخدم من الخادم. null = لا مستخدم أو تعذّرت القراءة. */
    suspend fun loadProfile(): UserProfile?

    /** تسجيل صلاة في users/{uid} بطريقة 1.3.1 (الحالة، weeklyPrayers، النقاط وشهرها الهجري، ثم السلسلة). */
    suspend fun recordPrayer(record: PrayerRecord, hijriMonthKey: String): AccountResult

    /**
     * صفحات قرآن قُرئت في [date] بطريقة saveQuranPageRead في 1.3.1: 5 نقاط لكل صفحة لم تُسجَّل ذلك اليوم،
     * ومكافأة quran_page_N في dailyRewards، وdailyQuran وlastQuranPage وquranPagesRead، ثم السلسلة.
     */
    suspend fun recordQuranPages(date: LocalDate, pages: List<Int>, hijriMonthKey: String): AccountResult

    /** أهداف المستخدم (users/{uid}/goals)، مع إنشاء أهداف النظام الثلاثة إن غابت كما في 1.3.1. null = تعذّرت القراءة. */
    /** إتمام ذكر بطريقة 1.3.1: dailyAzkar، ومكافأة azkar_<المعرّف> بـ 5 نقاط مرة في اليوم، ثم السلسلة. */
    suspend fun recordAdhkar(date: LocalDate, completionId: String, hijriMonthKey: String): AccountResult

    /** سنة راتبة بطريقة 1.3.1: dailySunnah.{date}.{صلاة}.{نوع}، ونقاطها مرة في اليوم (sunnah_<date>_<صلاة>_<نوع>)، ثم السلسلة. */
    suspend fun recordSunnah(date: LocalDate, sunnah: Sunnah, hijriMonthKey: String): AccountResult

    /** نافلة بطريقة 1.3.1 (addPoints): نقاطها مرة يومياً بمعرّف nawafil_<id> في dailyRewards، ثم السلسلة. لا شيء إن كانت النقاط صفراً. */
    suspend fun recordNawafil(date: LocalDate, item: NawafilItem, hijriMonthKey: String): AccountResult

    /** المناسبات بقراءة الحساب (قبل أن تصبح القراءة عامة في قواعد r3). null إن لم تتوفر. */
    suspend fun loadOccasions(): List<Occasion>? = null

    /** لوحة التحكم (للمدير فقط، والقواعد تمنع غيره): إضافة مناسبة أو تعديلها بالدمج، فلا تُمسح حقول لا يعرفها. */
    suspend fun saveOccasion(occasion: Occasion, isNew: Boolean): AccountResult = AccountResult.Failed(AccountError.UNAVAILABLE)

    suspend fun deleteOccasion(id: String): AccountResult = AccountResult.Failed(AccountError.UNAVAILABLE)

    /** الإشعارات المجدولة (للمسؤول فقط). */
    suspend fun loadScheduled(): List<ScheduledNotice>? = null
    suspend fun saveScheduled(notice: ScheduledNotice, isNew: Boolean): AccountResult = AccountResult.Failed(AccountError.UNAVAILABLE)
    suspend fun deleteScheduled(id: String): AccountResult = AccountResult.Failed(AccountError.UNAVAILABLE)

    suspend fun loadGoals(): List<Goal>?
    suspend fun setGoalDone(goalId: String, date: LocalDate, done: Boolean): AccountResult
    suspend fun setGoalProgress(goalId: String, progress: Int): AccountResult
    suspend fun createGoal(goal: NewGoal): AccountResult
    suspend fun hideGoal(goalId: String): AccountResult
}

object NoAccount : AccountService {
    override val available = false
    override val googleAvailable = false
    override val user: StateFlow<AccountUser?> = MutableStateFlow(null)
    private val unavailable = AccountResult.Failed(AccountError.UNAVAILABLE)
    override suspend fun signIn(email: String, password: String) = unavailable
    override suspend fun signUp(name: String, email: String, password: String) = unavailable
    override suspend fun resetPassword(email: String) = unavailable
    override suspend fun signInWithGoogle() = unavailable
    override suspend fun signOut() = Unit
    override suspend fun requestDeletion() = unavailable
    override suspend fun loadProfile(): UserProfile? = null
    override suspend fun recordPrayer(record: PrayerRecord, hijriMonthKey: String) = unavailable
    override suspend fun recordQuranPages(date: LocalDate, pages: List<Int>, hijriMonthKey: String) = unavailable
    override suspend fun recordAdhkar(date: LocalDate, completionId: String, hijriMonthKey: String) = unavailable
    override suspend fun recordSunnah(date: LocalDate, sunnah: Sunnah, hijriMonthKey: String) = unavailable
    override suspend fun recordNawafil(date: LocalDate, item: NawafilItem, hijriMonthKey: String) = unavailable
    override suspend fun loadGoals(): List<Goal>? = null
    override suspend fun setGoalDone(goalId: String, date: LocalDate, done: Boolean) = unavailable
    override suspend fun setGoalProgress(goalId: String, progress: Int) = unavailable
    override suspend fun createGoal(goal: NewGoal) = unavailable
    override suspend fun hideGoal(goalId: String) = unavailable
}
