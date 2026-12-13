package com.mahyay.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.mahyay.app.platform.AndroidPlatform
import com.mahyay.shared.ui.MahyayApp

/** الشاشات كلها من الواجهة المشتركة (shared:ui)؛ أندرويد يقدّم المنصة فقط. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val isDev = resources.getBoolean(R.bool.is_dev_build)
        setContent {
            val platform = remember { AndroidPlatform(this, isDev) }
            MahyayApp(platform)
        }
    }
}
