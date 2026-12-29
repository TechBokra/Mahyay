package com.mahyay.shared.ui

import com.mahyay.core.domain.PrayerMethodsCache
import kotlin.time.Clock

private const val PREF_CHECKED_AT = "config.prayerMethods.checkedAt"
private const val CHECK_EVERY_SECONDS = 6 * 3600L

/**
 * يجلب ملف تصحيحات المواقيت من استضافتنا مرة كل 6 ساعات على الأكثر.
 * يُحفظ فقط إن كان صالحاً وبإصدار جديد، ثم تُعاد جدولة الأذان. أي فشل يُبقي المحفوظ (أو الجدول المدمج).
 */
internal suspend fun refreshPrayerMethods(platform: MahyayPlatform) {
    val now = Clock.System.now().epochSeconds
    val last = platform.readPref(PREF_CHECKED_AT)?.toLongOrNull() ?: 0L
    if (now - last in 0 until CHECK_EVERY_SECONDS) return
    val fetched = runCatching { platform.fetchText(platform.legalBaseUrl + PrayerMethodsCache.PATH) }.getOrNull() ?: return
    platform.writePref(PREF_CHECKED_AT, now.toString())
    if (PrayerMethodsCache.shouldStore(platform.readPref(PrayerMethodsCache.PREF_KEY), fetched)) {
        platform.writePref(PrayerMethodsCache.PREF_KEY, fetched)
        platform.settingsChanged("prayer-methods")
    }
}

internal const val PREF_REMOTE_NAWAFIL = "content.nawafil"
internal const val PREF_REMOTE_SUNAN = "content.sunan"
private const val PREF_CONTENT_CHECKED_AT = "content.tracking.checkedAt"

/**
 * يجلب النوافل والسنن من Firestore (قراءة عامة، بلا كتابة) مرة كل 6 ساعات على الأكثر،
 * حتى تصل تعديلات لوحة إدارة 1.3.1 إلى 2.0. يُحفظ فقط ما يُقرأ صالحاً؛ وأي فشل يُبقي المحفوظ أو الملف المضمّن.
 */
internal suspend fun refreshTrackingContent(platform: MahyayPlatform) {
    val now = Clock.System.now().epochSeconds
    val last = platform.readPref(PREF_CONTENT_CHECKED_AT)?.toLongOrNull() ?: 0L
    if (now - last in 0 until CHECK_EVERY_SECONDS) return
    var any = false
    runCatching {
        val nawafil = com.mahyay.core.domain.tracking.FirestoreRest.nawafilFromRest(platform.fetchText(com.mahyay.core.domain.tracking.FirestoreRest.NAWAFIL_URL))
        if (com.mahyay.core.domain.tracking.NawafilContent.parse(nawafil).items.isNotEmpty()) {
            platform.writePref(PREF_REMOTE_NAWAFIL, nawafil); NawafilCache.content = null; any = true
        }
    }
    runCatching {
        val merged = com.mahyay.core.domain.tracking.FirestoreRest.mergeSunan(SunanCache.bundled(), platform.fetchText(com.mahyay.core.domain.tracking.FirestoreRest.PRAYERS_URL))
        if (com.mahyay.core.domain.tracking.SunanContent.parse(merged).all.isNotEmpty()) {
            platform.writePref(PREF_REMOTE_SUNAN, merged); SunanCache.content = null; any = true
        }
    }
    if (any) platform.writePref(PREF_CONTENT_CHECKED_AT, now.toString())
}

internal const val PREF_REMOTE_ADHKAR = "content.adhkar"
private const val PREF_ADHKAR_CHECKED_AT = "content.adhkar.checkedAt"

/** أذكار لوحة الويب: مستند واحد كل 6 ساعات على الأكثر. لا يُحفظ إلا كتالوج صالح لكل ذكر فيه تخريج. */
internal suspend fun refreshAdhkar(platform: MahyayPlatform) {
    val now = Clock.System.now().epochSeconds
    val last = platform.readPref(PREF_ADHKAR_CHECKED_AT)?.toLongOrNull() ?: 0L
    if (now - last in 0 until CHECK_EVERY_SECONDS) return
    // قبل أول نشر من اللوحة يعود 404: يُسجَّل الفحص كذلك حتى لا يتكرر مع كل فتح.
    platform.writePref(PREF_ADHKAR_CHECKED_AT, now.toString())
    val raw = runCatching { platform.fetchText(com.mahyay.core.domain.tracking.FirestoreRest.ADHKAR_URL) }.getOrNull() ?: return
    val json = com.mahyay.core.domain.tracking.FirestoreRest.adhkarCatalog(raw) ?: return
    if (json == platform.readPref(PREF_REMOTE_ADHKAR) || com.mahyay.core.content.AdhkarCatalog.forDisplayOrNull(json) == null) return
    platform.writePref(PREF_REMOTE_ADHKAR, json)
    AdhkarData.catalog = null
}

internal const val PREF_OCCASIONS = "content.occasions"
private const val PREF_OCCASIONS_CHECKED_AT = "content.occasions.checkedAt"
private const val OCCASIONS_URL = "${com.mahyay.core.domain.tracking.FirestoreRest.BASE}/occasions?pageSize=300"

/** المناسبات من لوحة إدارة 1.3.1: محفوظة على الجهاز، وتُحدَّث كل 6 ساعات على الأكثر (أو فوراً بـ [force]). */
internal object OccasionsCache {
    fun load(platform: MahyayPlatform): List<com.mahyay.core.domain.occasions.Occasion> =
        com.mahyay.core.domain.occasions.Occasions.parse(platform.readPref(PREF_OCCASIONS).orEmpty())
}

/**
 * قراءة عامة عبر REST (بعد قواعد r3)، وإلا قراءة الحساب للمسجّل (قواعد r2 تشترط تسجيل الدخول).
 * يُحفظ ما يُقرأ صالحاً فقط؛ القائمة الفارغة من مصدر ناجح تُحفظ أيضاً (حُذف كل شيء في اللوحة).
 */
internal suspend fun refreshOccasions(platform: MahyayPlatform, force: Boolean = false): Boolean {
    val now = Clock.System.now().epochSeconds
    val last = platform.readPref(PREF_OCCASIONS_CHECKED_AT)?.toLongOrNull() ?: 0L
    if (!force && now - last in 0 until CHECK_EVERY_SECONDS) return false
    val list = runCatching { com.mahyay.core.domain.occasions.Occasions.fromRest(platform.fetchText(OCCASIONS_URL)) }.getOrNull()
        ?: platform.account.loadOccasions()
        ?: return false
    platform.writePref(PREF_OCCASIONS, com.mahyay.core.domain.occasions.Occasions.encode(list))
    platform.writePref(PREF_OCCASIONS_CHECKED_AT, now.toString())
    return true
}
