package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.khatma.KhatmaStore
import com.mahyay.core.domain.tracking.DayStat
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.core.domain.tracking.LocalQuranLog
import com.mahyay.core.domain.tracking.Statistics
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.stats_quran_empty
import com.mahyay.shared.ui.res.stats_quran_hifz
import com.mahyay.shared.ui.res.stats_quran_khatma
import com.mahyay.shared.ui.res.stats_quran_days
import com.mahyay.shared.ui.res.stats_quran_range
import com.mahyay.shared.ui.res.stats_quran_today
import com.mahyay.shared.ui.res.stats_quran_title
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.stats_active_days
import com.mahyay.shared.ui.res.stats_chart_pages
import com.mahyay.shared.ui.res.stats_chart_prayers
import com.mahyay.shared.ui.res.stats_day_bar
import com.mahyay.shared.ui.res.stats_guest_note
import com.mahyay.shared.ui.res.stats_on_time
import com.mahyay.shared.ui.res.stats_points_month
import com.mahyay.shared.ui.res.stats_points_total
import com.mahyay.shared.ui.res.stats_prayers_done
import com.mahyay.shared.ui.res.stats_range_30
import com.mahyay.shared.ui.res.stats_range_7
import com.mahyay.shared.ui.res.stats_streak
import com.mahyay.shared.ui.res.stats_title
import kotlinx.datetime.LocalDate

/** سجلات الضيف على الجهاز، مدموجة مع الحساب إن وُجد (الحساب يغلب في اليوم والصلاة نفسها). */
internal fun merged(platform: MahyayPlatform, profile: UserProfile?): Pair<Map<LocalDate, Map<String, String>>, Map<LocalDate, List<Int>>> {
    val localPrayers = LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG)).days
    // القراءة من مصدرين على الجهاز: خطة الختمة، وصفحات المصحف التي بقيت مفتوحة أو سُجّلت يدوياً.
    val khatmaLog = KhatmaStore.decode(platform.readPref(PREF_KHATMA))?.log.orEmpty()
    val mushafLog = LocalQuranLog.decode(platform.readPref(PREF_QURAN_LOG)).days
    val localQuran = (khatmaLog.keys + mushafLog.keys).associateWith { d -> (khatmaLog[d].orEmpty() + mushafLog[d].orEmpty()).distinct() }
    if (profile == null) return localPrayers to localQuran
    val prayers = (localPrayers.keys + profile.dailyPrayers.keys).associateWith { d -> localPrayers[d].orEmpty() + profile.dailyPrayers[d].orEmpty() }
    val quran = (localQuran.keys + profile.dailyQuran.keys).associateWith { d -> (localQuran[d].orEmpty() + profile.dailyQuran[d].orEmpty()).distinct() }
    return prayers to quran
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier, embedded: Boolean = false, onOpenPalm: () -> Unit = {}) {
    val user by platform.account.user.collectAsState()
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    LaunchedEffect(user?.uid) { profile = if (user != null) platform.account.loadProfile() else null }
    var range by remember { mutableIntStateOf(30) }
    val today = remember { khatmaDate(platform) }
    val summary = remember(profile, range) {
        val (p, q) = merged(platform, profile)
        Statistics.summarize(today, range, p, q, excusedDays(platform))
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = if (embedded) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!embedded) CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.stats_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = range == 7, onClick = { range = 7 }, label = { Text(stringResource(Res.string.stats_range_7)) })
                    FilterChip(selected = range == 30, onClick = { range = 30 }, label = { Text(stringResource(Res.string.stats_range_30)) })
                }
                profile?.let { p ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(Res.string.stats_points_total, p.points), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.stats_points_month, p.monthlyHijriPoints[platform.hijriKeyOf(today)] ?: 0))
                            // أيام العذر على الجهاز وحده، فتُحسب السلسلة المعروضة هنا ولا تُرسل.
                            val streak = maxOf(p.streak, excusedDays(platform).takeIf { it.isNotEmpty() }?.let { ex ->
                                val (pr, qu) = merged(platform, p)
                                com.mahyay.core.domain.tracking.Streak.calculate(pr.filterValues { it.isNotEmpty() }.keys + qu.filterValues { it.isNotEmpty() }.keys + p.dailyAzkar.keys + p.dailyRewards.keys, today, ex)
                            } ?: 0)
                            Text(stringResource(Res.string.stats_streak, streak, maxOf(streak, p.maxStreak)))
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(Res.string.stats_prayers_done, summary.prayersDone), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(Res.string.stats_on_time, summary.onTimeRate))
                        Text(stringResource(Res.string.stats_active_days, summary.activeDays, summary.countedDays))
                    }
                }
                NumbersExplained(platform)
                PalmStatsCard(platform, today, onOpenPalm)
                QuranStatsCard(platform, today, summary)
                BarChart(stringResource(Res.string.stats_chart_prayers), summary.days, max = 5) { it.prayersDone }
                BarChart(stringResource(Res.string.stats_chart_pages), summary.days, max = summary.days.maxOf { it.pages }.coerceAtLeast(1)) { it.pages }
                if (user == null) Text(stringResource(Res.string.stats_guest_note), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** «القرآن الكريم» في الإحصائيات: القراءة اليوم وفي المدة، والختمة، والحفظ. */
@Composable
private fun QuranStatsCard(platform: MahyayPlatform, today: LocalDate, summary: com.mahyay.core.domain.tracking.StatsSummary) {
    val khatma = remember { loadKhatma(platform) }
    val memorized = remember { loadHifz(platform, com.mahyay.core.domain.hifz.HifzEngine(com.mahyay.core.domain.hifz.MadinahIndex, platform.hijriCalendar), today)?.memories?.size }
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Res.drawable.ic_book, true)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 12.dp))
            CardTitle(stringResource(Res.string.stats_quran_title))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuranFigure(ar(summary.days.last().pages), stringResource(Res.string.stats_quran_today), Modifier.weight(1f))
            QuranFigure(ar(summary.pagesRead), stringResource(Res.string.stats_quran_range, ar(summary.days.size)), Modifier.weight(1f))
            QuranFigure(ar(summary.days.count { it.pages > 0 }), stringResource(Res.string.stats_quran_days), Modifier.weight(1f))
        }
        if (khatma != null) {
            val read = com.mahyay.core.domain.khatma.Khatma.readTotal(khatma).coerceAtMost(khatma.totalPages)
            Text(stringResource(Res.string.stats_quran_khatma, ar(read), ar(khatma.totalPages)), style = MaterialTheme.typography.bodyMedium)
            ProgressBar(read.toFloat() / khatma.totalPages)
        }
        if (memorized != null) Text(stringResource(Res.string.stats_quran_hifz, ar(memorized)), style = MaterialTheme.typography.bodyMedium)
        if (khatma == null && memorized == null && summary.pagesRead == 0) {
            Text(stringResource(Res.string.stats_quran_empty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuranFigure(value: String, label: String, modifier: Modifier) {
    Column(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp)).padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun BarChart(title: String, days: List<DayStat>, max: Int, value: (DayStat) -> Int) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            val bar = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceVariant
            Row(Modifier.fillMaxWidth().height(96.dp).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                days.forEach { d ->
                    val v = value(d)
                    val description = stringResource(Res.string.stats_day_bar, d.date.day, d.date.month.ordinal + 1, v)
                    Box(
                        Modifier.weight(1f).fillMaxHeight().background(track, RoundedCornerShape(2.dp)).semantics { contentDescription = description },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        if (v > 0) Box(Modifier.fillMaxWidth().fillMaxHeight(v.toFloat() / max).background(bar, RoundedCornerShape(2.dp)))
                    }
                }
            }
        }
    }
}
