package com.mahyay.shared.ui

import androidx.compose.foundation.background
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
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.palm.PalmDay
import com.mahyay.core.domain.palm.PalmMonth
import com.mahyay.core.domain.palm.PalmTree
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.shared.ui.res.*
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringArrayResource

/**
 * «نخلة اليوم»: الجذع هو الصلوات الخمس (أساس ثابت)، والسعف صلاة في أول وقتها وأهداف «أهدافي» نفسها.
 * كل شهر هجري بستان جديد، والشهور السابقة تبقى في الإحصائيات. تُحسب كلها من السجل، فلا تسجيل مرتين.
 */
private const val PREF_PALM_ON = "palm.on"
private const val PREF_PALM_CHALLENGE = "palm.challenge"
private const val STATS_MONTHS = 6

private class PalmSource(val platform: MahyayPlatform, val excused: Set<LocalDate>, val prayers: Map<LocalDate, Map<String, String>>, val goals: List<Goal>, val challenge: String?, val loaded: Boolean) {
    fun day(d: LocalDate): PalmDay = PalmTree.day(d, prayers[d].orEmpty(), goals, PalmTree.challengeOn(challenge, d), platform.displayZone(), d in excused)
    fun month(any: LocalDate, until: LocalDate) = PalmMonth(PalmTree.monthOf(any, platform::hijriKeyOf).filter { it <= until }.map(::day))
}

@Composable
private fun rememberPalmSource(platform: MahyayPlatform, today: LocalDate, tick: Int): PalmSource {
    val user by platform.account.user.collectAsState()
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var goals by remember { mutableStateOf<List<Goal>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(user?.uid, tick) {
        if (user == null) { profile = null; goals = emptyList() }
        else {
            profile = platform.account.loadProfile() ?: profile
            goals = platform.account.loadGoals()?.let { syncLinkedGoals(platform, it, today) } ?: goals
        }
        loaded = true
    }
    return remember(profile, goals, tick, loaded) { PalmSource(platform, excusedDays(platform), merged(platform, profile).first, goals, platform.readPref(PREF_PALM_CHALLENGE), loaded || user == null) }
}

@Composable
private fun palmMessage(p: PalmDay): String = when {
    p.excused -> stringResource(if (p.fruitful) Res.string.palm_fruit else Res.string.palm_excused)
    p.fruitful && p.fronds == p.slots -> stringResource(Res.string.palm_full)
    p.fruitful -> stringResource(Res.string.palm_fruit)
    p.prayers == PalmDay.PRAYERS && p.early < p.challenge -> stringResource(Res.string.palm_trunk_only)
    p.prayers == PalmDay.PRAYERS -> stringResource(Res.string.palm_one_goal)
    p.prayers + p.fronds > 0 -> stringResource(Res.string.palm_growing)
    else -> stringResource(Res.string.palm_start_day)
}

/** بطاقة الرئيسية لمن اختار إظهارها. */
@Composable
internal fun PalmTodayCard(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpen: () -> Unit) {
    if (remember(tick) { platform.readPref(PREF_PALM_ON) } != "1") return
    val palm = rememberPalmSource(platform, date, tick).day(date)
    SectionCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PalmView(palm, Modifier.size(width = 92.dp, height = 84.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                CardTitle(stringResource(Res.string.kids_palm_title))
                Text(stringResource(Res.string.palm_line, palm.early, palm.goalsDone), style = MaterialTheme.typography.bodyMedium)
                Text(palmMessage(palm), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PalmScreen(platform: MahyayPlatform, onBack: () -> Unit, onOpenGoals: () -> Unit, onOpenPrayer: () -> Unit, onOpenAccount: () -> Unit) {
    val resume = platform.rememberResumeTick()
    var reload by remember { mutableIntStateOf(0) }
    val tick = resume * 1000 + reload
    val date = remember(resume) { khatmaDate(platform) }
    val source = rememberPalmSource(platform, date, tick)
    val user by platform.account.user.collectAsState()
    val today = source.day(date)
    var shown by remember { mutableStateOf(platform.readPref(PREF_PALM_ON) == "1") }
    var monthDay by remember(date) { mutableStateOf(date) }
    val scope = rememberCoroutineScope()
    val type = MaterialTheme.typography
    val scheme = MaterialTheme.colorScheme
    val muted = scheme.onSurfaceVariant

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.kids_palm_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Box(Modifier.padding(inner)) {
            PageColumnNoInsets {
                SectionCard {
                    val desc = stringResource(Res.string.palm_desc, today.prayers, today.early, today.goalsDone)
                    PalmView(today, Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = desc })
                    Text(palmMessage(today), style = type.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Figure(if (today.excused) stringResource(Res.string.excused_short) else stringResource(Res.string.palm_of, today.prayers, PalmDay.PRAYERS), stringResource(Res.string.palm_part_trunk), Modifier.weight(1f))
                        Figure(ar(today.early), stringResource(Res.string.palm_part_early), Modifier.weight(1f))
                        Figure(if (today.goals == 0) ar(0) else stringResource(Res.string.palm_of, today.goalsDone, today.goals), stringResource(Res.string.palm_part_goals), Modifier.weight(1f))
                    }
                }
                // أول الوقت
                if (!today.excused) SectionCard {
                    CardTitle(stringResource(Res.string.palm_early_title), stringResource(Res.string.palm_of, today.early, today.challenge))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("fajr" to Res.string.prayer_fajr, "dhuhr" to Res.string.prayer_dhuhr, "asr" to Res.string.prayer_asr, "maghrib" to Res.string.prayer_maghrib, "isha" to Res.string.prayer_isha).forEach { (key, label) ->
                            val status = PrayerStatus.of(source.prayers[date]?.get(key))
                            val color = status?.let { statusColor(it) } ?: muted
                            Column(
                                Modifier.weight(1f).clip(MaterialTheme.shapes.medium).background(color.copy(alpha = 0.12f)).padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                androidx.compose.material3.Icon(
                                    org.jetbrains.compose.resources.painterResource(if (status == null) Res.drawable.ic_clock else statusIcon(status)),
                                    stringResource(if (status == PrayerStatus.EARLY) Res.string.track_early else if (status == null) Res.string.palm_not_logged else Res.string.palm_logged),
                                    tint = color.copy(alpha = if (status == null) 0.45f else 1f), modifier = Modifier.size(20.dp),
                                )
                                Text(stringResource(label), style = type.labelMedium, maxLines = 1)
                            }
                        }
                    }
                    Text(stringResource(Res.string.palm_early_body), style = type.bodyMedium, color = muted)
                    Choice(stringResource(Res.string.palm_challenge), 1..5, today.challenge) {
                        platform.writePref(PREF_PALM_CHALLENGE, PalmTree.withChallenge(platform.readPref(PREF_PALM_CHALLENGE), date, it)); reload++
                    }
                    TextButton(onClick = onOpenPrayer) { Text(stringResource(Res.string.palm_log_prayer)) }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Hadith(Res.string.palm_hadith, Res.string.palm_hadith_ref)
                    }
                }
                // الأهداف: هي نفسها أهداف «أهدافي»
                SectionCard {
                    CardTitle(stringResource(Res.string.palm_goals_title), if (user != null) stringResource(Res.string.palm_of, today.goalsDone, today.goals) else null)
                    if (user == null) {
                        Text(stringResource(Res.string.palm_goals_guest), style = type.bodyMedium, color = muted)
                        TextButton(onClick = onOpenAccount) { Text(stringResource(Res.string.palm_sign_in)) }
                    } else {
                        Text(stringResource(Res.string.palm_goals_body), style = type.bodyMedium, color = muted)
                        val list = PalmTree.goalsOn(source.goals, date, platform.displayZone()).sortedBy { it.id }
                        if (list.isEmpty() && source.loaded) Text(stringResource(Res.string.palm_goals_none), style = type.bodyMedium)
                        list.forEach { g ->
                            val quran = if (g.linkedToQuran) quranGoalProgress(platform, g, date) else null
                            val done = PalmTree.doneFor(g, date)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                GoalIcon(g)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(g.title, style = type.bodyLarge)
                                    if (quran != null) Text(stringResource(Res.string.goals_quran_today, quran.first, quran.second), style = type.bodySmall, color = muted)
                                }
                                // ما اكتمل وحده من المصحف، أو اكتمل عدده هذا الأسبوع، لا يُلغى من هنا.
                                Checkbox(checked = done, enabled = !done || (g.doneOn(date) && !(quran != null && quran.first >= quran.second)), onCheckedChange = { on ->
                                    scope.launch { setGoalDoneLinked(platform, g, date, on); reload++ }
                                })
                            }
                        }
                        TextButton(onClick = onOpenGoals) { Text(stringResource(Res.string.palm_manage_goals)) }
                    }
                }
                // بستان الشهر
                SectionCard {
                    val key = platform::hijriKeyOf
                    val days = remember(monthDay) { PalmTree.monthOf(monthDay, key) }
                    val month = source.month(monthDay, date)
                    CardTitle(stringResource(Res.string.palm_month, monthName(platform, monthDay)), stringResource(Res.string.palm_month_fruit, month.fruitful))
                    days.chunked(7).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            row.forEach { d ->
                                Column(
                                    Modifier.weight(1f).clip(MaterialTheme.shapes.small).background(if (d == date) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent).padding(vertical = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    PalmView(source.day(d), Modifier.fillMaxWidth().height(42.dp), future = d > date)
                                    Text(ar(Hijri.forDate(platform.hijriCalendar, d, platform.hijriOffset).day), style = type.labelSmall, color = muted)
                                }
                            }
                            repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { monthDay = days.first().minus(1, DateTimeUnit.DAY) }) { Text(stringResource(Res.string.palm_prev)) }
                        TextButton(enabled = days.last() < date, onClick = { monthDay = days.last().plus(1, DateTimeUnit.DAY) }) { Text(stringResource(Res.string.palm_next)) }
                    }
                    Text(stringResource(Res.string.palm_month_body), style = type.bodySmall, color = muted)
                }
                SectionCard {
                    CardTitle(stringResource(Res.string.palm_how))
                    listOf(Res.string.palm_how_1, Res.string.palm_how_2, Res.string.palm_how_3, Res.string.palm_how_4).forEach { Text(stringResource(it), style = type.bodyMedium) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.palm_show_home), style = type.titleSmall, modifier = Modifier.weight(1f))
                        val label = stringResource(Res.string.palm_show_home)
                        Switch(checked = shown, onCheckedChange = { shown = it; platform.writePref(PREF_PALM_ON, if (it) "1" else "0") }, modifier = Modifier.semantics { contentDescription = label })
                    }
                }
            }
        }
    }
}

@Composable
private fun monthName(platform: MahyayPlatform, d: LocalDate): String {
    val h = Hijri.forDate(platform.hijriCalendar, d, platform.hijriOffset)
    return stringArrayResource(Res.array.hijri_months).getOrElse(h.month - 1) { "" }
}

@Composable
private fun Hadith(text: org.jetbrains.compose.resources.StringResource, ref: org.jetbrains.compose.resources.StringResource) {
    Text(
        stringResource(text), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary,
        fontFamily = androidx.compose.ui.text.font.FontFamily(org.jetbrains.compose.resources.Font(Res.font.amiri_quran)),
        style = MaterialTheme.typography.titleMedium.copy(lineHeight = androidx.compose.ui.unit.TextUnit(36f, androidx.compose.ui.unit.TextUnitType.Sp)),
    )
    Text(stringResource(ref), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Figure(value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** «نخلتي» في الإحصائيات: هذا الشهر، وآخر ستة أشهر هجرية. */
@Composable
internal fun PalmStatsCard(platform: MahyayPlatform, today: LocalDate, onOpen: () -> Unit) {
    val source = rememberPalmSource(platform, today, platform.rememberResumeTick())
    val months = remember(source) { PalmTree.lastMonths(today, STATS_MONTHS, platform::hijriKeyOf).map { it to source.month(it, today) } }
    val now = months.last().second
    val type = MaterialTheme.typography
    SectionCard(onClick = onOpen) {
        CardTitle(stringResource(Res.string.palm_stats_title), monthName(platform, today))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Figure(ar(now.fruitful), stringResource(Res.string.palm_stats_fruit), Modifier.weight(1f))
            Figure(ar(now.early), stringResource(Res.string.palm_stats_early), Modifier.weight(1f))
            Figure(ar(now.goalsDone), stringResource(Res.string.palm_stats_goals), Modifier.weight(1f))
        }
        Text(stringResource(Res.string.palm_stats_months), style = type.titleSmall)
        val top = months.maxOf { it.second.fruitful }.coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().height(122.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            months.forEach { (first, m) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ar(m.fruitful), style = type.labelMedium)
                    Box(Modifier.fillMaxWidth(0.7f).height((4 + 56 * m.fruitful / top).dp).clip(MaterialTheme.shapes.small).background(if (m.fruitful > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
                    Text(monthName(platform, first), style = type.labelSmall, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.height(38.dp))
                }
            }
        }
    }
}
