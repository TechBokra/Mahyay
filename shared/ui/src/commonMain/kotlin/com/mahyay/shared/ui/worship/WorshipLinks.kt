package com.mahyay.shared.ui

import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.khatma.Khatma
import com.mahyay.core.domain.khatma.KhatmaStore
import com.mahyay.core.domain.khatma.MushafPages
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.LocalNawafilLog
import com.mahyay.core.domain.tracking.LocalQuranLog
import com.mahyay.core.domain.tracking.NawafilItem
import com.mahyay.core.domain.tracking.recordFromMushaf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/*
 * الربط بين «أهدافي» و«النوافل» والقرآن في مكان واحد:
 * - نافلة تُسجَّل (أو يُتراجع عنها) ← هدفها يتبعها، والعكس.
 * - صفحة تُقرأ في المصحف ← سجل اليوم وخطة الورد والحساب، ثم هدف القراءة حين يكتمل.
 * الكتابة لا تُقطع بمغادرة الشاشة (NonCancellable)، فلا يبقى طرف مسجّلاً دون الآخر.
 */

internal const val PREF_QURAN_LOG = "tracking.quran"

/** مدة بقاء الصفحة مفتوحة في المصحف حتى تُحسب مقروءة؛ التقليب السريع لا يُحسب. */
internal const val READ_PAGE_MS = 30_000L

/** ما قُرئ اليوم على هذا الجهاز: من المصحف ومن خطة الورد معاً. */
internal fun quranPagesToday(platform: MahyayPlatform, date: LocalDate): Set<Int> =
    LocalQuranLog.decode(platform.readPref(PREF_QURAN_LOG)).pages(date) + loadKhatma(platform)?.log?.get(date).orEmpty()

/** (المقروء، المطلوب) لهدف قراءة اليوم. */
internal fun quranGoalProgress(platform: MahyayPlatform, goal: Goal, date: LocalDate, read: Int = quranPagesToday(platform, date).size): Pair<Int, Int> {
    val wird = khatmaToday(platform)?.targetToday
    return read to goal.quranPagesNeeded(wird)
}

/** صفحة من المصحف المختار بقيت مفتوحة [READ_PAGE_MS]. يعيد عدد صفحات اليوم. */
internal suspend fun recordMushafPage(platform: MahyayPlatform, date: LocalDate, page: Int): Int {
    val before = quranPagesToday(platform, date)
    val id = MushafPages.id(mushafPages(platform), page)
    alignKhatma(platform)?.let { k ->
        val next = Khatma.recordFromMushaf(k, date, page)
        if (next != k) platform.writePref(PREF_KHATMA, KhatmaStore.encode(next))
    }
    if (id !in before) logQuranPages(platform, date, listOf(id))
    return quranPagesToday(platform, date).size
}

/** يسجّل صفحات اليوم ([MushafPages.id]) في الجهاز والحساب، ثم يُنجز أهداف القراءة التي اكتملت. */
internal suspend fun logQuranPages(platform: MahyayPlatform, date: LocalDate, pages: List<Int>) = withContext(NonCancellable) {
    val log = LocalQuranLog.decode(platform.readPref(PREF_QURAN_LOG)).with(date, pages)
    platform.writePref(PREF_QURAN_LOG, LocalQuranLog.encode(log))
    val account = platform.account
    if (account.user.value == null) return@withContext
    // كل صفحات اليوم لا الجديدة وحدها: ما تعذّر إرساله من قبل يلحق، والحساب لا يكرر صفحة مسجّلة.
    account.recordQuranPages(date, log.pages(date).toList(), platform.hijriKeyOf(date))
    account.loadGoals()?.let { syncLinkedGoals(platform, it, date) }
    Unit
}

/** نوافل اليوم المنجزة: المسجّل على الجهاز وما في الحساب (من جهاز آخر أو من 1.3.1). */
private suspend fun nawafilDone(platform: MahyayPlatform, date: LocalDate): Set<String> =
    LocalNawafilLog.decode(platform.readPref(PREF_NAWAFIL_LOG)).done(date) +
        platform.account.loadProfile()?.dailyRewards?.get(date).orEmpty().filter { it.startsWith("nawafil_") }

private fun Goal.open(date: LocalDate) = !isHidden && status == "active" && !expired(date)

/**
 * الأهداف المربوطة تُنجز وحدها: هدف القراءة حين تبلغ صفحات اليوم مقداره، والنافلة حين تُسجَّل اليوم.
 * يكتب الإنجاز في الحساب مرة واحدة ويعيد القائمة محدّثة.
 */
internal suspend fun syncLinkedGoals(platform: MahyayPlatform, goals: List<Goal>, today: LocalDate): List<Goal> {
    val pending = goals.filter { it.open(today) && !it.doneOn(today) && (it.linkedToQuran || it.linkedToNawafil) }
    if (pending.isEmpty()) return goals
    val done = if (pending.any { it.linkedToNawafil }) nawafilDone(platform, today) else emptySet()
    val items = if (done.isNotEmpty()) NawafilCache.load(platform).items else emptyList()
    val read = quranPagesToday(platform, today).size
    return goals.map { g ->
        if (g !in pending) return@map g
        val reached = if (g.linkedToQuran) quranGoalProgress(platform, g, today, read).let { (r, need) -> r >= need }
        else items.any { it.rewardId in done && g.linksTo(it) }
        if (reached && platform.account.setGoalDone(g.id, today, true) is AccountResult.Ok) g.copy(completedDays = g.completedDays + today) else g
    }
}

/** تسجيل نافلة اليوم أو التراجع عنها، ومعها كل هدف مربوط بها. */
internal suspend fun setNawafilDone(platform: MahyayPlatform, date: LocalDate, item: NawafilItem, done: Boolean): AccountResult = withContext(NonCancellable) {
    val account = platform.account
    val log = LocalNawafilLog.decode(platform.readPref(PREF_NAWAFIL_LOG))
    // النافلة الواحدة قد يكون لها أكثر من مستند بالقسم نفسه (كما في 1.3.1)، فالتراجع يشملها كلها.
    val same = if (item.subType.isBlank()) setOf(item.rewardId)
    else NawafilCache.load(platform).items.filter { it.type == item.type && it.subType == item.subType }.map { it.rewardId }.toSet() + item.rewardId
    platform.writePref(PREF_NAWAFIL_LOG, LocalNawafilLog.encode(if (done) log.with(date, item.rewardId) else log.without(date, same)))
    if (account.user.value == null) return@withContext AccountResult.Ok
    val result = if (done) account.recordNawafil(date, item, platform.hijriKeyOf(date)) else account.undoNawafil(date, same, platform.hijriKeyOf(date))
    account.loadGoals().orEmpty().filter { it.open(date) && it.linksTo(item) && it.doneOn(date) != done }
        .forEach { account.setGoalDone(it.id, date, done) }
    result
}

/** علامة الهدف من «أهدافي» أو الرئيسية: المربوط بنافلة يسجّلها معه (أو يتراجع عنها). */
internal suspend fun setGoalDoneLinked(platform: MahyayPlatform, goal: Goal, date: LocalDate, done: Boolean): Unit = withContext(NonCancellable) {
    platform.account.setGoalDone(goal.id, date, done)
    if (!goal.linkedToNawafil) return@withContext
    val items = NawafilCache.load(platform).items.filter { goal.linksTo(it) }
    val item = items.firstOrNull { it.isActive } ?: items.firstOrNull() ?: return@withContext
    setNawafilDone(platform, date, item, done)
    Unit
}
