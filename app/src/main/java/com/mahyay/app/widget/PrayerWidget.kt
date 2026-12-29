package com.mahyay.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.mahyay.app.R
import com.mahyay.app.adhan.AdhanPrayer
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.AppIntents
import com.mahyay.app.adhan.PrayerTimesEngine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * ويدجت الشاشة الرئيسية: الصلاة القادمة ووقتها، ومواقيت اليوم الخمسة.
 * يحسب المواقيت محلياً بإعدادات المستخدم نفسها (لا إنترنت)، ويضبط تحديثاً عند الصلاة القادمة.
 */
class PrayerWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        render(context, manager, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED -> refresh(context)
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context))
    }

    private class Row(val prayer: AdhanPrayer, val timeId: Int, val labelId: Int, val cellId: Int)

    companion object {
        private const val ACTION_REFRESH = "com.mahyay.app.widget.REFRESH"
        private val ROWS = listOf(
            Row(AdhanPrayer.FAJR, R.id.w_fajr, R.id.w_fajr_label, R.id.w_fajr_cell),
            Row(AdhanPrayer.DHUHR, R.id.w_dhuhr, R.id.w_dhuhr_label, R.id.w_dhuhr_cell),
            Row(AdhanPrayer.ASR, R.id.w_asr, R.id.w_asr_label, R.id.w_asr_cell),
            Row(AdhanPrayer.MAGHRIB, R.id.w_maghrib, R.id.w_maghrib_label, R.id.w_maghrib_cell),
            Row(AdhanPrayer.ISHA, R.id.w_isha, R.id.w_isha_label, R.id.w_isha_cell),
        )

        /** يعيد رسم كل نسخ الويدجت (من التطبيق عند تغيّر الإعدادات، ومن المنبّه عند كل صلاة). */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidget::class.java))
            if (ids.isNotEmpty()) render(context, manager, ids)
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val zone = ZoneId.systemDefault()
            val now = Instant.now()
            val store = AdhanStore(context)
            val engine = PrayerTimesEngine.forContext(context)
            val location = store.effectiveLocation()
            val today = runCatching { engine.timesFor(location, LocalDate.now(zone)) }.getOrNull()
            val next = runCatching {
                AdhanPrayer.entries.map { it to engine.nextOccurrence(it, location, now) }.minBy { it.second }
            }.getOrNull()

            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            val skin = WidgetSkin(context)
            skin.root(views, R.id.w_root)
            skin.text(views, R.color.widget_text, R.id.w_next_name)
            skin.text(views, R.color.widget_soft, R.id.w_next_title, R.id.w_next_left)
            skin.text(views, R.color.widget_accent, R.id.w_next_time)
            if (next != null) {
                views.setTextViewText(R.id.w_next_name, next.first.arabicName)
                views.setTextViewText(R.id.w_next_time, clock(next.second, zone))
                val minutes = ((next.second.epochSecond - now.epochSecond) / 60).coerceAtLeast(0)
                views.setTextViewText(R.id.w_next_left, context.getString(R.string.widget_left, remaining(context, minutes)))
            }
            ROWS.forEach { r ->
                views.setTextViewText(r.labelId, r.prayer.arabicName)
                views.setTextViewText(r.timeId, today?.get(r.prayer)?.let { clock(it, zone, withPeriod = false) } ?: "—")
                // الصلاة القادمة في خانة بلون بارز كاملة، فتُرى من بعيد.
                val highlight = next?.first == r.prayer
                if (highlight) skin.highlight(views, r.cellId) else skin.cell(views, r.cellId)
                skin.text(views, if (highlight) R.color.widget_on_accent else R.color.widget_text, r.timeId)
                skin.text(views, if (highlight) R.color.widget_on_accent_soft else R.color.widget_soft, r.labelId)
            }
            val open = PendingIntent.getActivity(context, 0, AppIntents.launch(context), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            views.setOnClickPendingIntent(R.id.w_root, open)
            manager.updateAppWidget(ids, views)

            // التحديث التالي: عند الصلاة القادمة، وكل ربع ساعة على الأكثر لعدّاد «باقٍ». غير دقيق عمداً (لا يحتاج إذن التنبيه الدقيق).
            val nextAt = minOf(next?.second?.toEpochMilli() ?: Long.MAX_VALUE, now.toEpochMilli() + 15 * 60_000L)
            context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, nextAt + 1000, refreshIntent(context))
        }

        private fun refreshIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context, 7701,
                Intent(context, PrayerWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        internal fun arabic(s: String) = s.map { if (it in '0'..'9') "٠١٢٣٤٥٦٧٨٩"[it - '0'] else it }.joinToString("")

        private fun clock(t: Instant, zone: ZoneId, withPeriod: Boolean = true): String {
            val lt = t.atZone(zone).toLocalTime()
            val h = if (lt.hour % 12 == 0) 12 else lt.hour % 12
            val base = arabic("$h:${lt.minute.toString().padStart(2, '0')}")
            return if (withPeriod) base + if (lt.hour < 12) " ص" else " م" else base
        }

        private fun remaining(context: Context, minutes: Long): String {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h == 0L -> context.getString(R.string.widget_minutes, arabic(m.toString()))
                m == 0L -> context.getString(R.string.widget_hours, arabic(h.toString()))
                else -> context.getString(R.string.widget_hours_minutes, arabic(h.toString()), arabic(m.toString()))
            }
        }
    }
}
