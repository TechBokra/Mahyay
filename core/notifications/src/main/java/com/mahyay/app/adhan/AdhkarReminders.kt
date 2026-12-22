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
import com.mahyay.core.domain.AdhkarReminderTime
import com.mahyay.core.domain.PrayerTimesCalculator
import com.mahyay.core.model.GeoPoint as DomainPoint
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import java.time.Instant
import kotlin.time.Instant as KInstant

/**
 * تذكير أذكار الصباح والمساء في الموعد الذي يضبطه المستخدم (الافتراضي: بعد الفجر وبعد العصر بعشرين دقيقة).
 * تقريبي (لا يحتاج إذن المنبّه الدقيق).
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
    enum class Slot(val requestCode: Int, val prefKey: String, val default: AdhkarReminderTime) {
        MORNING(1201, "adhkar.morning", AdhkarReminderTime.MORNING_DEFAULT),
        EVENING(1202, "adhkar.evening", AdhkarReminderTime.EVENING_DEFAULT),
    }

    fun timeFor(context: Context, slot: Slot): AdhkarReminderTime =
        AdhkarReminderTime.decode(context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).getString(slot.prefKey, null), slot.default)

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).getString(PREF_ENABLED, null) == "1"

    fun scheduleAll(context: Context, now: Instant = Instant.now()) {
        val on = enabled(context)
        for (slot in Slot.entries) {
            if (on) schedule(context, slot, now) else cancel(context, slot)
        }
        Log.i(TAG, "scheduleAll enabled=$on")
    }

    /** أقرب موعد بعد [now] حسب ضبط المستخدم، بتوقيت الجهاز كما الأذان. */
    fun nextAt(context: Context, slot: Slot, now: Instant): Instant {
        val store = AdhanStore(context)
        val time = timeFor(context, slot)
        val loc = store.effectiveLocation()
        val calc = PrayerTimesCalculator(AndroidHijriCalendar, PrayerTimesEngine.corrections(context))
        val zone = TimeZone.currentSystemDefault()
        val nowK = KInstant.fromEpochMilliseconds(now.toEpochMilli())
        val today = nowK.toLocalDateTime(zone).date
        for (offset in -1..2) {
            val date = today.plus(offset, DateTimeUnit.DAY)
            val at = time.at(calc.dayTimes(DomainPoint(loc.latitude, loc.longitude), date, store.calcSettings()), zone)
            if (at > nowK) return Instant.ofEpochMilli(at.toEpochMilliseconds())
        }
        error("no adhkar reminder within 3 days")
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
