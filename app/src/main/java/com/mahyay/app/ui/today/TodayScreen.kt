package com.mahyay.app.ui.today

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.stringArrayResource
import com.mahyay.app.adhan.AdhanPrayer
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.AndroidHijriCalendar
import com.mahyay.app.adhan.PrayerTimesEngine
import com.mahyay.core.domain.Hijri
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mahyay.app.adhan.AdhanHealth
import com.mahyay.app.adhan.HealthLevel
import com.mahyay.app.ui.adhan.StatusDot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mahyay.app.R
import com.mahyay.app.ui.theme.MahyayTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private data class TodaySection(
    @StringRes val title: Int,
    @StringRes val body: Int,
)

private val todaySections = listOf(
    TodaySection(R.string.section_adhkar_title, R.string.section_adhkar_body),
    TodaySection(R.string.section_wird_title, R.string.section_wird_body),
    TodaySection(R.string.section_log_title, R.string.section_log_body),
)

/**
 * شاشة «اليوم»: نقطة البداية في M00. محتواها ثابت مؤقتًا؛
 * المواقيت والأذكار والورد والسجل الفعلية تأتي في مراحل لاحقة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(modifier: Modifier = Modifier, onOpenAdhan: () -> Unit = {}) {
    val isDevBuild = booleanResource(R.bool.is_dev_build)
    val todayText = remember {
        LocalDate.now().format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                .withLocale(Locale.forLanguageTag("ar")),
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.today_title),
                        modifier = Modifier.semantics { heading() },
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.today_greeting),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = todayText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    HijriLine()
                }
                if (isDevBuild) {
                    Spacer(Modifier.width(8.dp))
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(R.string.dev_build_badge)) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.today_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AdhanCard(onOpenAdhan)
            todaySections.forEach { section ->
                TodaySectionCard(section)
            }
        }
    }
}

@Composable
private fun HijriLine() {
    val context = LocalContext.current
    val months = stringArrayResource(R.array.hijri_months)
    val text = remember {
        val d = LocalDate.now()
        val h = Hijri.forDate(AndroidHijriCalendar, kotlinx.datetime.LocalDate(d.year, d.monthValue, d.dayOfMonth), AdhanStore(context).hijriOffset)
        context.getString(R.string.hijri_date, h.day, months[h.month - 1], h.year)
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** الصلاة القادمة ووقتها والمتبقي عليها، وحالة الأذان إن لم تكن سليمة. */
@Composable
private fun AdhanCard(onOpen: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            delay(30_000)
        }
    }
    val level = remember(refresh) { AdhanHealth.overall(AdhanHealth.checks(context)) }
    val next = remember(refresh, now.epochSecond / 60) { nextPrayer(context, now) }
    val names = mapOf(
        AdhanPrayer.FAJR to stringResource(R.string.prayer_fajr),
        AdhanPrayer.DHUHR to stringResource(R.string.prayer_dhuhr),
        AdhanPrayer.ASR to stringResource(R.string.prayer_asr),
        AdhanPrayer.MAGHRIB to stringResource(R.string.prayer_maghrib),
        AdhanPrayer.ISHA to stringResource(R.string.prayer_isha),
    )
    val fmt = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("ar")) }
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusDot(level)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.next_prayer), style = MaterialTheme.typography.labelLarge)
                if (next != null) {
                    val (prayer, at) = next
                    val mins = Duration.between(now, at).toMinutes().coerceAtLeast(0)
                    Text(
                        stringResource(R.string.next_prayer_line, names.getValue(prayer), at.atZone(ZoneId.systemDefault()).format(fmt)),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        stringResource(R.string.next_prayer_remaining, mins / 60, mins % 60),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (level != HealthLevel.OK) {
                    Text(
                        when (level) {
                            HealthLevel.WARN -> stringResource(R.string.adhan_card_warn)
                            else -> stringResource(R.string.adhan_card_bad)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun nextPrayer(context: android.content.Context, now: Instant): Pair<AdhanPrayer, Instant>? {
    val engine = PrayerTimesEngine.forContext(context)
    val location = AdhanStore(context).effectiveLocation()
    val today = now.atZone(ZoneId.systemDefault()).toLocalDate()
    for (offset in 0L..1L) {
        val times = engine.timesFor(location, today.plusDays(offset))
        AdhanPrayer.entries.map { it to times.getValue(it) }.firstOrNull { it.second.isAfter(now) }?.let { return it }
    }
    return null
}

@Composable
private fun TodaySectionCard(section: TodaySection, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(section.title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.coming_soon),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = stringResource(section.body),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Preview(showBackground = true, locale = "ar")
@Composable
private fun TodayScreenPreview() {
    MahyayTheme {
        TodayScreen()
    }
}
