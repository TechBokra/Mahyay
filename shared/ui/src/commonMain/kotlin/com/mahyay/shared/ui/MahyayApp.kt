package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private const val PREF_NAV_OPEN = "nav.open"
private val OPENABLE = setOf("adhkar", "khatma", "prayer", "settings")

/** مدخل الواجهة على كل المنصات: الثيم والتنقل بين الشاشات. */
@Composable
fun MahyayApp(platform: MahyayPlatform) {
    MahyayTheme(bundledFont = platform.isWeb) {
        var screen by rememberSaveable { mutableStateOf("today") }
        // شاشة طلبها إشعار (مثل تذكير الأذكار): تُقرأ مرة عند كل استئناف ثم تُمسح.
        val tick = platform.rememberResumeTick()
        LaunchedEffect(tick) { refreshPrayerMethods(platform); refreshTrackingContent(platform) }
        val accountUser by platform.account.user.collectAsState()
        LaunchedEffect(accountUser?.uid) { if (accountUser != null) syncLocalToAccount(platform) }
        LaunchedEffect(tick) {
            platform.readPref(PREF_NAV_OPEN)?.takeIf { it in OPENABLE }?.let { screen = it }
            if (platform.readPref(PREF_NAV_OPEN).orEmpty().isNotEmpty()) platform.writePref(PREF_NAV_OPEN, "")
        }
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
            "settings" -> {
                platform.BackHandler(true) { screen = "today" }
                SettingsScreen(platform, onBack = { screen = "today" }, onOpenAccount = { screen = "account" })
            }
            "goals" -> {
                platform.BackHandler(true) { screen = "today" }
                GoalsScreen(platform, onBack = { screen = "today" })
            }
            "stats" -> {
                platform.BackHandler(true) { screen = "today" }
                StatisticsScreen(platform, onBack = { screen = "today" })
            }
            "account" -> {
                platform.BackHandler(true) { screen = "settings" }
                AccountScreen(platform, onBack = { screen = "settings" })
            }
            "nawafil" -> {
                platform.BackHandler(true) { screen = "today" }
                NawafilScreen(platform, onBack = { screen = "today" })
            }
            "listen" -> {
                platform.BackHandler(true) { screen = "today" }
                ListenScreen(platform, onBack = { screen = "today" })
            }
            else -> TodayScreen(platform, onOpenPrayer = { screen = "prayer" }, onOpenListen = { screen = "listen" }, onOpenMushaf = { screen = "mushaf" }, onOpenHifz = { screen = "hifz" }, onOpenAdhkar = { screen = "adhkar" }, onOpenKhatma = { screen = "khatma" }, onOpenSettings = { screen = "settings" }, onOpenStats = { screen = "stats" }, onOpenGoals = { screen = "goals" }, onOpenNawafil = { screen = "nawafil" })
        }
    }
}
