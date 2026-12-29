package com.mahyay.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.QuranText
import com.mahyay.core.domain.Cities
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.fasting.DayId
import com.mahyay.core.domain.fasting.FastingScheduler
import com.mahyay.core.domain.tracking.trackingKey
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.guest_card_title
import com.mahyay.shared.ui.res.guest_card_body
import com.mahyay.shared.ui.res.onb_sign_in
import com.mahyay.shared.ui.res.greeting_named
import com.mahyay.shared.ui.res.greeting_evening
import com.mahyay.shared.ui.res.greeting_morning
import com.mahyay.shared.ui.res.occasion_passed
import com.mahyay.shared.ui.res.goals_quran_today
import com.mahyay.shared.ui.res.occasion_this_month
import com.mahyay.shared.ui.res.occasions_month_none
import com.mahyay.shared.ui.res.occasions_month_title
import com.mahyay.shared.ui.res.ic_theme
import com.mahyay.shared.ui.res.theme_to_dark
import com.mahyay.shared.ui.res.theme_to_light
import com.mahyay.shared.ui.res.ic_sun
import com.mahyay.shared.ui.res.tile_goals
import com.mahyay.shared.ui.res.quick_calendar
import com.mahyay.shared.ui.res.tile_listen
import com.mahyay.shared.ui.res.tile_hifz
import com.mahyay.shared.ui.res.tile_nawafil
import com.mahyay.shared.ui.res.ic_headphones
import com.mahyay.shared.ui.res.ic_star
import com.mahyay.shared.ui.res.ic_moon
import com.mahyay.shared.ui.res.whole_month
import com.mahyay.shared.ui.res.occasions_open_calendar
import com.mahyay.shared.ui.res.occasion_in
import com.mahyay.shared.ui.res.occasions_upcoming_title
import com.mahyay.shared.ui.res.ic_settings
import com.mahyay.shared.ui.res.today_open_settings
import com.mahyay.shared.ui.res.today_my_location
import com.mahyay.shared.ui.res.occasion_today
import com.mahyay.shared.ui.res.dayid_six_shawwal
import com.mahyay.shared.ui.res.dayid_ashura
import com.mahyay.shared.ui.res.dayid_tasua
import com.mahyay.shared.ui.res.dayid_arafah
import com.mahyay.shared.ui.res.dayid_white_days
import com.mahyay.shared.ui.res.dayid_thursday
import com.mahyay.shared.ui.res.dayid_monday
import com.mahyay.shared.ui.res.dayid_tashriq
import com.mahyay.shared.ui.res.dayid_eid_adha
import com.mahyay.shared.ui.res.dayid_eid_fitr
import com.mahyay.shared.ui.res.dayid_ramadan
import com.mahyay.shared.ui.res.today_is
import com.mahyay.shared.ui.res.adhan_card_bad
import com.mahyay.shared.ui.res.adhan_card_warn
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.app_name
import com.mahyay.shared.ui.res.dev_build_badge
import com.mahyay.shared.ui.res.gregorian_date
import com.mahyay.shared.ui.res.gregorian_months
import com.mahyay.shared.ui.res.hijri_date
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.ic_beads
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.ic_calendar
import com.mahyay.shared.ui.res.ic_check
import com.mahyay.shared.ui.res.ic_clock
import com.mahyay.shared.ui.res.ic_compass
import com.mahyay.shared.ui.res.ic_pin
import com.mahyay.shared.ui.res.khatma_card_done
import com.mahyay.shared.ui.res.khatma_card_finished
import com.mahyay.shared.ui.res.khatma_card_left
import com.mahyay.shared.ui.res.khatma_title
import com.mahyay.shared.ui.res.logo_description
import com.mahyay.shared.ui.res.mahyay_logo
import com.mahyay.shared.ui.res.next_prayer
import com.mahyay.shared.ui.res.next_prayer_remaining
import com.mahyay.shared.ui.res.pick_city_prompt
import com.mahyay.shared.ui.res.quick_adhkar
import com.mahyay.shared.ui.res.quick_khatma
import com.mahyay.shared.ui.res.quick_mushaf
import com.mahyay.shared.ui.res.quick_qibla
import com.mahyay.shared.ui.res.surah_names
import com.mahyay.shared.ui.res.today_continue_open
import com.mahyay.shared.ui.res.today_continue_page
import com.mahyay.shared.ui.res.today_continue_start
import com.mahyay.shared.ui.res.today_continue_title
import com.mahyay.shared.ui.res.today_juz
import com.mahyay.shared.ui.res.today_points
import com.mahyay.shared.ui.res.today_points_guest
import com.mahyay.shared.ui.res.today_prayers_count
import com.mahyay.shared.ui.res.today_prayers_title
import com.mahyay.shared.ui.res.excused_today
import com.mahyay.shared.ui.res.today_ramadan_in
import com.mahyay.shared.ui.res.today_ramadan_label
import com.mahyay.shared.ui.res.today_stats_link
import com.mahyay.shared.ui.res.today_streak
import com.mahyay.shared.ui.res.today_streak_label
import com.mahyay.shared.ui.res.today_voluntary_fast
import com.mahyay.shared.ui.res.web_badge
import com.mahyay.shared.ui.res.weekdays
import com.mahyay.shared.ui.res.ayah_ref_anam_162
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.time.Clock
import kotlin.time.Instant

internal const val PREF_BOOKMARK_PAGE = "mushaf.bookmark"
internal const val PREF_LAST_PAGE = "mushaf.page"

/** آية الأنعام 162 التي منها اسم التطبيق: تُقرأ من نص المصحف نفسه (Tanzil)، لا تُكتب في الكود. */
private val NAME_AYAH = AyahRef(6, 162)

/** شاشة «اليوم»: الهوية، والتاريخان، والصلاة القادمة، والوصول السريع، والتقدّم. */
@Composable
fun TodayScreen(
    platform: MahyayPlatform,
    onOpenPrayer: () -> Unit,
    onOpenMushaf: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenKhatma: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onOpenNawafil: () -> Unit = {},
    onOpenHifz: () -> Unit = {},
    onOpenListen: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onOpenPalm: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
) {
    val tick = platform.rememberResumeTick()
    var now by remember { mutableStateOf(Clock.System.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Clock.System.now()
            delay(30_000)
        }
    }
    val zone = platform.displayZone()
    val date = now.toLocalDateTime(zone).date

    val scroll = androidx.compose.foundation.rememberScrollState()
    // الشريط العلوي ثابت فوق المحتوى، ويظهر تحته فاصل خفيف بعد بدء التمرير.
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        TodayHeader(platform, scrolled = scroll.value > 0, onOpenPrayer = onOpenPrayer, onOpenInbox = onOpenInbox, tick = tick)
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Greeting(platform, now.toLocalDateTime(zone).hour)
        NameAyah()
        DateCard(platform, date, tick, onOpenCalendar)
        var located by remember { mutableStateOf(platform.location != null) }
        if (!located && !platform.fallbackToCairo) {
            Text(stringResource(Res.string.pick_city_prompt), style = MaterialTheme.typography.titleMedium)
            LocationSection(platform) { located = platform.location != null }
        } else {
            RamadanCard(platform, now, tick)
            NextPrayerHero(platform, now, tick, onOpenPrayer)
        }
        QuickActions(
            listOf(
                Triple(Res.drawable.ic_book, stringResource(Res.string.quick_mushaf), onOpenMushaf),
                Triple(Res.drawable.ic_compass, stringResource(Res.string.quick_qibla), onOpenQibla),
                Triple(Res.drawable.ic_beads, stringResource(Res.string.quick_adhkar), onOpenAdhkar),
                Triple(Res.drawable.ic_clock, stringResource(Res.string.quick_khatma), onOpenKhatma),
                Triple(Res.drawable.ic_moon, stringResource(Res.string.tile_nawafil), onOpenNawafil),
                Triple(Res.drawable.ic_star, stringResource(Res.string.tile_hifz), onOpenHifz),
                Triple(Res.drawable.ic_headphones, stringResource(Res.string.tile_listen), onOpenListen),
                Triple(Res.drawable.ic_calendar, stringResource(Res.string.quick_calendar), onOpenCalendar),
            ),
        )
        ContinueReading(platform, date, tick, onOpenMushaf, onOpenKhatma)
        TodayPrayers(platform, date, tick, now, onOpenPrayer)
        PalmTodayCard(platform, date, tick, onOpenPalm)
        AdhkarTodayCard(platform, now, onOpenAdhkar)
        PointsStrip(platform, onOpenStats, onOpenAccount)
        MonthOccasionsCard(platform, date, tick, onOpenCalendar)
        GoalsTodayCard(platform, date, tick, onOpenGoals)
        Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TodayHeader(platform: MahyayPlatform, scrolled: Boolean, onOpenPrayer: () -> Unit, onOpenInbox: () -> Unit, tick: Int) {
    val scheme = MaterialTheme.colorScheme
    val line by androidx.compose.animation.core.animateFloatAsState(if (scrolled) 1f else 0f)
    Column(Modifier.fillMaxWidth().background(scheme.background), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MahyayLogo(48.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.app_name),
                    fontFamily = FontFamily(Font(Res.font.amiri_quran)),
                    fontSize = 24.sp,
                    lineHeight = 38.sp,
                    color = scheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                val badge = when {
                    platform.isWeb -> Res.string.web_badge
                    platform.isDevBuild -> Res.string.dev_build_badge
                    else -> null
                }
                if (badge != null) Text(stringResource(badge), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
            // الموقع دائماً: اسم المدينة المختارة، أو أقرب مدينة لإحداثيات GPS، أو «موقعي».
            val loc = platform.location
            val city = remember(platform.cityId, loc) { Cities.byId(platform.cityId) ?: loc?.let { Cities.nearest(it) } }
            if (city != null || loc != null) {
                AssistChip(
                    onClick = onOpenPrayer,
                    label = { Text(city?.nameAr ?: stringResource(Res.string.today_my_location), maxLines = 1) },
                    leadingIcon = { Icon(painterResource(Res.drawable.ic_pin), null, Modifier.size(16.dp), tint = scheme.primary) },
                    shape = RoundedCornerShape(18.dp),
                )
            }
            InboxBell(platform, tick, onOpenInbox)
            // تبديل سريع بين الفاتح والداكن؛ «تلقائي» يبقى في المزيد ← المظهر.
            val dark = LocalDarkTheme.current
            androidx.compose.material3.IconButton(modifier = Modifier.size(42.dp), onClick = {
                val next = if (dark) "light" else "dark"
                ThemeMode.mode = next
                platform.writePref(ThemeMode.PREF_THEME, next)
            }) {
                Icon(
                    painterResource(Res.drawable.ic_theme),
                    stringResource(if (dark) Res.string.theme_to_light else Res.string.theme_to_dark),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outlineVariant.copy(alpha = 0.6f * line)))
    }
}

@OptIn(ExperimentalResourceApi::class)
/** تحية بحسب وقت اليوم، وباسم المستخدم الأول إن سجّل الدخول. */
@Composable
private fun Greeting(platform: MahyayPlatform, hour: Int) {
    val user by platform.account.user.collectAsState()
    val first = user?.displayName?.trim()?.substringBefore(' ')?.takeIf { it.isNotBlank() }
    val base = stringResource(if (hour in 4..11) Res.string.greeting_morning else Res.string.greeting_evening)
    Text(
        if (first != null) stringResource(Res.string.greeting_named, base, first) else base,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun NameAyah() {
    var text by remember { mutableStateOf(MushafText.text) }
    LaunchedEffect(Unit) {
        if (text == null) {
            val loaded = QuranText.parse(Res.readBytes("files/quran/quran-uthmani.txt").decodeToString())
            MushafText.text = loaded
            text = loaded
        }
    }
    val ayah = text?.ayah(NAME_AYAH) ?: return
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surfaceContainerHigh)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(18.dp)).starPattern(scheme.tertiary, cell = 36.dp, alpha = 0.07f)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // سطر واحد في كل عرض: الخط يصغر حتى تسع الآية كاملة، ولا تُقطع.
        androidx.compose.foundation.text.BasicText(
            "\uFD3F${ayah.text}\uFD3E",
            maxLines = 1,
            softWrap = false,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 24.sp, stepSize = 0.5.sp),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = FontFamily(Font(Res.font.amiri_quran)), lineHeight = 38.sp, textAlign = TextAlign.Center, color = scheme.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(Res.string.ayah_ref_anam_162), style = MaterialTheme.typography.labelMedium, color = scheme.secondary)
    }
}

@Composable
private fun DateCard(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpen: () -> Unit) {
    val hijri = remember(date, tick) { Hijri.forDate(platform.hijriCalendar, date, platform.hijriOffset) }
    val hMonths = stringArrayResource(Res.array.hijri_months)
    val weekdays = stringArrayResource(Res.array.weekdays)
    val months = stringArrayResource(Res.array.gregorian_months)
    val daysToRamadan = remember(date, tick) {
        if (hijri.isRamadan) null
        else (1..360).firstOrNull { Hijri.forDate(platform.hijriCalendar, date.plus(it, DateTimeUnit.DAY), platform.hijriOffset).let { h -> h.month == 9 && h.day == 1 } }
    }
    SectionCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.hijri_date, hijri.day, hMonths.getOrElse(hijri.month - 1) { "" }, hijri.year),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(
                        Res.string.gregorian_date,
                        weekdays.getOrElse(date.dayOfWeek.ordinal) { "" },
                        date.day,
                        months.getOrElse(date.month.number - 1) { "" },
                        date.year,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconTile(Res.drawable.ic_calendar)
        }
        // أيام الصيام من المجدول المعتمد (ق3): يستبعد التشريق وغيره، فلا تُكرَّر القواعد هنا.
        val scheduler = remember(tick) { FastingScheduler(platform.hijriCalendar, platform.hijriOffset) }
        val todayIds = remember(date, tick) { scheduler.reminders(date, date.plus(1, DateTimeUnit.DAY)).firstOrNull()?.ids.orEmpty() }
        val upcoming = remember(date, tick) {
            scheduler.reminders(date.plus(1, DateTimeUnit.DAY), date.plus(45, DateTimeUnit.DAY))
                .firstNotNullOfOrNull { r -> r.ids.firstOrNull { it in NOTABLE }?.let { it to date.daysUntil(r.date) } }
        }
        val todayLabel = todayIds.firstOrNull { it in NOTABLE } ?: todayIds.firstOrNull()
        val lines = buildList<@Composable () -> Unit> {
            if (todayLabel != null && !hijri.isRamadan) add { NoteLine(stringResource(Res.string.today_is, dayIdName(todayLabel)), stringResource(Res.string.today_voluntary_fast), gold = true) }
            if (upcoming != null && upcoming.first != todayLabel) add { NoteLine(dayIdName(upcoming.first), stringResource(Res.string.today_ramadan_in, upcoming.second)) }
            if (daysToRamadan != null) add { NoteLine(stringResource(Res.string.today_ramadan_label, hijri.year + if (hijri.month >= 9) 1 else 0), stringResource(Res.string.today_ramadan_in, daysToRamadan)) }
        }
        if (lines.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.surfaceVariant))
                lines.forEach { it() }
            }
        }
    }
}

/** مناسبات الصيام التي تُذكر بالاسم قبل حلولها. */
private val NOTABLE = setOf(DayId.ARAFAH, DayId.TASUA, DayId.ASHURA, DayId.EID_FITR, DayId.EID_ADHA, DayId.SIX_SHAWWAL)

@Composable
private fun dayIdName(id: DayId): String = stringResource(
    when (id) {
        DayId.RAMADAN -> Res.string.dayid_ramadan
        DayId.EID_FITR -> Res.string.dayid_eid_fitr
        DayId.EID_ADHA -> Res.string.dayid_eid_adha
        DayId.TASHRIQ -> Res.string.dayid_tashriq
        DayId.MONDAY -> Res.string.dayid_monday
        DayId.THURSDAY -> Res.string.dayid_thursday
        DayId.WHITE_DAYS -> Res.string.dayid_white_days
        DayId.ARAFAH -> Res.string.dayid_arafah
        DayId.TASUA -> Res.string.dayid_tasua
        DayId.ASHURA -> Res.string.dayid_ashura
        DayId.SIX_SHAWWAL -> Res.string.dayid_six_shawwal
    },
)

@Composable
private fun NoteLine(text: String, trailing: String, gold: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (gold) scheme.tertiary else scheme.primary))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(trailing, style = MaterialTheme.typography.bodySmall, color = if (gold) scheme.primary else scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun NextPrayerHero(platform: MahyayPlatform, now: Instant, tick: Int, onOpen: () -> Unit) {
    val zone = platform.displayZone()
    val minute = now.epochSeconds / 60
    val next = remember(minute, tick) { platform.nextPrayer(now) }
    val times = remember(minute, tick) { platform.dayTimes(now.toLocalDateTime(zone).date) }
    val level = remember(tick) { platform.adhanStatus() }
    val onHero = Color.White
    val soft = Color(0xFFCFE8DD)
    Surface(onClick = onOpen, shape = RoundedCornerShape(24.dp), color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.background(prayerSky(next?.first)).starPattern(Color.White, alpha = 0.07f).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (next != null) {
                val (prayer, at) = next
                val mins = (at - now).inWholeMinutes.coerceAtLeast(0)
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.next_prayer), style = MaterialTheme.typography.bodySmall, color = soft)
                        Text(prayerName(prayer), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = onHero)
                        Text(
                            stringResource(Res.string.next_prayer_remaining, durationText(mins)),
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MahyayGoldLight,
                        )
                    }
                    Text(formatTime(at, zone), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = onHero)
                }
                if (times != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Prayer.adhanPrayers.forEach { p ->
                            val current = p == prayer
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (current) Color.White else Color.Transparent).padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(prayerName(p), style = MaterialTheme.typography.labelSmall, color = if (current) MahyayGreen else soft)
                                Text(formatTime(times[p], zone).substringBefore(' '), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (current) MahyayGreen else onHero)
                            }
                        }
                    }
                }
            }
            if (level != StatusLevel.OK) {
                Text(
                    stringResource(if (level == StatusLevel.WARN) Res.string.adhan_card_warn else Res.string.adhan_card_bad),
                    style = MaterialTheme.typography.bodySmall, color = MahyayGoldLight,
                )
            }
        }
    }
}

@Composable
private fun QuickActions(actions: List<Triple<org.jetbrains.compose.resources.DrawableResource, String, () -> Unit>>) {
    // الرئيسية معبر إلى كل أجزاء التطبيق: ثمانية اختصارات في صفّين.
    actions.chunked(4).forEachIndexed { row, chunk ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            chunk.forEachIndexed { i, (icon, label, onClick) ->
                QuickAction(icon, label, (row * 4 + i) % 2 == 1, Modifier.weight(1f), onClick)
            }
        }
    }
}

@Composable
internal fun QuickAction(icon: org.jetbrains.compose.resources.DrawableResource, label: String, gold: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = modifier) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconTile(icon, gold)
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun ContinueReading(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpenMushaf: () -> Unit, onOpenKhatma: () -> Unit) {
    val page = remember(tick) {
        (platform.readPref(PREF_BOOKMARK_PAGE) ?: platform.readPref(PREF_LAST_PAGE))?.toIntOrNull()?.takeIf { it in 1..604 }
    }
    val khatma = remember(tick, date) { khatmaToday(platform) }
    val names = stringArrayResource(Res.array.surah_names)
    SectionCard {
        CardTitle(
            stringResource(Res.string.today_continue_title),
            when {
                khatma == null -> null
                khatma.finished -> stringResource(Res.string.khatma_card_finished)
                khatma.leftToday == 0 -> stringResource(Res.string.khatma_card_done)
                else -> stringResource(Res.string.khatma_card_left, khatma.leftToday)
            },
        )
        if (page != null) {
            val first = remember(page) { QuranIndex.pageRange(page).first }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(width = 56.dp, height = 72.dp).clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(arabicDigits(page), fontFamily = FontFamily(Font(Res.font.amiri_quran)), fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(names.getOrElse(first.surah - 1) { "" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(Res.string.today_juz, ar(QuranIndex.juz(first)), ar(page)),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProgressBar(page / 604f)
                }
            }
            Button(onClick = onOpenMushaf) { Text(stringResource(Res.string.today_continue_open, ar(page))) }
        } else {
            Text(stringResource(Res.string.today_continue_start), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenMushaf) { Text(stringResource(Res.string.quick_mushaf)) }
                OutlinedButton(onClick = onOpenKhatma) { Text(stringResource(Res.string.khatma_title)) }
            }
        }
    }
}

@Composable
private fun TodayPrayers(platform: MahyayPlatform, date: LocalDate, tick: Int, now: Instant, onOpen: () -> Unit) {
    val account = platform.account
    val user by account.user.collectAsState()
    var statuses by remember(date, tick) { mutableStateOf(LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG)).statuses(date)) }
    LaunchedEffect(user?.uid, date, tick) {
        if (user != null) account.loadProfile()?.dailyPrayers?.get(date)?.let { remote ->
            statuses = remote.mapNotNull { (k, v) -> PrayerStatus.of(v)?.let { k to it } }.toMap() + statuses.filterKeys { it !in remote }
        }
    }
    val times = remember(date, tick) { platform.dayTimes(date) }
    val zone = platform.displayZone()
    val done = statuses.values.count { it != PrayerStatus.MISSED }
    val scheme = MaterialTheme.colorScheme
    val excused = remember(date, tick) { date in excusedDays(platform) }
    SectionCard(onClick = onOpen) {
        CardTitle(stringResource(Res.string.today_prayers_title), if (excused) stringResource(Res.string.excused_today) else stringResource(Res.string.today_prayers_count, ar(done)))
        if (!excused) Row {
            Prayer.adhanPrayers.forEach { p ->
                val status = p.trackingKey?.let { statuses[it] }
                val due = times?.let { it[p] <= now } ?: false
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val desc = prayerName(p)
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(if (status != null && status != PrayerStatus.MISSED) scheme.primary else Color.Transparent)
                            .border(2.dp, if (status != null) Color.Transparent else if (due) scheme.tertiary else scheme.outlineVariant, CircleShape)
                            .semantics { contentDescription = desc },
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            status != null && status != PrayerStatus.MISSED -> Icon(painterResource(Res.drawable.ic_check), null, tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
                            status == null && !due && times != null -> Text(formatTime(times[p], zone).substringBefore(' '), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                    }
                    Text(prayerName(p), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PointsStrip(platform: MahyayPlatform, onOpenStats: () -> Unit, onOpenAccount: () -> Unit) {
    val account = platform.account
    val user by account.user.collectAsState()
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    LaunchedEffect(user?.uid) { profile = if (user != null) account.loadProfile() else null }
    val p = profile
    // الضيف: تلميح بفائدة الحساب وزر الدخول، والإحصائيات تبقى متاحة له.
    if (user == null && account.available) {
        SectionCard {
            CardTitle(stringResource(Res.string.guest_card_title))
            Text(stringResource(Res.string.guest_card_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenAccount) { Text(stringResource(Res.string.onb_sign_in)) }
                TextButton(onClick = onOpenStats) { Text(stringResource(Res.string.today_stats_link)) }
            }
        }
        return
    }
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (p != null) {
                Column(Modifier.weight(1f)) {
                    Text(ar(p.points), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.today_points), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.today_streak, daysText(p.streak)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Text(stringResource(Res.string.today_streak_label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text(stringResource(Res.string.today_points_guest), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            }
            TextButton(onClick = onOpenStats) { Text(stringResource(Res.string.today_stats_link)) }
        }
    }
}

/**
 * مناسبات الشهر الهجري أسفل الرئيسية: كلها معروضة مفتوحة (الموعد والوصف والدليل ومصدره) بلا لمسة.
 */
@Composable
private fun MonthOccasionsCard(platform: MahyayPlatform, today: LocalDate, tick: Int, onOpenCalendar: () -> Unit) {
    // مناسبات الشهر الهجري الحالي كلها (ما مضى منها وما بقي) بتفاصيلها؛ وإن خلا الشهر فأقرب مناسبة قادمة.
    val data = remember(today, tick) {
        val all = OccasionsCache.load(platform)
        val h = com.mahyay.core.domain.Hijri.forDate(platform.hijriCalendar, today, platform.hijriOffset)
        val month = all.filter { it.hijriMonth == h.month }.sortedBy { it.hijriDay ?: 0 }.map { it to ((it.hijriDay ?: 1) - h.day) }
        val next = if (month.isEmpty()) com.mahyay.core.domain.occasions.Occasions.upcoming(all, today, platform.hijriCalendar, platform.hijriOffset).firstOrNull() else null
        Triple(h.month, month, next)
    }
    val (hMonth, items, next) = data
    if (items.isEmpty() && next == null) return
    val hMonths = org.jetbrains.compose.resources.stringArrayResource(Res.array.hijri_months)
    val scheme = MaterialTheme.colorScheme
    var dialog by remember { mutableStateOf<com.mahyay.core.domain.occasions.UpcomingOccasion?>(null) }
    SectionCard {
        CardTitle(stringResource(Res.string.occasions_month_title, hMonths.getOrElse(hMonth - 1) { "" }))
        if (items.isEmpty() && next != null) {
            Text(stringResource(Res.string.occasions_month_none), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            TextButton(onClick = { dialog = next }) {
                Text(next.occasion.name + " — " + stringResource(Res.string.occasion_in, daysText(next.daysLeft)))
            }
        }
        items.forEach { (o, diff) ->
            Column(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
                            .background((if (diff < 0) scheme.onSurfaceVariant else scheme.primary).copy(alpha = 0.12f)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            o.hijriDay?.let { ar(it) } ?: stringResource(Res.string.whole_month),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            color = if (diff < 0) scheme.onSurfaceVariant else scheme.primary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(o.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            o.hijriDay == null -> stringResource(Res.string.occasion_this_month)
                            diff == 0 -> stringResource(Res.string.occasion_today)
                            diff < 0 -> stringResource(Res.string.occasion_passed)
                            else -> stringResource(Res.string.occasion_in, daysText(diff))
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (diff in 0..7) scheme.tertiary else scheme.onSurfaceVariant,
                    )
                }
                if (o.description.isNotBlank()) {
                    Text(arabicNumerals(o.description.trim()), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                }
                o.evidence?.let { ev ->
                    Text(
                        arabicNumerals(ev.trim() + (o.evidenceSource?.let { "\n— $it" } ?: "")),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(scheme.secondaryContainer.copy(alpha = 0.5f)).padding(10.dp),
                    )
                }
            }
        }
        TextButton(onClick = onOpenCalendar, modifier = Modifier.align(Alignment.End)) { Text(stringResource(Res.string.occasions_open_calendar)) }
    }
    dialog?.let { OccasionDialog(it) { dialog = null } }
}

/**
 * أهداف اليوم في الرئيسية (للمسجّل فقط، فالأهداف في حسابه ومتزامنة مع 1.3.1):
 * اليومي بعلامة إنجاز تُسجَّل مباشرة، وهدف الكمية بشريط تقدّم. لمسة على العنوان تفتح «أهدافي».
 */
@Composable
private fun GoalsTodayCard(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpen: () -> Unit) {
    if (!platform.account.available) return
    val user by platform.account.user.collectAsState()
    if (user == null) return
    var goals by remember { mutableStateOf<List<com.mahyay.core.domain.tracking.Goal>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(user?.uid, tick, reload) { goals = platform.account.loadGoals()?.let { syncLinkedGoals(platform, it, date) } }
    val visible = goals.orEmpty().filter { !it.isHidden && it.status == "active" }.take(4)
    if (visible.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    SectionCard {
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { CardTitle(stringResource(Res.string.tile_goals)) }
            Text("‹", style = MaterialTheme.typography.titleLarge, color = scheme.onSurfaceVariant)
        }
        visible.forEach { g ->
            val quran = if (g.linkedToQuran) quranGoalProgress(platform, g, date) else null
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                GoalIcon(g)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(g.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                    if (quran != null) {
                        Text(stringResource(Res.string.goals_quran_today, quran.first, quran.second), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        ProgressBar(quran.first.toFloat() / quran.second)
                    }
                    if (!g.isDaily) {
                        ProgressBar(g.currentProgress.toFloat() / g.targetAmount.coerceAtLeast(1))
                    }
                }
                if (g.isDaily) {
                    androidx.compose.material3.Checkbox(checked = g.doneOn(date), enabled = !(g.doneOn(date) && quran != null && quran.first >= quran.second), onCheckedChange = { done ->
                        goals = goals?.map { if (it.id == g.id) it.copy(completedDays = if (done) it.completedDays + date else it.completedDays - date) else it }
                        scope.launch { setGoalDoneLinked(platform, g, date, done); reload++ }
                    })
                } else {
                    Text(ar(g.currentProgress) + "/" + ar(g.targetAmount), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
