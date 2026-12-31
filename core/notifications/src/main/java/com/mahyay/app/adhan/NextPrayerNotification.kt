package com.mahyay.app.adhan

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mahyay.core.notifications.R
import java.time.Instant
import java.time.ZoneId

/**
 * إشعار ثابت اختياري (مقفول افتراضياً): الصلاة القادمة ووقتها، وعدّاد تنازلي يحركه النظام نفسه،
 * فلا خدمة ولا تحديث كل دقيقة. يتجدد مرة عند كل صلاة، ومع كل إعادة جدولة (الإعدادات، الوقت، إعادة التشغيل).
 */
object NextPrayerNotification {
    private const val TAG = "NextPrayer"
    const val PREF = "notif.next"
    const val CHANNEL = "next_prayer"
    private const val ID = 7200
    private const val REQUEST = 1401

    fun enabled(context: Context) =
        context.getSharedPreferences(AdhkarReminders.UI_PREFS, Context.MODE_PRIVATE).getString(PREF, null) == "1"

    fun refresh(context: Context, now: Instant = Instant.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (!enabled(context)) {
            pending(context, PendingIntent.FLAG_NO_CREATE)?.let { alarms.cancel(it); it.cancel() }
            NotificationManagerCompat.from(context).cancel(ID)
            return
        }
        val location = AdhanStore(context).effectiveLocation()
        val engine = PrayerTimesEngine.forContext(context)
        val zone = ZoneId.systemDefault()
        val (prayer, at) = AdhanPrayer.entries.map { it to engine.nextOccurrence(it, location, now) }.minBy { it.second }
        // بعد العشاء تُعرض مواقيت الغد، لأن القادمة منها.
        val day = engine.timesFor(location, at.atZone(zone).toLocalDate())
        show(context, prayer, at, AdhanPrayer.entries.joinToString("  ") { "${it.arabicName} ${clock(day.getValue(it), zone)}" }, zone)
        val next = at.toEpochMilli() + 1000
        val op = pending(context, PendingIntent.FLAG_UPDATE_CURRENT)!!
        try {
            if (AdhanScheduler.canScheduleExact(context)) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, op)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, op)
        } catch (_: SecurityException) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, op)
        }
    }

    private fun show(context: Context, prayer: AdhanPrayer, at: Instant, day: String, zone: ZoneId) {
        if (!AdhanNotifications.canPost(context)) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_next), NotificationManager.IMPORTANCE_LOW).apply {
                description = context.getString(R.string.channel_next_desc)
                setShowBadge(false)
            },
        )
        val open = PendingIntent.getActivity(
            context, ID,
            AppIntents.launch(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(context.getString(R.string.next_title, prayer.arabicName, clock(at, zone, period = true)))
            .setContentText(day)
            .setStyle(NotificationCompat.BigTextStyle().bigText(day))
            .setWhen(at.toEpochMilli()).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(ID, n)
        } catch (e: SecurityException) {
            Log.w(TAG, "notification permission missing", e)
        }
    }

    internal fun clock(t: Instant, zone: ZoneId, period: Boolean = false): String {
        val lt = t.atZone(zone).toLocalTime()
        val h = if (lt.hour % 12 == 0) 12 else lt.hour % 12
        val base = "$h:${lt.minute.toString().padStart(2, '0')}".map { if (it in '0'..'9') "٠١٢٣٤٥٦٧٨٩"[it - '0'] else it }.joinToString("")
        return if (period) base + if (lt.hour < 12) " ص" else " م" else base
    }

    private fun pending(context: Context, flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(context, REQUEST, Intent(context, NextPrayerReceiver::class.java), flag or PendingIntent.FLAG_IMMUTABLE)
}

class NextPrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching { NextPrayerNotification.refresh(context) }.onFailure { Log.w("NextPrayer", "refresh", it) }
    }
}
