package com.mahyay.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.mahyay.app.ui.adhan.AdhanScreen
import com.mahyay.app.ui.qibla.QiblaScreen
import com.mahyay.app.ui.theme.MahyayTheme
import com.mahyay.app.ui.today.TodayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MahyayTheme {
                var screen by rememberSaveable { mutableStateOf("today") }
                when (screen) {
                    "adhan" -> {
                        BackHandler { screen = "today" }
                        AdhanScreen(onBack = { screen = "today" }, onOpenQibla = { screen = "qibla" })
                    }
                    "qibla" -> {
                        BackHandler { screen = "adhan" }
                        QiblaScreen(onBack = { screen = "adhan" })
                    }
                    else -> TodayScreen(onOpenAdhan = { screen = "adhan" })
                }
            }
        }
    }
}
