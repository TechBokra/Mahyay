package com.mahyay.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mahyay.app.adhan.AdhanMode
import com.mahyay.app.adhan.AdhanNotifications
import com.mahyay.app.adhan.AdhanPrayer
import com.mahyay.app.adhan.AdhanScheduler
import com.mahyay.app.adhan.AdhanService
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.LegacyMigration
import com.mahyay.app.adhan.LockState

/**
 * المستقبِل الوحيد لمنبّهات الأذان.
 *
 * الاسم والحزمة والـaction مطابقة حرفيًا لـ 1.3.1
 * (com.mahyay.app.AthanAlarmReceiver / com.mahyay.app.ACTION_PLAY_ATHAN)
 * حتى تنطلق المنبّهات التي ضبطتها النسخة القديمة إلى هذا الكود بعد التحديث،
 * حتى لو لم يفتح المستخدم التطبيق.
 */
class AthanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PLAY_ATHAN) return
        val store = AdhanStore(context)
        val now = System.currentTimeMillis()

        val v2Prayer = AdhanPrayer.fromName(intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER))
        val isTest = intent.getBooleanExtra(AdhanScheduler.EXTRA_TEST, false)
        val legacyId = intent.getIntExtra(LEGACY_EXTRA_NOTIFICATION_ID, -1)
        val prayer = v2Prayer
            ?: AdhanPrayer.fromLegacyId(legacyId)
            ?: AdhanPrayer.fromArabicName(intent.getStringExtra(LEGACY_EXTRA_ARABIC_NAME))
        val source = when {
            isTest -> "test"
            v2Prayer != null -> "v2"
            else -> "legacy:$legacyId"
        }
        Log.i(TAG, "alarm prayer=$prayer source=$source")

        // منبّه قديم وصل قبل أن يعمل التسليم (MY_PACKAGE_REPLACED لم يصل أو تأخر).
        if (v2Prayer == null && !isTest && !store.legacyMigrationDone && LockState.isUnlocked(context)) {
            LegacyMigration.run(context, reason = "legacy-alarm")
        }

        if (prayer == null) return // 9999 أو معرّف غير معروف: لا أذان.

        // منع التكرار: منبّه قديم فات الإلغاء + منبّه جديد لنفس الصلاة.
        if (!isTest && now - store.lastFiredAt(prayer) < AdhanStore.DEDUPE_WINDOW_MS) {
            store.recordSuppressed(prayer, now, source)
            return
        }

        val mode = store.mode(prayer)
        val scheduledAt = intent.getLongExtra(AdhanScheduler.EXTRA_SCHEDULED_AT, 0)

        if (!isTest) {
            // التجدد الذاتي: نفس الصلاة للمرة القادمة، بلا فتح التطبيق.
            AdhanScheduler.scheduleNext(context, prayer, now + 60_000L)
        }

        when (mode) {
            AdhanMode.OFF -> if (!isTest) return
            AdhanMode.SILENT -> {
                AdhanNotifications.showPrayerNotification(context, prayer, AdhanMode.SILENT)
                store.recordFired(prayer, scheduledAt, now, source, played = false)
                return
            }
            else -> Unit
        }

        val started = AdhanService.start(context, prayer, mode, source)
        if (!started) {
            // بلا إذن دقيق أو منعت المنظومة الخدمة الأمامية: إشعار بصوت قناة نوعه (تكبير أو أذان).
            AdhanNotifications.showPrayerNotification(context, prayer, if (mode == AdhanMode.FULL) AdhanMode.FULL else AdhanMode.TAKBIR)
        }
        store.recordFired(prayer, scheduledAt, now, source + if (started) "" else "-fallback", played = started)
    }

    companion object {
        private const val TAG = "AthanAlarmReceiver"
        const val ACTION_PLAY_ATHAN = "com.mahyay.app.ACTION_PLAY_ATHAN"

        // extras كما يرسلها 1.3.1
        const val LEGACY_EXTRA_SOUND_FILE = "soundFile"
        const val LEGACY_EXTRA_ARABIC_NAME = "arabicName"
        const val LEGACY_EXTRA_NOTIFICATION_ID = "notificationId"
    }
}
