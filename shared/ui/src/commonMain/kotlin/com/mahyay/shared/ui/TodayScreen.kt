package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.nawafil_card_body
import com.mahyay.shared.ui.res.nawafil_title
import com.mahyay.shared.ui.res.hifz_card_left
import com.mahyay.shared.ui.res.hifz_card_all_done
import com.mahyay.shared.ui.res.hifz_today
import com.mahyay.shared.ui.res.adhan_card_bad
import com.mahyay.shared.ui.res.adhan_card_warn
import com.mahyay.shared.ui.res.coming_soon
import com.mahyay.shared.ui.res.dev_build_badge
import com.mahyay.shared.ui.res.goals_card_body
import com.mahyay.shared.ui.res.goals_title
import com.mahyay.shared.ui.res.gregorian_date
import com.mahyay.shared.ui.res.stats_card_body
import com.mahyay.shared.ui.res.stats_title
import com.mahyay.shared.ui.res.khatma_card_done
import com.mahyay.shared.ui.res.khatma_card_finished
import com.mahyay.shared.ui.res.khatma_card_left
import com.mahyay.shared.ui.res.khatma_card_none
import com.mahyay.shared.ui.res.khatma_title
import com.mahyay.shared.ui.res.gregorian_months
import com.mahyay.shared.ui.res.hijri_date
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.next_prayer
import com.mahyay.shared.ui.res.next_prayer_line
import com.mahyay.shared.ui.res.next_prayer_remaining
import com.mahyay.shared.ui.res.section_log_body
import com.mahyay.shared.ui.res.section_log_title
import com.mahyay.shared.ui.res.section_wird_body
import com.mahyay.shared.ui.res.status_bad
import com.mahyay.shared.ui.res.status_ok
import com.mahyay.shared.ui.res.status_warn
import com.mahyay.shared.ui.res.today_greeting
import com.mahyay.shared.ui.res.section_listen_body
import com.mahyay.shared.ui.res.section_mushaf_body
import com.mahyay.shared.ui.res.section_mushaf_title
import com.mahyay.shared.ui.res.section_listen_title
import com.mahyay.shared.ui.res.today_subtitle
import com.mahyay.shared.ui.res.settings_title
import com.mahyay.shared.ui.res.today_title
import com.mahyay.shared.ui.res.web_badge
import com.mahyay.shared.ui.res.pick_city_prompt
import com.mahyay.shared.ui.res.privacy_policy
import com.mahyay.shared.ui.res.terms_of_use
import com.mahyay.shared.ui.res.weekdays
import kotlinx.coroutines.delay
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private val todaySections: List<Pair<StringResource, StringResource>> = listOf(
    Res.string.section_log_title to Res.string.section_log_body,
)

/** شاشة «اليوم»: التاريخان، والصلاة القادمة، وأقسام قادمة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    platform: MahyayPlatform,
    onOpenPrayer: () -> Unit,
    onOpenListen: () -> Unit,
    onOpenMushaf: () -> Unit,
    onOpenHifz: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenKhatma: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenNawafil: () -> Unit,
    modifier: Modifier = Modifier,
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.today_title), modifier = Modifier.semantics { heading() }) },
                actions = { androidx.compose.material3.TextButton(onClick = onOpenSettings) { Text(stringResource(Res.string.settings_title)) } },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.today_greeting), style = MaterialTheme.typography.headlineSmall)
                        // في الويب تُحمَّل الموارد بعد أول رسم، فالقوائم قد تكون فارغة لحظة: لا فهرسة مباشرة.
                        val weekdays = stringArrayResource(Res.array.weekdays)
                        val months = stringArrayResource(Res.array.gregorian_months)
                        Text(
                            stringResource(
                                Res.string.gregorian_date,
                                weekdays.getOrElse(date.dayOfWeek.ordinal) { "" },
                                date.day,
                                months.getOrElse(date.month.number - 1) { "" },
                                date.year,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val hijri = remember(date, tick) { Hijri.forDate(platform.hijriCalendar, date, platform.hijriOffset) }
                        val hMonths = stringArrayResource(Res.array.hijri_months)
                        Text(
                            stringResource(Res.string.hijri_date, hijri.day, hMonths.getOrElse(hijri.month - 1) { "" }, hijri.year),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val badge = when {
                        platform.isWeb -> Res.string.web_badge
                        platform.isDevBuild -> Res.string.dev_build_badge
                        else -> null
                    }
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        AssistChip(onClick = {}, label = { Text(stringResource(badge)) })
                    }
                }
                Text(
                    stringResource(Res.string.today_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // الويب بلا موقع: لا رقم يُعرض، بل يُطلب اختيار المدينة هنا مباشرة.
                var located by remember { mutableStateOf(platform.location != null) }
                if (!located && !platform.fallbackToCairo) {
                    Text(stringResource(Res.string.pick_city_prompt), style = MaterialTheme.typography.titleMedium)
                    LocationSection(platform) { located = platform.location != null }
                } else {
                    RamadanCard(platform, now, tick)
                    NextPrayerCard(platform, now, tick, onOpenPrayer)
                }
                AdhkarTodayCard(platform, now, onOpenAdhkar)
                Card(onClick = onOpenStats, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.stats_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(Res.string.stats_card_body), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                Card(onClick = onOpenNawafil, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.nawafil_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(Res.string.nawafil_card_body), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                if (platform.account.available) {
                    Card(onClick = onOpenGoals, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(Res.string.goals_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.goals_card_body), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                val khatma = remember(tick, date) { khatmaToday(platform) }
                Card(onClick = onOpenKhatma, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.khatma_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                khatma == null -> stringResource(Res.string.khatma_card_none)
                                khatma.finished -> stringResource(Res.string.khatma_card_finished)
                                khatma.leftToday == 0 -> stringResource(Res.string.khatma_card_done)
                                else -> stringResource(Res.string.khatma_card_left, khatma.leftToday)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                val hifzLeft = remember(tick, date) { hifzLeftToday(platform) }
                Card(onClick = onOpenHifz, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.hifz_today), style = MaterialTheme.typography.titleMedium)
                        Text(
                            when (hifzLeft) {
                                null -> stringResource(Res.string.section_wird_body)
                                0 -> stringResource(Res.string.hifz_card_all_done)
                                else -> stringResource(Res.string.hifz_card_left, hifzLeft)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Card(onClick = onOpenMushaf, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.section_mushaf_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(Res.string.section_mushaf_body),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Card(onClick = onOpenListen, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.section_listen_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(Res.string.section_listen_body),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                todaySections.forEach { (title, body) -> ComingSoonCard(title, body) }
                LegalLinks(platform)
            }
        }
    }
}

@Composable
private fun NextPrayerCard(platform: MahyayPlatform, now: kotlin.time.Instant, tick: Int, onOpen: () -> Unit) {
    val minute = now.epochSeconds / 60
    val next = remember(minute, tick) { platform.nextPrayer(now) }
    val level = remember(tick) { platform.adhanStatus() }
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusDot(level)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.next_prayer), style = MaterialTheme.typography.labelLarge)
                if (next != null) {
                    val (prayer, at) = next
                    val mins = ((at - now).inWholeMinutes).coerceAtLeast(0)
                    Text(
                        stringResource(Res.string.next_prayer_line, prayerName(prayer), formatTime(at, platform.displayZone())),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        stringResource(Res.string.next_prayer_remaining, (mins / 60).toInt(), (mins % 60).toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (level != StatusLevel.OK) {
                    Text(
                        stringResource(if (level == StatusLevel.WARN) Res.string.adhan_card_warn else Res.string.adhan_card_bad),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ComingSoonCard(title: StringResource, body: StringResource) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    stringResource(Res.string.coming_soon),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
fun StatusDot(level: StatusLevel, modifier: Modifier = Modifier) {
    val (color, label) = when (level) {
        StatusLevel.OK -> Color(0xFF2E7D32) to stringResource(Res.string.status_ok)
        StatusLevel.WARN -> Color(0xFFF9A825) to stringResource(Res.string.status_warn)
        StatusLevel.BAD -> Color(0xFFC62828) to stringResource(Res.string.status_bad)
    }
    Surface(
        color = color,
        shape = CircleShape,
        modifier = modifier
            .size(14.dp)
            .semantics { contentDescription = label },
    ) {}
}

/** روابط سياسة الخصوصية وشروط الاستخدام (يشترط Google Play إتاحتها من داخل التطبيق). */
@Composable
private fun LegalLinks(platform: MahyayPlatform) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        androidx.compose.material3.TextButton(onClick = { uri.openUri(platform.legalBaseUrl + "privacy.html") }) {
            Text(stringResource(Res.string.privacy_policy), style = MaterialTheme.typography.bodySmall)
        }
        androidx.compose.material3.TextButton(onClick = { uri.openUri(platform.legalBaseUrl + "terms.html") }) {
            Text(stringResource(Res.string.terms_of_use), style = MaterialTheme.typography.bodySmall)
        }
    }
}
