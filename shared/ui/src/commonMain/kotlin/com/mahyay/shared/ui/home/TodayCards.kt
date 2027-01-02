package com.mahyay.shared.ui

import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.tracking.trackingKey
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.guest_card_title
import com.mahyay.shared.ui.res.guest_card_body
import com.mahyay.shared.ui.res.onb_sign_in
import com.mahyay.shared.ui.res.occasion_passed
import com.mahyay.shared.ui.res.goals_quran_today
import com.mahyay.shared.ui.res.occasion_this_month
import com.mahyay.shared.ui.res.occasions_month_none
import com.mahyay.shared.ui.res.occasions_month_title
import com.mahyay.shared.ui.res.tile_goals
import com.mahyay.shared.ui.res.whole_month
import com.mahyay.shared.ui.res.occasions_open_calendar
import com.mahyay.shared.ui.res.occasion_in
import com.mahyay.shared.ui.res.occasion_today
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.ic_check
import com.mahyay.shared.ui.res.khatma_card_done
import com.mahyay.shared.ui.res.khatma_card_finished
import com.mahyay.shared.ui.res.khatma_card_left
import com.mahyay.shared.ui.res.khatma_title
import com.mahyay.shared.ui.res.quick_mushaf
import com.mahyay.shared.ui.res.surah_names
import com.mahyay.shared.ui.res.today_continue_open
import com.mahyay.shared.ui.res.today_continue_start
import com.mahyay.shared.ui.res.today_continue_title
import com.mahyay.shared.ui.res.today_juz
import com.mahyay.shared.ui.res.today_points
import com.mahyay.shared.ui.res.today_points_guest
import com.mahyay.shared.ui.res.today_prayers_count
import com.mahyay.shared.ui.res.today_prayers_title
import com.mahyay.shared.ui.res.excused_today
import com.mahyay.shared.ui.res.today_stats_link
import com.mahyay.shared.ui.res.today_streak
import com.mahyay.shared.ui.res.today_streak_label
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.time.Instant

@Composable
internal fun ContinueReading(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpenMushaf: () -> Unit, onOpenKhatma: () -> Unit) {
    val book = readerBook(platform, tick)
    // الصفحة في مصحف القارئ: المحفوظ صفحة المدينة، ومعها صفحة الشمرلي بالضبط إن قرأ فيه.
    val page = remember(tick, book) {
        val marked = platform.readPref(PREF_BOOKMARK_PAGE)
        (marked ?: platform.readPref(PREF_LAST_PAGE))?.toIntOrNull()?.takeIf { it in 1..604 }?.let {
            if (book is MushafBook.Shamarly) ExactPage(platform, if (marked != null) PREF_SHAMARLY_BOOKMARK else PREF_SHAMARLY_PAGE).read(it, book) else it
        }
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
            val first = remember(page, book) { book.first(page) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(width = 56.dp, height = 72.dp).clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(arabicDigits(book.label(page)), fontFamily = FontFamily(Font(Res.font.amiri_quran)), fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(names.getOrElse(first.surah - 1) { "" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(Res.string.today_juz, ar(QuranIndex.juz(first)), ar(book.label(page)), ar(book.label(book.count))),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProgressBar(page / book.count.toFloat())
                }
            }
            Button(onClick = onOpenMushaf) { Text(stringResource(Res.string.today_continue_open, ar(book.label(page)))) }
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
internal fun TodayPrayers(platform: MahyayPlatform, date: LocalDate, tick: Int, now: Instant, onOpen: () -> Unit) {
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
internal fun PointsStrip(platform: MahyayPlatform, onOpenStats: () -> Unit, onOpenAccount: () -> Unit) {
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
internal fun MonthOccasionsCard(platform: MahyayPlatform, today: LocalDate, tick: Int, onOpenCalendar: () -> Unit) {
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
internal fun GoalsTodayCard(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpen: () -> Unit) {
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
