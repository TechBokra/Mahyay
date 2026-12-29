package com.mahyay.app.widget
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.mahyay.app.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TmpRender {
    private fun go(theme: String, tag: String) {
        val c = RuntimeEnvironment.getApplication()
        c.getSharedPreferences("mahyay_ui", Context.MODE_PRIVATE).edit().putString("ui.theme", theme).commit()
        val sh = Shadows.shadowOf(AppWidgetManager.getInstance(c))
        for ((cls, layout, w, h) in listOf(listOf(PrayerWidget::class.java, R.layout.widget_prayer, 680, 320), listOf(DateWidget::class.java, R.layout.widget_date, 680, 170))) {
            @Suppress("UNCHECKED_CAST") val k = cls as Class<out android.appwidget.AppWidgetProvider>
            val id = sh.createWidget(k, layout as Int)
            if (cls == PrayerWidget::class.java) PrayerWidget.refresh(c) else DateWidget.refresh(c)
            val v = sh.getViewFor(id)
            (v.parent as? ViewGroup)?.removeView(v)
            val f = FrameLayout(c); f.addView(v, FrameLayout.LayoutParams(-1, -1))
            fun pass() { f.measure(View.MeasureSpec.makeMeasureSpec(w as Int, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h as Int, View.MeasureSpec.EXACTLY)); f.layout(0, 0, w, h as Int) }
            pass(); org.robolectric.shadows.ShadowLooper.idleMainLooper(); f.requestLayout(); pass()
            val b = Bitmap.createBitmap(w as Int, h as Int, Bitmap.Config.ARGB_8888); f.draw(Canvas(b))
            val o = File("build/reports/tests/testDebugUnitTest"); o.mkdirs()
            FileOutputStream(File(o, "w_${tag}_${k.simpleName}.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    @Test @Config(sdk = [34], qualifiers = "ar-notnight-xhdpi", application = android.app.Application::class) fun light() = go("light", "light")
    @Test @Config(sdk = [34], qualifiers = "ar-notnight-xhdpi", application = android.app.Application::class) fun darkForced() = go("dark", "dark")
    @Test @Config(sdk = [34], qualifiers = "ar-night-xhdpi", application = android.app.Application::class) fun systemNight() = go("system", "sysnight")
    @Test @Config(sdk = [29], qualifiers = "ar-night-xhdpi", application = android.app.Application::class) fun oldNight() = go("system", "old29night")
}
