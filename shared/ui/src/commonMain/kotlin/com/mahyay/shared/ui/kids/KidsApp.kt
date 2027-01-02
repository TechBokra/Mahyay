package com.mahyay.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.kids.KidsState
import com.mahyay.core.domain.kids.KidsTask
import com.mahyay.core.domain.kids.Palm
import com.mahyay.core.domain.kids.kidPrayerStatus
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.domain.tracking.trackingKey
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.*
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.time.Clock

internal const val PREF_KIDS = "kids.state"

private val KID_TABS = listOf(
    NavItem("day", Res.string.kids_nav_day, Res.drawable.ic_palm),
    NavItem("quran", Res.string.nav_quran, Res.drawable.ic_book),
    NavItem("prayer", Res.string.nav_prayer, Res.drawable.ic_mosque),
    NavItem("adhkar", Res.string.nav_adhkar, Res.drawable.ic_beads),
    NavItem("parent", Res.string.kids_nav_parent, Res.drawable.ic_person),
)

/** سجل صلوات الطفل ليوم: كم صلى، وكم منها في وقتها. */
internal fun kidPrayers(log: LocalPrayerLog, date: LocalDate): Pair<Int, Int> {
    val s = log.statuses(date).values
    return s.count { it != PrayerStatus.MISSED } to s.count { it == PrayerStatus.ON_TIME || it == PrayerStatus.EARLY }
}

internal fun kidPalm(kids: MahyayPlatform, state: KidsState, log: LocalPrayerLog, date: LocalDate): Palm =
    state.palm(date, kidPrayers(log, date).first, quranPagesToday(kids, date).isNotEmpty())

/**
 * واجهة الطفل: أقسامها أقل، ورئيستها «نخلة اليوم» و«بستان الأسبوع». لا نقاط ولا ترتيب بين الأطفال ولا سلسلة تنكسر.
 * الإعدادات وتقرير الأسبوع خلف باب الوالدين.
 */
@Composable
internal fun KidsApp(base: MahyayPlatform, requested: String, onRequestDone: () -> Unit) {
    val platform = remember(base) { kidsPlatform(base) }
    var tab by rememberSaveable { mutableStateOf("day") }
    var stack by rememberSaveable { mutableStateOf("") }
    // يُنسى عند مغادرة صفحة الوالدين، فلا تبقى مفتوحة للطفل.
    var unlocked by remember { mutableStateOf(false) }
    val screen = stack.split(',').lastOrNull()?.takeIf { it.isNotEmpty() }
    fun open(s: String) { stack = if (stack.isEmpty()) s else "$stack,$s" }
    fun back() { stack = stack.substringBeforeLast(',', "") }
    fun select(t: String) { stack = ""; tab = t; if (t != "parent") unlocked = false }
    // قسم طلبه إشعار (الأذكار أو الصلاة).
    LaunchedEffect(requested) { if (requested == "adhkar" || requested == "prayer") { select(requested); onRequestDone() } }
    platform.BackHandler(screen != null || tab != "day") { if (screen != null) back() else select("day") }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { if (screen != "mushaf") NavBar(KID_TABS, tab, ::select) },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            when (screen) {
                "mushaf" -> MushafScreen(platform, onBack = ::back)
                "listen" -> ListenScreen(platform, onBack = ::back)
                "hifz" -> HifzScreen(platform, onBack = ::back)
                "khatma" -> KhatmaScreen(platform, onBack = ::back, onOpenMushaf = { open("mushaf") })
                "quran-search" -> QuranSearchScreen(platform, onBack = ::back, onOpenMushaf = { open("mushaf") })
                "qibla" -> QiblaScreen(platform, onBack = ::back)
                "hadith" -> HadithCollectionScreen(onBack = ::back)
                "settings-hub" -> SettingsHubScreen(
                    platform, onBack = ::back, onOpenAccount = {},
                    onOpenNotifications = { open("notifications") },
                    onOpenPrayerSettings = { open("prayer-settings") },
                    onOpenReminders = { open("settings") },
                    onOpenMushafSettings = { open("mushaf-settings") },
                )
                "settings" -> SettingsScreen(platform, onBack = ::back, onOpenAccount = {}, onOpenPrayerSettings = { open("prayer-settings") })
                "mushaf-settings" -> MushafSettingsScreen(platform, onBack = ::back)
                "prayer-settings" -> PrayerSettingsScreen(platform, onBack = ::back)
                "notifications" -> NotificationsScreen(
                    platform, onBack = ::back, onOpenPrayerSettings = { open("prayer-settings") },
                    onOpenReminderTimes = { open("settings") }, onOpenAdhkar = { select("adhkar") },
                )
                else -> when (tab) {
                    "quran" -> QuranHub(
                        platform, onOpenMushaf = { open("mushaf") }, onOpenListen = { open("listen") },
                        onOpenHifz = { open("hifz") }, onOpenKhatma = { open("khatma") }, onOpenSearch = { open("quran-search") },
                    )
                    "prayer" -> PrayerScreen(
                        platform, onBack = null, onOpenQibla = { open("qibla") }, onOpenSettings = { select("parent") },
                        onOpenHadith = { open("hadith") }, showNawafil = false,
                    )
                    "adhkar" -> AdhkarScreen(platform, onBack = null)
                    "parent" -> if (unlocked) KidsParentScreen(platform) { open("settings-hub") } else ParentGate(platform) { unlocked = true }
                    else -> KidsDayScreen(platform, onOpenMushaf = { open("mushaf") }, onOpenAdhkar = { select("adhkar") }, onOpenPrayer = { select("prayer") })
                }
            }
        }
    }
}

@Composable
private fun KidsDayScreen(platform: MahyayPlatform, onOpenMushaf: () -> Unit, onOpenAdhkar: () -> Unit, onOpenPrayer: () -> Unit) {
    val tick = platform.rememberResumeTick()
    var now by remember { mutableStateOf(Clock.System.now()) }
    LaunchedEffect(tick) { while (true) { now = Clock.System.now(); delay(30_000) } }
    val date = now.toLocalDateTime(platform.displayZone()).date
    var state by remember(tick) { mutableStateOf(KidsState.decode(platform.readPref(PREF_KIDS))) }
    var log by remember(tick) { mutableStateOf(LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG))) }
    val readQuran = remember(tick, date) { quranPagesToday(platform, date).isNotEmpty() }
    val palms = remember(state, log, date) { KidsState.week(date).map { kidPalm(platform, state, log, it) } }
    val today = palms.first { it.date == date }
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    fun toggle(task: String) {
        state = state.toggle(date, task)
        platform.writePref(PREF_KIDS, KidsState.encode(state))
    }

    PageColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (state.nick.isBlank()) stringResource(Res.string.kids_hello_plain) else stringResource(Res.string.kids_hello, state.nick),
                style = type.titleLarge, fontWeight = FontWeight.Bold, color = scheme.primary, modifier = Modifier.weight(1f).semantics { heading() },
            )
            MahyayLogo(44.dp)
        }

        // نخلة اليوم
        SectionCard {
            CardTitle(stringResource(Res.string.kids_palm_title), stringResource(Res.string.kids_palm_count, today.fronds))
            val desc = stringResource(Res.string.kids_palm_desc, today.fronds)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PalmView(today, Modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = desc })
            }
            Text(
                stringResource(
                    when {
                        today.fronds == Palm.FRONDS -> Res.string.kids_palm_full
                        today.fruitful -> Res.string.kids_palm_fruit
                        today.fronds > 0 -> Res.string.kids_palm_grow
                        // غاب أمس وله أيام قبله: ترحيب لا لوم.
                        state.days.isNotEmpty() && kidPalm(platform, state, log, date.minus(1, DateTimeUnit.DAY)).fronds == 0 -> Res.string.kids_welcome_back
                        else -> Res.string.kids_palm_start
                    },
                ),
                style = type.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.note.isNotBlank()) Surface(shape = MaterialTheme.shapes.medium, color = scheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(Res.string.kids_note_title), style = type.labelLarge, color = scheme.onSecondaryContainer)
                Text(state.note, style = type.titleMedium, color = scheme.onSecondaryContainer)
            }
        }

        // صلواتي: لمسة واحدة
        SectionCard {
            CardTitle(stringResource(Res.string.kids_prayers), ar(kidPrayers(log, date).first) + "/" + ar(5))
            val times = remember(date, tick) { platform.dayTimes(date) }
            val statuses = log.statuses(date)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Prayer.adhanPrayers.forEach { p ->
                    val k = p.trackingKey!!
                    val done = statuses[k]?.let { it != PrayerStatus.MISSED } == true
                    val status = times?.let { t -> kidPrayerStatus(p, now) { t[it] } }
                    val name = prayerName(p)
                    val desc = stringResource(if (done) Res.string.kids_prayer_done else if (status == null) Res.string.kids_prayer_wait else Res.string.kids_prayer_todo, name)
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                val entries = log.days[date].orEmpty()
                                val next = if (done) entries - k else entries + (k to status!!.key)
                                log = log.copy(days = log.days + (date to next))
                                platform.writePref(PREF_PRAYER_LOG, LocalPrayerLog.encode(log))
                            },
                            enabled = done || status != null, shape = CircleShape,
                            color = if (done) scheme.primary else scheme.surfaceVariant.copy(alpha = if (status == null) 0.4f else 1f),
                            border = if (!done && status != null) BorderStroke(2.dp, scheme.primary) else null,
                            modifier = Modifier.size(52.dp).semantics { contentDescription = desc },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (done) Icon(painterResource(Res.drawable.ic_check), null, tint = scheme.onPrimary, modifier = Modifier.size(26.dp))
                                else if (status == null) Icon(painterResource(Res.drawable.ic_clock), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(name, style = type.labelMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Text(stringResource(Res.string.kids_prayers_hint), style = type.bodySmall, color = scheme.onSurfaceVariant)
        }
        NextPrayerHero(platform, now, tick, onOpenPrayer)

        // بقية أعمال اليوم
        val tasks = state.tasks(date)
        SectionCard {
            KidTask(Res.drawable.ic_book, stringResource(Res.string.kids_quran), stringResource(Res.string.kids_quran_hint), readQuran || KidsTask.QURAN in tasks, enabled = !readQuran, onOpen = onOpenMushaf) { toggle(KidsTask.QURAN) }
            KidTask(Res.drawable.ic_beads, stringResource(Res.string.kids_adhkar), stringResource(Res.string.kids_adhkar_hint), KidsTask.ADHKAR in tasks, gold = true, onOpen = onOpenAdhkar) { toggle(KidsTask.ADHKAR) }
            val deeds = stringArrayResource(Res.array.kids_deeds)
            val deed = if (deeds.isEmpty()) "" else deeds[date.toEpochDays().mod(deeds.size)]
            KidTask(Res.drawable.ic_heart, stringResource(Res.string.kids_deed), deed, KidsTask.DEED in tasks, onOpen = null) { toggle(KidsTask.DEED) }
        }

        // بستان الأسبوع والاتفاق
        SectionCard {
            Garden(palms, state.daysTarget, date)
            val reached = state.reached(palms)
            if (reached) Text(stringResource(Res.string.kids_garden_reached), style = type.titleMedium, fontWeight = FontWeight.Bold, color = scheme.primary)
            if (state.promise.isNotBlank()) Text(stringResource(if (reached) Res.string.kids_promise_due else Res.string.kids_promise, state.promise), style = type.bodyLarge)
            Text(stringResource(Res.string.kids_garden_body), style = type.bodySmall, color = scheme.onSurfaceVariant)
        }

        // حديثان بلفظهما، يتبادلان الأيام: النخلة، والمداومة.
        val tree = date.toEpochDays().mod(2) == 0
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(if (tree) Res.string.kids_hadith_tree else Res.string.kids_hadith_steady),
                fontFamily = androidx.compose.ui.text.font.FontFamily(org.jetbrains.compose.resources.Font(Res.font.amiri_quran)),
                style = type.titleMedium.copy(lineHeight = androidx.compose.ui.unit.TextUnit(36f, androidx.compose.ui.unit.TextUnitType.Sp)),
                textAlign = TextAlign.Center, color = scheme.primary,
            )
            Text(stringResource(if (tree) Res.string.kids_hadith_tree_ref else Res.string.kids_hadith_steady_ref), style = type.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

/** سبع نخلات من السبت إلى الجمعة، ومعها كم أثمر من الهدف. */
@Composable
internal fun Garden(palms: List<Palm>, target: Int, date: LocalDate) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val fruit = palms.count { it.fruitful }
    CardTitle(stringResource(Res.string.kids_garden), stringResource(Res.string.kids_garden_count, fruit, target))
    val weekdays = stringArrayResource(Res.array.calendar_weekdays_short)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        palms.forEachIndexed { i, p ->
            Column(
                Modifier.weight(1f).clip(MaterialTheme.shapes.small).background(if (p.date == date) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PalmView(p, Modifier.fillMaxWidth().height(54.dp), future = p.date > date)
                Text(weekdays.getOrElse(i) { "" }, style = type.labelSmall, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
internal fun KidTask(icon: DrawableResource, title: String, body: String, done: Boolean, enabled: Boolean = true, gold: Boolean = false, onOpen: (() -> Unit)?, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, gold)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (onOpen != null) TextButton(onClick = onOpen) { Text(stringResource(Res.string.kids_open)) }
        Checkbox(checked = done, enabled = enabled, onCheckedChange = { onToggle() }, modifier = Modifier.semantics { contentDescription = title })
    }
}
