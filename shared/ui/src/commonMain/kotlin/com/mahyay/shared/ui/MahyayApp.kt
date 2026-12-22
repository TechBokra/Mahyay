package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** مدخل الواجهة على كل المنصات: الثيم والتنقل بين الشاشات. */
@Composable
fun MahyayApp(platform: MahyayPlatform) {
    MahyayTheme(bundledFont = platform.isWeb) {
        var screen by rememberSaveable { mutableStateOf("today") }
        when (screen) {
            "prayer" -> {
                platform.BackHandler(true) { screen = "today" }
                PrayerScreen(platform, onBack = { screen = "today" }, onOpenQibla = { screen = "qibla" })
            }
            "qibla" -> {
                platform.BackHandler(true) { screen = "prayer" }
                QiblaScreen(platform, onBack = { screen = "prayer" })
            }
            "mushaf" -> {
                platform.BackHandler(true) { screen = "today" }
                MushafScreen(platform, onBack = { screen = "today" })
            }
            "adhkar" -> {
                platform.BackHandler(true) { screen = "today" }
                AdhkarScreen(platform, onBack = { screen = "today" })
            }
            "hifz" -> {
                platform.BackHandler(true) { screen = "today" }
                HifzScreen(platform, onBack = { screen = "today" })
            }
            "khatma" -> {
                platform.BackHandler(true) { screen = "today" }
                KhatmaScreen(platform, onBack = { screen = "today" }, onOpenMushaf = { screen = "mushaf" })
            }
            "listen" -> {
                platform.BackHandler(true) { screen = "today" }
                ListenScreen(platform, onBack = { screen = "today" })
            }
            else -> TodayScreen(platform, onOpenPrayer = { screen = "prayer" }, onOpenListen = { screen = "listen" }, onOpenMushaf = { screen = "mushaf" }, onOpenHifz = { screen = "hifz" }, onOpenAdhkar = { screen = "adhkar" }, onOpenKhatma = { screen = "khatma" })
        }
    }
}
