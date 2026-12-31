package com.mahyay.app.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mahyay.core.domain.tracking.ExcusedDays
import com.mahyay.core.notifications.R
import kotlinx.datetime.toKotlinLocalDate
import java.time.Instant
import java.time.ZoneId

/**
 * تذكير اختياري (مقفول افتراضياً) بالأذكار بعد كل صلاة، بعد الأذان بدقائق يختارها المستخدم.
 * منبّه واحد للموعد القادم، تقريبي كبقية التذكيرات، ويضبط ما بعده حين ينطلق.
 */
object AfterPrayerReminder {
    private const val TAG = "AfterPrayer"
    const val PREF = "adhkar.after"
    const val PREF_MINUTES = "adhkar.after.min"
    const val DEFAULT_MINUTES = 25
    const val OPEN = "adhkar-after"
    private const val REQUEST = 1203
    private const val EXTRA_PRAYER = "prayer"
    private const val EXTRA_AT = "at"

    /** تأخر أكثر من هذا (الهاتف كان مغلقاً مثلاً): لا يُعرض. */
    internal const val MAX_LATE_MS = 45 * 60_000L

    private fun prefs(context: Context) = context.getSharedPreferences(AdhkarReminders.UI_PREFS, Context.MODE_PRIVATE)
    private fun enabled(context: Context) = prefs(context).getString(PREF, null) == "1"

    internal fun minutes(raw: String?): Long = (raw?.toIntOrNull()?.takeIf { it in 5..90 } ?: DEFAULT_MINUTES).toLong()

    /** أقرب «صلاة + دقائق» بعد [now]. قد يكون لصلاة دخل وقتها ولم يحن تذكيرها. */
    internal fun next(now: Instant, minutes: Long, nextAdhan: (AdhanPrayer, Instant) -> Instant): Pair<AdhanPrayer, Instant> =
        AdhanPrayer.entries.map { it to nextAdhan(it, now.minusSeconds(minutes * 60)).plusSeconds(minutes * 60) }.minBy { it.second }

    fun schedule(context: Context, now: Instant = Instant.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (!enabled(context)) {
            pending(context, null, PendingIntent.FLAG_NO_CREATE)?.let { alarms.cancel(it); it.cancel() }
            return
        }
        val location = AdhanStore(context).effectiveLocation()
        val engine = PrayerTimesEngine.forContext(context)
        val next = next(now, minutes(prefs(context).getString(PREF_MINUTES, null))) { p, after -> engine.nextOccurrence(p, location, after) }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.second.toEpochMilli(), pending(context, next, PendingIntent.FLAG_UPDATE_CURRENT)!!)
        Log.i(TAG, "next ${next.first} at ${next.second}")
    }

    private fun pending(context: Context, next: Pair<AdhanPrayer, Instant>?, flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, REQUEST,
            Intent(context, AfterPrayerReceiver::class.java).apply {
                next?.let { putExtra(EXTRA_PRAYER, it.first.name); putExtra(EXTRA_AT, it.second.toEpochMilli()) }
            },
            flag or PendingIntent.FLAG_IMMUTABLE,
        )

    /** في أيام العذر التي علّمتها المرأة على جهازها لا تذكير بما بعد الصلاة. */
    private fun excused(context: Context, at: Instant): Boolean =
        prefs(context).getString("profile.who", null) == "woman" &&
            at.atZone(ZoneId.systemDefault()).toLocalDate().toKotlinLocalDate() in ExcusedDays.decode(prefs(context).getString("women.excused", null))

    internal fun onFire(context: Context, intent: Intent) {
        if (!enabled(context)) return
        val now = Instant.now()
        val prayer = AdhanPrayer.fromName(intent.getStringExtra(EXTRA_PRAYER))
        val at = Instant.ofEpochMilli(intent.getLongExtra(EXTRA_AT, 0))
        if (prayer != null && now.toEpochMilli() - at.toEpochMilli() in 0..MAX_LATE_MS && !excused(context, at)) show(context, prayer)
        schedule(context, now.plusSeconds(1))
    }

    private fun show(context: Context, prayer: AdhanPrayer) {
        if (!AdhanNotifications.canPost(context)) return
        AdhkarReminders.createChannel(context)
        val open = PendingIntent.getActivity(
            context, REQUEST,
            AppIntents.launch(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(AdhkarReminders.PREF_OPEN, OPEN),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, AdhkarReminders.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(context.getString(R.string.adhkar_after_title, prayer.arabicName))
            .setContentText(context.getString(R.string.adhkar_remind_body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setTimeoutAfter(60 * 60_000L)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(REQUEST, n)
        } catch (e: SecurityException) {
            Log.w(TAG, "notification permission missing", e)
        }
    }
}

class AfterPrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching { AfterPrayerReminder.onFire(context, intent) }.onFailure { Log.w("AfterPrayer", "fire", it) }
    }
}
