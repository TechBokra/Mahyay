package com.mahyay.shared.ui

import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.khatma.KhatmaStore
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.core.domain.tracking.PrayerRecord
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.domain.tracking.hijriMonthKey
import kotlinx.datetime.LocalDate

private const val PREF_SYNCED_UID = "sync.lastUid"

internal fun MahyayPlatform.hijriKeyOf(date: LocalDate): String =
    Hijri.forDate(hijriCalendar, date, hijriOffset).let { hijriMonthKey(it.year, it.month) }

/**
 * عند أول دخول لحساب على هذا الجهاز: يضيف ما سجّله الضيف محلياً (الصلوات وصفحات «ختمتي») إلى الحساب،
 * دون الكتابة فوق يوم أو صلاة مسجّلة في الحساب من قبل. النقاط بقواعد 1.3.1 لما لم يُسجَّل.
 */
internal suspend fun syncLocalToAccount(platform: MahyayPlatform) {
    val account = platform.account
    val uid = account.user.value?.uid ?: return
    if (platform.readPref(PREF_SYNCED_UID) == uid) return
    val profile = account.loadProfile() ?: return
    var ok = true

    val prayers = LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG))
    for ((date, entries) in prayers.days.entries.sortedBy { it.key }.map { it.key to it.value }) {
        val remote = profile.dailyPrayers[date].orEmpty()
        val known = remote.mapNotNull { (k, v) -> PrayerStatus.of(v)?.let { k to it } }.toMap().toMutableMap()
        for ((key, value) in entries) {
            if (key in remote) continue
            val status = PrayerStatus.of(value) ?: continue
            known[key] = status
            val record = PrayerRecord(date, key, status, known.values.count { it != PrayerStatus.MISSED }, status.points)
            ok = ok && account.recordPrayer(record, platform.hijriKeyOf(date)) is com.mahyay.core.domain.account.AccountResult.Ok
        }
    }

    val khatmaLog = KhatmaStore.decode(platform.readPref(PREF_KHATMA))?.log.orEmpty()
    val quranLog = com.mahyay.core.domain.tracking.LocalQuranLog.decode(platform.readPref(PREF_QURAN_LOG)).days
    (khatmaLog.keys + quranLog.keys).sorted().forEach { date ->
        val pages = (khatmaLog[date].orEmpty() + quranLog[date].orEmpty()).distinct()
        val fresh = pages.filter { it !in profile.dailyQuran[date].orEmpty() }
        if (fresh.isNotEmpty()) {
            ok = ok && account.recordQuranPages(date, fresh, platform.hijriKeyOf(date)) is com.mahyay.core.domain.account.AccountResult.Ok
        }
    }
    val sunnahLog = com.mahyay.core.domain.tracking.LocalSunnahLog.decode(platform.readPref(PREF_SUNNAH_LOG))
    if (sunnahLog.days.isNotEmpty()) {
        val content = SunanCache.load(platform)
        for ((date, keys) in sunnahLog.days) {
            for (k in keys - profile.dailySunnah[date].orEmpty()) {
                val s = content.all.firstOrNull { it.entryKey == k } ?: continue
                ok = ok && account.recordSunnah(date, s, platform.hijriKeyOf(date)) is com.mahyay.core.domain.account.AccountResult.Ok
            }
        }
    }
    val nawafilLog = com.mahyay.core.domain.tracking.LocalNawafilLog.decode(platform.readPref(PREF_NAWAFIL_LOG))
    if (nawafilLog.days.isNotEmpty()) {
        val content = NawafilCache.load(platform)
        for ((date, ids) in nawafilLog.days) {
            for (rid in ids - profile.dailyRewards[date].orEmpty()) {
                val item = content.byRewardId(rid) ?: continue
                ok = ok && account.recordNawafil(date, item, platform.hijriKeyOf(date)) is com.mahyay.core.domain.account.AccountResult.Ok
            }
        }
    }
    if (ok) platform.writePref(PREF_SYNCED_UID, uid)
}
