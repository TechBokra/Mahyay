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
import java.time.Duration
import java.time.Instant

/**
 * تذكير أذكار الصباح بعد الفجر وأذكار المساء بعد العصر بـ [DELAY]. تقريبي (لا يحتاج إذن المنبّه الدقيق).
 * الإعداد يكتبه الواجهة في تفضيلات mahyay_ui بالمفتاح [PREF_ENABLED] ("1" = مفعّل، والافتراضي معطّل).
 * خانتان ثابتتان، فتكرار الجدولة آمن.
 */
object AdhkarReminders {
    private const val TAG = "AdhkarReminders"
    const val UI_PREFS = "mahyay_ui"
    const val PREF_ENABLED = "adhkar.remind"
    const val PREF_OPEN = "nav.open"
    const val CHANNEL = "adhkar_reminders"
    private const val EXTRA_SLOT = "mahyay.v2.adhkarSlot"
    val DELAY: Duration = Duration.ofMinutes(20)

    enum class Slot(val requestCode: Int, val after: AdhanPrayer) {
        MORNING(1201, AdhanPrayer.FAJR),
        EVENING(1202, AdhanPrayer.ASR),
    }

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).getString(PREF_ENABLED, null) == "1"

    fun scheduleAll(context: Context, now: Instant = Instant.now()) {
        val on = enabled(context)
        for (slot in Slot.entries) {
            if (on) schedule(context, slot, now) else cancel(context, slot)
        }
        Log.i(TAG, "scheduleAll enabled=$on")
    }

    /** الموعد القادم: الصلاة التي تلي (now − التأخير)، مضافاً إليها التأخير. */
    fun nextAt(context: Context, slot: Slot, now: Instant): Instant {
        val store = AdhanStore(context)
        val prayerAt = PrayerTimesEngine.forContext(context).nextOccurrence(slot.after, store.effectiveLocation(), now.minus(DELAY))
        return prayerAt.plus(DELAY)
    }

    private fun schedule(context: Context, slot: Slot, now: Instant) {
        val at = nextAt(context, slot, now.plusSeconds(1))
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pending(context, slot, PendingIntent.FLAG_UPDATE_CURRENT)!!)
    }

    private fun cancel(context: Context, slot: Slot) {
        pending(context, slot, PendingIntent.FLAG_NO_CREATE)?.let {
            context.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }

    private fun pending(context: Context, slot: Slot, flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, slot.requestCode,
            Intent(context, AdhkarReminderReceiver::class.java).putExtra(EXTRA_SLOT, slot.name),
            flag or PendingIntent.FLAG_IMMUTABLE,
        )

    fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_adhkar), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.channel_adhkar_desc)
            },
        )
    }

    internal fun onFire(context: Context, intent: Intent) {
        val slot = intent.getStringExtra(EXTRA_SLOT)?.let { runCatching { Slot.valueOf(it) }.getOrNull() } ?: return
        if (!enabled(context)) return
        createChannel(context)
        val open = PendingIntent.getActivity(
            context, slot.requestCode,
            AppIntents.launch(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra(PREF_OPEN, "adhkar"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val title = context.getString(if (slot == Slot.MORNING) R.string.adhkar_remind_morning else R.string.adhkar_remind_evening)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.adhkar_remind_body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            try {
                NotificationManagerCompat.from(context).notify(slot.requestCode, n)
            } catch (e: SecurityException) {
                Log.w(TAG, "notification permission missing", e)
            }
        }
        schedule(context, slot, Instant.now())
    }
}

class AdhkarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = AdhkarReminders.onFire(context, intent)
}
