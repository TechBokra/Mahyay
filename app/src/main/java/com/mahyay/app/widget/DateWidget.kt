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
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.AndroidHijriCalendar
import com.mahyay.app.adhan.AppIntents
import com.mahyay.core.domain.Hijri
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.datetime.toKotlinLocalDate

/** ويدجت التاريخ: اليوم والتاريخ الهجري (بتعديل المستخدم) والميلادي. مستقل عن ويدجت الصلاة، ويتبدّل عند منتصف الليل. */
class DateWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = render(context, manager, ids)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED -> refresh(context)
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context))
    }

    companion object {
        private const val ACTION_REFRESH = "com.mahyay.app.widget.DATE_REFRESH"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DateWidget::class.java))
            if (ids.isNotEmpty()) render(context, manager, ids)
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val hijri = Hijri.forDate(AndroidHijriCalendar, today.toKotlinLocalDate(), AdhanStore(context).hijriOffset)
            val res = context.resources
            fun n(v: Int) = PrayerWidget.arabic(v.toString())

            val views = RemoteViews(context.packageName, R.layout.widget_date)
            val skin = WidgetSkin(context)
            skin.root(views, R.id.d_root)
            skin.highlight(views, R.id.d_hijri_day)
            skin.text(views, R.color.widget_on_accent, R.id.d_hijri_day)
            skin.text(views, R.color.widget_accent, R.id.d_weekday)
            skin.text(views, R.color.widget_text, R.id.d_hijri)
            skin.text(views, R.color.widget_soft, R.id.d_gregorian)
            views.setTextViewText(R.id.d_hijri_day, n(hijri.day))
            views.setTextViewText(R.id.d_weekday, res.getStringArray(R.array.widget_weekdays)[today.dayOfWeek.value - 1])
            views.setTextViewText(R.id.d_hijri, context.getString(R.string.widget_hijri, res.getStringArray(R.array.widget_hijri_months)[hijri.month - 1], n(hijri.year)))
            views.setTextViewText(
                R.id.d_gregorian,
                context.getString(R.string.widget_gregorian, n(today.dayOfMonth), res.getStringArray(R.array.widget_gregorian_months)[today.monthValue - 1], n(today.year)),
            )
            val open = Intent(AppIntents.launch(context)).putExtra(com.mahyay.app.adhan.AdhkarReminders.PREF_OPEN, "calendar")
            views.setOnClickPendingIntent(R.id.d_root, PendingIntent.getActivity(context, 7703, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            manager.updateAppWidget(ids, views)

            // عند منتصف الليل. غير دقيق عمداً؛ والتحديث الدوري كل نصف ساعة احتياط له.
            val midnight = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC, midnight + 1000, refreshIntent(context))
        }

        private fun refreshIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, 7702,
            Intent(context, DateWidget::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
