package com.mahyay.shared.ui

import com.mahyay.core.content.AdhkarSection
import androidx.compose.foundation.layout.Box
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.exit_press_again
import com.mahyay.shared.ui.res.ic_beads
import com.mahyay.shared.ui.res.nav_adhkar
import com.mahyay.shared.ui.res.ic_target
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.ic_home
import com.mahyay.shared.ui.res.ic_more
import com.mahyay.shared.ui.res.ic_mosque
import com.mahyay.shared.ui.res.nav_more
import com.mahyay.shared.ui.res.nav_prayer
import com.mahyay.shared.ui.res.nav_quran
import com.mahyay.shared.ui.res.nav_today
import com.mahyay.shared.ui.res.nav_worship
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource

private const val PREF_NAV_OPEN = "nav.open"

/** تذكير ما بعد الصلاة (AfterPrayerReminder.OPEN) يفتح بابه مباشرة. */
private const val ADHKAR_AFTER = "adhkar-after"
private val OPENABLE = setOf("inbox", "adhkar", ADHKAR_AFTER, "khatma", "prayer", "settings", "calendar", "qada")

/** أقسام الشريط السفلي الخمسة. */
private enum class Tab(val route: String, val label: StringResource, val icon: DrawableResource) {
    TODAY("today", Res.string.nav_today, Res.drawable.ic_home),
    QURAN("quran", Res.string.nav_quran, Res.drawable.ic_book),
    PRAYER("prayer", Res.string.nav_prayer, Res.drawable.ic_mosque),
    ADHKAR("adhkar", Res.string.nav_adhkar, Res.drawable.ic_beads),
    WORSHIP("worship", Res.string.nav_worship, Res.drawable.ic_target),
    MORE("more", Res.string.nav_more, Res.drawable.ic_more),
}

/**
 * مدخل الواجهة على كل المنصات: الثيم، وشريط الأقسام الخمسة، والشاشات الفرعية فوقه.
 * الشاشة الفرعية (المصحف، الأذكار…) تملأ الشاشة، والرجوع منها يعيد إلى القسم الذي فُتحت منه.
 */
@Composable
fun MahyayApp(platform: MahyayPlatform) {
    if (ThemeMode.mode == null) ThemeMode.mode = platform.readPref(ThemeMode.PREF_THEME) ?: "system"
    val dark = resolveDark(ThemeMode.mode)
    LaunchedEffect(dark) { platform.themeApplied(dark) }
    MahyayTheme(bundledFont = platform.isWeb, darkTheme = dark) {
        var tab by rememberSaveable { mutableStateOf(Tab.TODAY.route) }
        var screen by rememberSaveable { mutableStateOf<String?>(null) }
        // شاشة فرعية تُفتح من شاشة فرعية أخرى (الحساب من الإعدادات، القبلة من الصلاة) ترجع إليها.
        // مكدس الرجوع بين الشاشات الفرعية (مفصول بفاصلة ليُحفظ مع rememberSaveable).
        var parent by rememberSaveable { mutableStateOf("") }
        var adhkarSection by remember { mutableStateOf<AdhkarSection?>(null) }
        val tick = platform.rememberResumeTick()
        LaunchedEffect(tick) { refreshPrayerMethods(platform); refreshTrackingContent(platform); refreshAdhkar(platform); refreshOccasions(platform) }
        LaunchedEffect(tick) { refreshInbox(platform) }
        val accountUser by platform.account.user.collectAsState()
        LaunchedEffect(accountUser?.uid) { if (accountUser != null) { syncLocalToAccount(platform); refreshOccasions(platform, force = true) } }
        DeviceSyncEffect(platform, accountUser?.uid, tick)
        // شاشة طلبها إشعار (مثل تذكير الأذكار): تُقرأ مرة عند كل استئناف ثم تُمسح.
        LaunchedEffect(tick) {
            platform.readPref(PREF_NAV_OPEN)?.takeIf { it in OPENABLE }?.let { target ->
                when (target) {
                    "prayer" -> { tab = Tab.PRAYER.route; screen = null }
                    "adhkar" -> { tab = Tab.ADHKAR.route; screen = null }
                    ADHKAR_AFTER -> { tab = Tab.ADHKAR.route; screen = null; adhkarSection = AdhkarSection.AFTER_PRAYER }
                    else -> { screen = target; parent = "" }
                }
            }
            if (platform.readPref(PREF_NAV_OPEN).orEmpty().isNotEmpty()) platform.writePref(PREF_NAV_OPEN, "")
        }
        // أول فتح (ولو كان ترقية): من أنت؟ وحساب أو ضيف. ثم للطفل واجهته.
        var ready by remember { mutableStateOf(onboarded(platform)) }
        if (!ready) {
            Onboarding(platform) { ready = true }
            return@MahyayTheme
        }
        if (platform.kidsMode && Who.get(platform) == Who.CHILD) {
            KidsApp(platform, requested = tab) { tab = Tab.TODAY.route }
            return@MahyayTheme
        }
        // «عباداتي» قسم في الشريط: الأهداف والنوافل والإحصائيات تفتحه على القسم المطلوب.
        var worshipTab by rememberSaveable { mutableStateOf(0) }
        fun open(target: String) {
            when (target) {
                "goals", "nawafil", "stats" -> {
                    worshipTab = when (target) { "goals" -> 0; "nawafil" -> 1; else -> 2 }
                    parent = ""; screen = null; tab = Tab.WORSHIP.route
                }
                else -> { parent = ""; screen = target }
            }
        }
        fun openFrom(target: String) { screen?.let { parent = if (parent.isEmpty()) it else "$parent,$it" }; screen = target }
        fun back() {
            val stack = parent.split(',').filter { it.isNotEmpty() }
            screen = stack.lastOrNull()
            parent = stack.dropLast(1).joinToString(",")
        }

        val current = screen
        // الخروج بضغطتين متتاليتين على «رجوع» من «اليوم»؛ الأولى تُظهر تنبيهاً قصيراً.
        val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
        val exitHint = stringResource(Res.string.exit_press_again)
        var exitArmed by remember { mutableStateOf(false) }
        val navScope = androidx.compose.runtime.rememberCoroutineScope()
        fun selectTab(route: String) { screen = null; parent = ""; tab = route }
        if (current != null) {
            platform.BackHandler(true) { back() }
            // الشاشات الفرعية تُبقي الشريط السفلي ظاهراً: «اليوم» وبقية الأقسام بلمسة من أي مكان. المصحف وحده بملء الشاشة.
            val withBar = current != "mushaf"
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = { if (withBar) MahyayNavBar(tab, ::selectTab) },
            ) { barPadding ->
            Box(Modifier.padding(barPadding).consumeWindowInsets(barPadding)) {
            androidx.compose.runtime.key(DeviceSync.version) { when (current) {
                "qibla" -> QiblaScreen(platform, onBack = ::back)
                "mushaf" -> MushafScreen(platform, onBack = ::back)
                "adhkar" -> AdhkarScreen(platform, onBack = ::back)
                "hifz" -> HifzScreen(platform, onBack = ::back)
                "khatma" -> KhatmaScreen(platform, onBack = ::back, onOpenMushaf = { openFrom("mushaf") })
                "settings" -> SettingsScreen(platform, onBack = ::back, onOpenAccount = { openFrom("account") }, onOpenPrayerSettings = { openFrom("prayer-settings") })
                "mushaf-settings" -> MushafSettingsScreen(platform, onBack = ::back)
                "prayer-settings" -> PrayerSettingsScreen(platform, onBack = ::back)
                "qada" -> QadaScreen(platform, onBack = ::back)
                "quran-search" -> QuranSearchScreen(platform, onBack = ::back, onOpenMushaf = { openFrom("mushaf") })
                "settings-hub" -> SettingsHubScreen(
                    platform, onBack = ::back,
                    onOpenAccount = { openFrom("account") },
                    onOpenNotifications = { openFrom("notifications") },
                    onOpenPrayerSettings = { openFrom("prayer-settings") },
                    onOpenReminders = { openFrom("settings") },
                    onOpenMushafSettings = { openFrom("mushaf-settings") },
                )
                "account" -> AccountScreen(platform, onBack = ::back)
                "palm" -> PalmScreen(platform, onBack = ::back, onOpenGoals = { open("goals") }, onOpenPrayer = { selectTab(Tab.PRAYER.route) }, onOpenAccount = { openFrom("account") })
                "listen" -> ListenScreen(platform, onBack = ::back)
                "calendar" -> CalendarScreen(platform, onBack = ::back)
                "privacy" -> LegalScreen(terms = false, onBack = ::back)
                "terms" -> LegalScreen(terms = true, onBack = ::back)
                "dev-message" -> DeveloperMessageScreen(onBack = ::back, onOpenHadith = { openFrom("hadith") })
                "hadith" -> HadithCollectionScreen(onBack = ::back)
                "report" -> ReportScreen(platform, onBack = ::back)
                "faq" -> FaqScreen(platform, onBack = ::back, onOpenReport = { openFrom("report") })
                "inbox" -> InboxScreen(
                    platform, onBack = ::back, onOpenSettings = { openFrom("notifications") },
                    onOpen = { t -> when (t) { "adhkar" -> selectTab(Tab.ADHKAR.route); "prayer" -> selectTab(Tab.PRAYER.route); in OPENABLE -> openFrom(t) } },
                )
                "notifications" -> NotificationsScreen(
                    platform, onBack = ::back,
                    onOpenPrayerSettings = { openFrom("prayer-settings") },
                    onOpenReminderTimes = { openFrom("settings") },
                    onOpenAdhkar = { screen = null; parent = ""; tab = Tab.ADHKAR.route },
                )
                else -> LaunchedEffect(current) { screen = null }
            } }
            }
            }
            return@MahyayTheme
        }

        platform.BackHandler(tab != Tab.TODAY.route) { tab = Tab.TODAY.route }
        platform.BackHandler(tab == Tab.TODAY.route && !exitArmed && !platform.isWeb) {
            exitArmed = true
            navScope.launch {
                launch { snackbar.showSnackbar(exitHint, duration = androidx.compose.material3.SnackbarDuration.Short) }
                kotlinx.coroutines.delay(2000)
                snackbar.currentSnackbarData?.dismiss()
                exitArmed = false
            }
        }
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = { MahyayNavBar(tab) { tab = it } },
            snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                androidx.compose.runtime.key(DeviceSync.version) { when (tab) {
                    Tab.QURAN.route -> QuranHub(
                        platform,
                        onOpenMushaf = { open("mushaf") },
                        onOpenListen = { open("listen") },
                        onOpenHifz = { open("hifz") },
                        onOpenKhatma = { open("khatma") },
                        onOpenSearch = { open("quran-search") },
                    )
                    Tab.PRAYER.route -> PrayerScreen(platform, onBack = null, onOpenQibla = { open("qibla") }, onOpenSettings = { open("prayer-settings") }, onOpenNawafil = { open("nawafil") }, onOpenQada = { open("qada") }, onOpenHadith = { open("hadith") })
                    Tab.ADHKAR.route -> AdhkarScreen(platform, onBack = null, openSection = adhkarSection) { adhkarSection = null }
                    Tab.WORSHIP.route -> androidx.compose.runtime.key(worshipTab) { WorshipHubScreen(platform, onBack = null, initialTab = worshipTab, onOpenPalm = { open("palm") }) }
                    Tab.MORE.route -> MoreHub(
                        platform,
                        onOpenAccount = { open("account") },
                        onOpenSettings = { open("settings") },
                        onOpenCalendar = { open("calendar") },
                        onOpenLegal = { terms -> open(if (terms) "terms" else "privacy") },
                        onOpenDevMessage = { open("dev-message") },
                        onOpenPrayerSettings = { open("prayer-settings") },
                        onOpenNawafil = { open("nawafil") },
                        onOpenGoals = { open("goals") },
                        onOpenStats = { open("stats") },
                        onOpenNotifications = { open("notifications") },
                        onOpenSettingsHub = { open("settings-hub") },
                        onOpenQada = { open("qada") },
                        onOpenHadith = { open("hadith") },
                        onOpenReport = { open("report") },
                        onOpenFaq = { open("faq") },
                        onOpenPalm = { open("palm") },
                        onOpenInbox = { open("inbox") },
                    )
                    else -> TodayScreen(
                        platform,
                        onOpenPrayer = { tab = Tab.PRAYER.route },
                        onOpenMushaf = { open("mushaf") },
                        onOpenAdhkar = { tab = Tab.ADHKAR.route },
                        onOpenKhatma = { open("khatma") },
                        onOpenQibla = { open("qibla") },
                        onOpenStats = { open("stats") },
                        onOpenCalendar = { open("calendar") },
                        onOpenSettings = { tab = Tab.MORE.route },
                        onOpenNawafil = { open("nawafil") },
                        onOpenHifz = { open("hifz") },
                        onOpenListen = { open("listen") },
                        onOpenGoals = { open("goals") },
                        onOpenAccount = { open("account") },
                        onOpenPalm = { open("palm") },
                        onOpenInbox = { open("inbox") },
                    )
                } }
            }
        }
    }
}

@Composable
private fun MahyayNavBar(selected: String, onSelect: (String) -> Unit) =
    NavBar(Tab.entries.map { NavItem(it.route, it.label, it.icon) }, selected, onSelect)

internal class NavItem(val route: String, val label: StringResource, val icon: DrawableResource)

@Composable
internal fun NavBar(items: List<NavItem>, selected: String, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    NavigationBar(containerColor = scheme.surfaceContainerHighest, tonalElevation = 0.dp) {
        items.forEach { t ->
            NavigationBarItem(
                selected = selected == t.route,
                onClick = { onSelect(t.route) },
                icon = { Icon(painterResource(t.icon), contentDescription = null, modifier = Modifier.size(22.dp)) },
                label = { Text(stringResource(t.label), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.primary,
                    selectedTextColor = scheme.primary,
                    indicatorColor = scheme.primaryContainer,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                ),
            )
        }
    }
}
