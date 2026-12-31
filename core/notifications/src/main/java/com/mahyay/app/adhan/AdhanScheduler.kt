package com.mahyay.app.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.time.Instant

/**
 * الجدولة: دالة واحدة تُستدعى من أي سبب. لكل صلاة خانة ثابتة تحمل موعدها
 * القادم، فتكرار الاستدعاء آمن ولا يضيف منبّهات.
 */
object AdhanScheduler {
    private const val TAG = "AdhanScheduler"

    const val EXTRA_PRAYER = "mahyay.v2.prayer"
    const val EXTRA_SCHEDULED_AT = "mahyay.v2.scheduledAt"
    const val EXTRA_TEST = "mahyay.v2.test"
    const val TEST_REQUEST_CODE = 1099

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    fun scheduleAll(context: Context, reason: String, now: Instant = Instant.now()) {
        val store = AdhanStore(context)
        val engine = PrayerTimesEngine.forContext(context)
        val location = store.effectiveLocation()
        for (prayer in AdhanPrayer.entries) {
            if (store.mode(prayer) == AdhanMode.OFF) {
                cancel(context, prayer)
                store.clearScheduled(prayer)
                continue
            }
            val at = engine.nextOccurrence(prayer, location, now)
            schedule(context, prayer, at.toEpochMilli(), store)
        }
        runCatching { AdhkarReminders.scheduleAll(context, now) }.onFailure { Log.w(TAG, "adhkar reminders", it) }
        runCatching { DailyReminders.scheduleAll(context, now) }.onFailure { Log.w(TAG, "daily reminders", it) }
        runCatching { AfterPrayerReminder.schedule(context, now) }.onFailure { Log.w(TAG, "after prayer", it) }
        runCatching { NextPrayerNotification.refresh(context, now) }.onFailure { Log.w(TAG, "next prayer", it) }
        store.lastScheduleReason = reason
        store.lastScheduleAtMillis = now.toEpochMilli()
        Log.i(TAG, "scheduleAll reason=$reason exact=${canScheduleExact(context)}")
    }

    /** يضبط صلاة واحدة لموعدها القادم بعد [afterMillis]. يُستدعى من المستقبِل بعد كل أذان. */
    fun scheduleNext(context: Context, prayer: AdhanPrayer, afterMillis: Long) {
        val store = AdhanStore(context)
        if (store.mode(prayer) == AdhanMode.OFF) return
        val at = PrayerTimesEngine.forContext(context).nextOccurrence(prayer, store.effectiveLocation(), Instant.ofEpochMilli(afterMillis))
        schedule(context, prayer, at.toEpochMilli(), store)
    }

    private fun schedule(context: Context, prayer: AdhanPrayer, atMillis: Long, store: AdhanStore) {
        val am = context.getSystemService(AlarmManager::class.java)
        val operation = alarmPendingIntent(context, prayer, atMillis)
        val exact = canScheduleExact(context)
        try {
            if (exact) {
                // مسار واحد: setAlarmClock (لا يؤخره Doze، ويُظهر أيقونة منبّه كما في 1.3.1).
                am.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, showAppPendingIntent(context)), operation)
            } else {
                // بلا إذن دقيق: موعد تقريبي، والمستقبِل يُظهر إشعارًا بدل الخدمة الأمامية.
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
            }
            store.setScheduled(prayer, atMillis, exact)
        } catch (e: SecurityException) {
            // سُحب الإذن بين الفحص والضبط.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
            store.setScheduled(prayer, atMillis, false)
            Log.w(TAG, "exact alarm denied while scheduling $prayer", e)
        }
    }

    fun cancel(context: Context, prayer: AdhanPrayer) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, prayer.slotRequestCode, baseIntent(context),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi); pi.cancel()
        }
    }

    /** «جرّب الأذان بعد دقيقة» — نفس المسار الحقيقي من المنبّه إلى الخدمة. */
    fun scheduleTest(context: Context, prayer: AdhanPrayer, delayMillis: Long = 60_000L): Boolean {
        val am = context.getSystemService(AlarmManager::class.java)
        val at = System.currentTimeMillis() + delayMillis
        val intent = baseIntent(context)
            .putExtra(EXTRA_PRAYER, prayer.name)
            .putExtra(EXTRA_SCHEDULED_AT, at)
            .putExtra(EXTRA_TEST, true)
        val pi = PendingIntent.getBroadcast(
            context, TEST_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return try {
            if (canScheduleExact(context)) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(at, showAppPendingIntent(context)), pi)
                true
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                false
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            false
        }
    }

    private fun baseIntent(context: Context) =
        AppIntents.athanAlarm(context)

    private fun alarmPendingIntent(context: Context, prayer: AdhanPrayer, atMillis: Long): PendingIntent {
        val intent = baseIntent(context)
            .putExtra(EXTRA_PRAYER, prayer.name)
            .putExtra(EXTRA_SCHEDULED_AT, atMillis)
        return PendingIntent.getBroadcast(
            context, prayer.slotRequestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun showAppPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 0,
            AppIntents.launch(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
}
