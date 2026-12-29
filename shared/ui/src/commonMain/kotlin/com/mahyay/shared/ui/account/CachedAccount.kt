package com.mahyay.shared.ui

import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.sync.SyncPart
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.NawafilItem
import com.mahyay.core.domain.tracking.NewGoal
import com.mahyay.core.domain.tracking.PrayerRecord
import com.mahyay.core.domain.tracking.Sunnah
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * يجمع قراءات الحساب المتكررة: بطاقات الشاشة الواحدة تطلب المستند نفسه في اللحظة نفسها، فتذهب للخادم قراءة واحدة.
 * النسخة تعيش ثواني قليلة، وتسقط فوراً عند أي كتابة أو تبديل حساب. القراءة الفاشلة لا تُحفظ.
 */
class CachedAccount(private val real: AccountService, private val time: TimeSource = TimeSource.Monotonic) : AccountService by real {
    private var writes = 0

    private inner class Slot<T : Any>(val read: suspend () -> T?) {
        private val lock = Mutex()
        private var held: Triple<String, kotlin.time.TimeMark, T>? = null
        fun drop() { held = null }
        suspend fun get(): T? {
            val uid = real.user.value?.uid ?: return read()
            return lock.withLock {
                held?.takeIf { (who, at, _) -> who == uid && at.elapsedNow() < FRESH }?.third ?: run {
                    val before = writes
                    read()?.also { if (before == writes && real.user.value?.uid == uid) held = Triple(uid, time.markNow(), it) }
                }
            }
        }
    }

    private val profile = Slot { real.loadProfile() }
    private val goals = Slot { real.loadGoals() }

    /** القراءة التالية من الخادم حتماً. */
    fun forget() { writes++; profile.drop(); goals.drop() }

    private suspend fun writing(block: suspend () -> AccountResult): AccountResult = try { block() } finally { forget() }

    override suspend fun loadProfile(): UserProfile? = profile.get()
    override suspend fun loadGoals(): List<Goal>? = goals.get()

    override suspend fun updateDisplayName(name: String) = writing { real.updateDisplayName(name) }
    override suspend fun recordPrayer(record: PrayerRecord, hijriMonthKey: String) = writing { real.recordPrayer(record, hijriMonthKey) }
    override suspend fun recordQuranPages(date: LocalDate, pages: List<Int>, hijriMonthKey: String) = writing { real.recordQuranPages(date, pages, hijriMonthKey) }
    override suspend fun recordAdhkar(date: LocalDate, completionId: String, hijriMonthKey: String) = writing { real.recordAdhkar(date, completionId, hijriMonthKey) }
    override suspend fun recordSunnah(date: LocalDate, sunnah: Sunnah, hijriMonthKey: String) = writing { real.recordSunnah(date, sunnah, hijriMonthKey) }
    override suspend fun recordNawafil(date: LocalDate, item: NawafilItem, hijriMonthKey: String) = writing { real.recordNawafil(date, item, hijriMonthKey) }
    override suspend fun undoNawafil(date: LocalDate, rewardIds: Set<String>, hijriMonthKey: String) = writing { real.undoNawafil(date, rewardIds, hijriMonthKey) }
    override suspend fun saveDeviceSync(section: String, part: SyncPart) = writing { real.saveDeviceSync(section, part) }
    override suspend fun setGoalDone(goalId: String, date: LocalDate, done: Boolean) = writing { real.setGoalDone(goalId, date, done) }
    override suspend fun setGoalProgress(goalId: String, progress: Int) = writing { real.setGoalProgress(goalId, progress) }
    override suspend fun createGoal(goal: NewGoal) = writing { real.createGoal(goal) }
    override suspend fun hideGoal(goalId: String) = writing { real.hideGoal(goalId) }

    private companion object { val FRESH = 20.seconds }
}
