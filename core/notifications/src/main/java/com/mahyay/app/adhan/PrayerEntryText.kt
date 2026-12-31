package com.mahyay.app.adhan

import android.content.Context
import android.util.Log
import com.mahyay.core.domain.tracking.SunanContent

/**
 * النص الموثق في إشعار دخول الوقت: «فضل الصلاة» المعروض في التطبيق نفسه بتخريجه، كما هو بلا اختصار ولا صياغة.
 * آخر نسخة من لوحة الإدارة إن كانت صالحة، وإلا الملف المضمّن. لا نص: null، ويبقى الإشعار كما كان.
 */
object PrayerEntryText {
    private const val PREF_REMOTE = "content.sunan"
    private const val ASSET = "composeResources/com.mahyay.shared.ui.res/files/prayers/sunan.json"

    fun of(context: Context, prayer: AdhanPrayer): String? {
        // قبل فتح القفل بعد إعادة التشغيل لا تُقرأ التفضيلات، والملف المضمّن يُقرأ.
        val remote = if (LockState.isUnlocked(context)) {
            runCatching { context.getSharedPreferences(AdhkarReminders.UI_PREFS, Context.MODE_PRIVATE).getString(PREF_REMOTE, null) }.getOrNull()
        } else {
            null
        }
        return pick(remote, prayer) ?: pick(
            runCatching { context.assets.open(ASSET).bufferedReader().use { it.readText() } }
                .onFailure { Log.w("PrayerEntryText", "bundled text", it) }.getOrNull(),
            prayer,
        )
    }

    internal fun pick(raw: String?, prayer: AdhanPrayer): String? =
        raw?.let { runCatching { SunanContent.parse(it).fadl(prayer.name.lowercase()) }.getOrNull() }?.trim()?.takeIf { it.isNotEmpty() }
}
