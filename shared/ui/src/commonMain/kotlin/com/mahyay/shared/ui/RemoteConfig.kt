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
