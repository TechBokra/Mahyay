package com.mahyay.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.mahyay.app.adhan.AdhkarReminders
import com.mahyay.app.platform.AndroidPlatform
import com.mahyay.shared.ui.MahyayApp

/** الشاشات كلها من الواجهة المشتركة (shared:ui)؛ أندرويد يقدّم المنصة فقط. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeOpen(intent)
        val isDev = resources.getBoolean(R.bool.is_dev_build)
        setContent {
            val platform = remember { AndroidPlatform(this, isDev) }
            MahyayApp(platform)
        }
    }

    // عند العودة للتطبيق (وقد تكون الإعدادات أو الموقع تغيّرت): يُحدَّث الويدجت.
    override fun onPause() {
        super.onPause()
        com.mahyay.app.widget.PrayerWidget.refresh(this)
        com.mahyay.app.widget.DateWidget.refresh(this)
    }

    /** تجربة صوت الأذان لا تستمر بعد مغادرة التطبيق. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) com.mahyay.app.adhan.AdhanPreview.stop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeOpen(intent)
    }

    /** إشعار يطلب شاشة بعينها: تُحفظ في التفضيلات، والواجهة تقرؤها عند الاستئناف. */
    private fun consumeOpen(intent: Intent?) {
        val target = intent?.getStringExtra(AdhkarReminders.PREF_OPEN) ?: return
        getSharedPreferences(AdhkarReminders.UI_PREFS, MODE_PRIVATE).edit().putString(AdhkarReminders.PREF_OPEN, target).apply()
        intent.removeExtra(AdhkarReminders.PREF_OPEN)
    }
}
