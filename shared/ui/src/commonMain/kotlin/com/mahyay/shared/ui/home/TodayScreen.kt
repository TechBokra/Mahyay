package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.quick_calendar
import com.mahyay.shared.ui.res.tile_listen
import com.mahyay.shared.ui.res.tile_hifz
import com.mahyay.shared.ui.res.tile_nawafil
import com.mahyay.shared.ui.res.ic_headphones
import com.mahyay.shared.ui.res.ic_star
import com.mahyay.shared.ui.res.ic_moon
import com.mahyay.shared.ui.res.adhan_card_bad
import com.mahyay.shared.ui.res.adhan_card_warn
import com.mahyay.shared.ui.res.ic_beads
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.ic_calendar
import com.mahyay.shared.ui.res.ic_clock
import com.mahyay.shared.ui.res.ic_compass
import com.mahyay.shared.ui.res.next_prayer
import com.mahyay.shared.ui.res.next_prayer_remaining
import com.mahyay.shared.ui.res.pick_city_prompt
import com.mahyay.shared.ui.res.quick_adhkar
import com.mahyay.shared.ui.res.quick_khatma
import com.mahyay.shared.ui.res.quick_mushaf
import com.mahyay.shared.ui.res.quick_qibla
import kotlinx.coroutines.delay
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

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
