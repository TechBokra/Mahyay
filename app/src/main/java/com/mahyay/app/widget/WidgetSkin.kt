package com.mahyay.app.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import com.mahyay.app.R

/**
 * مظهر الويدجت = مظهر التطبيق: فاتح أو داكن كما اختار المستخدم، أو «تلقائي» مع الجهاز.
 * في «تلقائي» على أندرويد 12 فأحدث تُرسل أسماء الألوان لا قيمها، فيبدّلها النظام لحظة تبديل الوضع الداكن.
 * وعلى الأقدم تُحسب عند كل تحديث.
 */
internal class WidgetSkin(context: Context) {
    private val mode = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).getString("ui.theme", null)
    private val system = mode != "light" && mode != "dark"
    private val live = system && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    private val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    private val dark = if (system) night else mode == "dark"
    private val themed = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        },
    )

    fun text(views: RemoteViews, color: Int, vararg ids: Int) = ids.forEach {
        if (live && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) views.setColor(it, "setTextColor", color) else views.setTextColor(it, themed.getColor(color))
    }

    fun root(views: RemoteViews, id: Int) = background(views, id, R.drawable.widget_bg, R.drawable.widget_bg_light, R.drawable.widget_bg_dark)
    fun cell(views: RemoteViews, id: Int) = background(views, id, R.drawable.widget_cell, R.drawable.widget_cell_light, R.drawable.widget_cell_dark)
    fun highlight(views: RemoteViews, id: Int) = background(views, id, R.drawable.widget_cell_next, R.drawable.widget_cell_next_light, R.drawable.widget_cell_next_dark)

    private fun background(views: RemoteViews, id: Int, auto: Int, light: Int, night: Int) =
        views.setInt(id, "setBackgroundResource", if (live) auto else if (dark) night else light)

    companion object {
        const val UI_PREFS = "mahyay_ui"

        /** بعد تغيير المظهر من التطبيق. */
        fun refreshAll(context: Context) {
            PrayerWidget.refresh(context)
            DateWidget.refresh(context)
        }
    }
}
