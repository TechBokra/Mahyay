package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.Points
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.domain.tracking.percent
import com.mahyay.shared.ui.res.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource

/** «كيف تُحسب الأرقام؟»: كل رقم ومن أين يأتي وبكم يزيد. القيم من الكود نفسه الذي يحسبها، لا مكتوبة هنا. */
@Composable
internal fun NumbersExplained(platform: MahyayPlatform) {
    var open by rememberSaveable { mutableStateOf(false) }
    var sunan by remember { mutableStateOf(SunanCache.content) }
    var nawafil by remember { mutableStateOf(NawafilCache.content) }
    LaunchedEffect(open) { if (open) { sunan = SunanCache.load(platform); nawafil = NawafilCache.load(platform) } }
    SectionCard {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.num_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(Res.string.num_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(painterResource(Res.drawable.ic_chevron_back), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp).rotate(if (open) -90f else 90f))
        }
        if (!open) return@SectionCard
        Part(stringResource(Res.string.num_points))
        Line(stringResource(Res.string.num_prayer_early), plus(PrayerStatus.EARLY.points))
        Line(stringResource(Res.string.num_prayer_on_time), plus(PrayerStatus.ON_TIME.points))
        Line(stringResource(Res.string.num_prayer_late), plus(PrayerStatus.LATE.points))
        Line(stringResource(Res.string.num_quran_page), plus(Points.QURAN_PAGE))
        Line(stringResource(Res.string.num_dhikr), plus(Points.DHIKR))
        sunan?.all?.map { it.rewardPoints }?.filter { it > 0 }?.let { Range(stringResource(Res.string.num_sunnah), it) }
        nawafil?.items?.map { it.points }?.filter { it > 0 }?.let { Range(stringResource(Res.string.num_nafila), it) }
        Note(stringResource(Res.string.num_points_note))
        Part(stringResource(Res.string.num_goal))
        Note(stringResource(Res.string.num_goal_body))
        Part(stringResource(Res.string.num_stats))
        Note(stringResource(Res.string.num_stats_body))
    }
}

@Composable
private fun plus(n: Int): String = "+" + ar(n)

@Composable
private fun Range(label: String, values: List<Int>) {
    if (values.isEmpty()) return
    val lo = values.min()
    val hi = values.max()
    Line(label, if (lo == hi) plus(lo) else stringResource(Res.string.num_range, lo, hi))
}

@Composable
private fun Part(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Line(label: String, value: String) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
}

/** سطر وزن الهدف: بلغ كم، وماذا يزيده وبكم. */
@Composable
internal fun goalWeight(g: Goal, today: LocalDate, quran: Pair<Int, Int>?): String {
    @Composable
    fun line(done: Int, whole: Int, unit: String) = stringResource(Res.string.goal_weight, percent(done, whole), unit, percent(1, whole).coerceAtLeast(1))
    return when {
        !g.isDaily -> line(g.currentProgress, g.targetAmount, g.unit.ifBlank { stringResource(Res.string.goal_unit_one) })
        g.period != Goal.PERIOD_DAY -> line(g.doneInPeriod(today), g.timesPerPeriod, stringResource(Res.string.goal_unit_day))
        quran != null -> line(quran.first, quran.second, stringResource(Res.string.goal_unit_page))
        else -> stringResource(if (g.doneOn(today)) Res.string.goal_weight_done else Res.string.goal_weight_once)
    }
}
