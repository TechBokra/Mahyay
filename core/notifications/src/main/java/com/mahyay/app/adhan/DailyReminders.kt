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
import com.mahyay.core.domain.AdhkarReminderTime
import com.mahyay.core.domain.PrayerTimesCalculator
import com.mahyay.core.domain.fasting.DayId
import com.mahyay.core.domain.fasting.FastingScheduler
import com.mahyay.core.domain.khatma.Khatma
import com.mahyay.core.domain.khatma.KhatmaStore
import com.mahyay.core.domain.occasions.Occasions
import com.mahyay.core.model.Prayer
import com.mahyay.core.notifications.R
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import java.time.Instant
import com.mahyay.core.model.GeoPoint as DomainPoint
import kotlin.time.Instant as KInstant

/**
 * تذكيرات يومية اختيارية (كلها معطّلة افتراضياً، ويفعّلها المستخدم من شاشة الإشعارات):
 * - مساءً: صيام الغد المسنون (الاثنين والخميس والأيام البيض وعرفة وتاسوعاء وعاشوراء والست من شوال)،
 *   والمناسبات التي حدّدت لها لوحة التحكم «التذكير قبلها بكذا يوماً».
 * - ورد الختمة: ما بقي من ورد اليوم.
 * تقريبية (setAndAllowWhileIdle) كتذكير الأذكار، وخانتان ثابتتان فتكرار الجدولة آمن.
 */
object DailyReminders {
    private const val TAG = "DailyReminders"
    const val PREF_FASTING = "remind.fasting"
    const val PREF_OCCASIONS = "remind.occasions"
    const val PREF_KHATMA = "remind.khatma"
    const val CHANNEL = "daily_reminders"
    private const val PREF_INBOX = "inbox.local"
    private const val EXTRA_SLOT = "mahyay.v2.dailySlot"
    private const val UI_PREFS = AdhkarReminders.UI_PREFS

    enum class Slot(val requestCode: Int, val prefKey: String, val default: AdhkarReminderTime) {
        EVENING(1301, "remind.evening.time", AdhkarReminderTime(Prayer.ISHA, 30, LocalTime(20, 30))),
        KHATMA(1302, "remind.khatma.time", AdhkarReminderTime(Prayer.FAJR, 40, LocalTime(7, 0))),
    }

    private fun prefs(context: Context) = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
    private fun on(context: Context, key: String) = prefs(context).getString(key, null) == "1"
    private fun slotEnabled(context: Context, slot: Slot) = when (slot) {
        Slot.EVENING -> on(context, PREF_FASTING) || on(context, PREF_OCCASIONS)
        Slot.KHATMA -> on(context, PREF_KHATMA)
    }

    fun scheduleAll(context: Context, now: Instant = Instant.now()) {
        for (slot in Slot.entries) if (slotEnabled(context, slot)) schedule(context, slot, now) else cancel(context, slot)
    }

    private fun nextAt(context: Context, slot: Slot, now: Instant): Instant {
        val store = AdhanStore(context)
        val time = AdhkarReminderTime.decode(prefs(context).getString(slot.prefKey, null), slot.default)
        val loc = store.effectiveLocation()
        val calc = PrayerTimesCalculator(AndroidHijriCalendar, PrayerTimesEngine.corrections(context))
        val zone = TimeZone.currentSystemDefault()
        val nowK = KInstant.fromEpochMilliseconds(now.toEpochMilli())
        val today = nowK.toLocalDateTime(zone).date
        for (offset in -1..2) {
            val at = time.at(calc.dayTimes(DomainPoint(loc.latitude, loc.longitude), today.plus(offset, DateTimeUnit.DAY), store.calcSettings()), zone)
            if (at > nowK) return Instant.ofEpochMilli(at.toEpochMilliseconds())
        }
        error("no daily reminder within 3 days")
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
            Intent(context, DailyReminderReceiver::class.java).putExtra(EXTRA_SLOT, slot.name),
            flag or PendingIntent.FLAG_IMMUTABLE,
        )

    fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_daily), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.channel_daily_desc)
            },
        )
    }

    private fun dayName(context: Context, id: DayId): String? = when (id) {
        DayId.MONDAY -> R.string.fast_monday
        DayId.THURSDAY -> R.string.fast_thursday
        DayId.WHITE_DAYS -> R.string.fast_white_days
        DayId.ARAFAH -> R.string.fast_arafah
        DayId.TASUA -> R.string.fast_tasua
        DayId.ASHURA -> R.string.fast_ashura
        DayId.SIX_SHAWWAL -> R.string.fast_six_shawwal
        else -> null // رمضان والعيدان والتشريق ليست تذكير صيام تطوع
    }?.let(context::getString)

    internal fun onFire(context: Context, intent: Intent) {
        val slot = intent.getStringExtra(EXTRA_SLOT)?.let { runCatching { Slot.valueOf(it) }.getOrNull() } ?: return
        createChannel(context)
        val zone = TimeZone.currentSystemDefault()
        val today = kotlin.time.Clock.System.now().toLocalDateTime(zone).date
        val store = AdhanStore(context)
        runCatching {
            when (slot) {
                Slot.EVENING -> {
                    if (on(context, PREF_FASTING)) {
                        val tomorrow = today.plus(1, DateTimeUnit.DAY)
                        val names = FastingScheduler(AndroidHijriCalendar, store.hijriOffset)
                            .reminders(tomorrow, tomorrow.plus(1, DateTimeUnit.DAY))
                            .flatMap { it.ids }.mapNotNull { dayName(context, it) }.distinct()
                        if (names.isNotEmpty()) {
                            notify(context, 1311, context.getString(R.string.fast_tomorrow_title), names.joinToString("، "), "calendar")
                        }
                        // قضاء رمضان: إن كان الغد من المواعيد المقترحة في خطة المستخدم.
                        com.mahyay.core.domain.fasting.QadaPlan.decode(prefs(context).getString("qada.state", null))?.takeIf { it.remaining > 0 }?.let { plan ->
                            val s = plan.schedule({ d -> FastingScheduler(AndroidHijriCalendar, store.hijriOffset, com.mahyay.core.domain.fasting.FastingSettings(automaticDays = d)) }, tomorrow)
                            if (s.dates.firstOrNull() == tomorrow) notify(context, 1313, context.getString(R.string.qada_tomorrow_title), context.getString(R.string.qada_tomorrow_body, plan.remaining), "qada")
                        }
                    }
                    if (on(context, PREF_OCCASIONS)) {
                        val list = Occasions.parse(prefs(context).getString("content.occasions", null).orEmpty())
                        Occasions.upcoming(list, today, AndroidHijriCalendar, store.hijriOffset)
                            .filter { u -> u.occasion.remindDaysBefore?.let { u.daysLeft == it.coerceAtLeast(1) } == true }
                            .forEachIndexed { i, u ->
                                val title = if (u.daysLeft == 1) context.getString(R.string.occasion_tomorrow, u.occasion.name)
                                else context.resources.getQuantityString(R.plurals.occasion_in_days, u.daysLeft, u.daysLeft, u.occasion.name)
                                notify(context, 1320 + i, title, u.occasion.description.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().trim(), "calendar")
                            }
                    }
                }
                Slot.KHATMA -> if (on(context, PREF_KHATMA)) {
                    KhatmaStore.decode(prefs(context).getString("khatma.state", null))?.let { state ->
                        val t = Khatma.today(state, today)
                        if (!t.finished && t.leftToday > 0) {
                            val first = t.pages.drop(t.readToday).firstOrNull() ?: t.pages.firstOrNull()
                            notify(context, 1312, context.getString(R.string.khatma_remind_title), context.resources.getQuantityString(R.plurals.khatma_remind_body, t.leftToday, t.leftToday, state.label(first ?: 1)), "khatma")
                        }
                    }
                }
            }
        }.onFailure { Log.w(TAG, "onFire $slot", it) }
        if (slotEnabled(context, slot)) schedule(context, slot, Instant.now())
    }

    /** نسخة في صندوق الإشعارات داخل التطبيق، ولو كانت إشعارات النظام مقفولة. */
    private fun keep(context: Context, id: Int, title: String, body: String, open: String) {
        val now = System.currentTimeMillis()
        val item = com.mahyay.core.domain.inbox.InboxItem("local-$id-${now / 86_400_000}", title, body, now, com.mahyay.core.domain.inbox.InboxItem.REMINDER, open)
        val p = prefs(context)
        p.edit().putString(PREF_INBOX, com.mahyay.core.domain.inbox.Inbox.add(p.getString(PREF_INBOX, null), item)).apply()
    }

    private fun notify(context: Context, id: Int, title: String, body: String, open: String) {
        keep(context, id, title, body, open)
        val tap = PendingIntent.getActivity(
            context, id,
            AppIntents.launch(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(AdhkarReminders.PREF_OPEN, open),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (e: SecurityException) {
            Log.w(TAG, "notification permission missing", e)
        }
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = DailyReminders.onFire(context, intent)
}
