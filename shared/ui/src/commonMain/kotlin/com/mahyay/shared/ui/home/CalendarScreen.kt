package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.core.model.HijriDate
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.sunnah_evidence
import com.mahyay.shared.ui.res.today_ramadan_in
import com.mahyay.shared.ui.res.close
import com.mahyay.shared.ui.res.occasion_today
import com.mahyay.shared.ui.res.occasions_upcoming
import com.mahyay.shared.ui.res.calendar_legend_occasion
import com.mahyay.shared.ui.res.calendar_hijri_note
import com.mahyay.shared.ui.res.calendar_legend_today
import com.mahyay.shared.ui.res.calendar_legend_white
import com.mahyay.shared.ui.res.calendar_next_month
import com.mahyay.shared.ui.res.calendar_prev_month
import com.mahyay.shared.ui.res.calendar_title
import com.mahyay.shared.ui.res.calendar_weekdays_short
import com.mahyay.shared.ui.res.gregorian_months
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.hijri_month_year
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringArrayResource

/** أيام الشهر الهجري الذي فيه [anchor]: كل يوم بتاريخه الميلادي. */
internal fun MahyayPlatform.hijriMonthDays(anchor: LocalDate): List<Pair<LocalDate, HijriDate>> {
    fun h(d: LocalDate) = Hijri.forDate(hijriCalendar, d, hijriOffset)
    val start = anchor.minus(h(anchor).day - 1, DateTimeUnit.DAY)
    val month = h(start).month
    return (0 until 31).map { start.plus(it, DateTimeUnit.DAY) }.map { it to h(it) }.takeWhile { it.second.month == month }
}

/** أول عمود سبت (أسبوع مصر): السبت=0 … الجمعة=6. */
private fun DayOfWeek.saturdayIndex(): Int = (ordinal + 2) % 7

/** التقويم الهجري: الشهر بأيامه الميلادية، واليوم والأيام البيض مميزة. المناسبات تُضاف من مجموعة occasions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val today = remember { khatmaDate(platform) }
    var anchor by remember { mutableStateOf(today) }
    val hMonths = stringArrayResource(Res.array.hijri_months)
    val scheme = MaterialTheme.colorScheme
    val occasions = remember { OccasionsCache.load(platform) }
    val upcoming = remember(occasions) { com.mahyay.core.domain.occasions.Occasions.upcoming(occasions, today, platform.hijriCalendar, platform.hijriOffset) }
    var opened by remember { mutableStateOf<com.mahyay.core.domain.occasions.UpcomingOccasion?>(null) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.calendar_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            opened?.let { OccasionDialog(it) { opened = null } }
            PageColumnNoInsets {
                SectionCard {
                    HijriMonth(platform, today, anchor, { anchor = it }, occasions)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Legend(scheme.primary, stringResource(Res.string.calendar_legend_today))
                        Legend(scheme.secondaryContainer, stringResource(Res.string.calendar_legend_white))
                        if (occasions.isNotEmpty()) Legend(scheme.tertiary, stringResource(Res.string.calendar_legend_occasion))
                    }
                }
                if (upcoming.isNotEmpty()) {
                    SectionCard {
                        CardTitle(stringResource(Res.string.occasions_upcoming))
                        upcoming.take(8).forEach { u -> OccasionRow(u, hMonths) { opened = u } }
                    }
                }
                SectionCard(container = scheme.secondaryContainer) {
                    Text(stringResource(Res.string.calendar_hijri_note), style = MaterialTheme.typography.bodyMedium, color = scheme.onSecondaryContainer)
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.padding(2.dp).clip(RoundedCornerShape(4.dp)).background(color).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp)).height(12.dp).padding(horizontal = 6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun OccasionRow(u: com.mahyay.core.domain.occasions.UpcomingOccasion, hMonths: List<String>, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.material3.Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.clip(RoundedCornerShape(14.dp)).background(if (u.daysLeft == 0) scheme.primary else scheme.secondaryContainer).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val fg = if (u.daysLeft == 0) scheme.onPrimary else scheme.onSecondaryContainer
                Text(ar(u.occasion.hijriDay ?: 1), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
                Text(hMonths.getOrElse(u.occasion.hijriMonth - 1) { "" }, style = MaterialTheme.typography.labelSmall, color = fg)
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(u.occasion.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (u.occasion.description.isNotBlank()) Text(u.occasion.description.lineSequence().first(), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
            }
            Text(
                if (u.daysLeft == 0) stringResource(Res.string.occasion_today) else stringResource(Res.string.today_ramadan_in, u.daysLeft),
                style = MaterialTheme.typography.labelMedium, color = scheme.primary,
            )
        }
    }
}

/** تفاصيل المناسبة: الموعد، والوصف، والدليل بمصدره كما أدخله المدير (منقولاً حرفياً). */
@Composable
internal fun OccasionDialog(u: com.mahyay.core.domain.occasions.UpcomingOccasion, onDismiss: () -> Unit) {
    val hMonths = stringArrayResource(Res.array.hijri_months)
    val gMonths = stringArrayResource(Res.array.gregorian_months)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) } },
        title = { Text(u.occasion.name) },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    arabicNumerals("${u.occasion.hijriDay?.let { "$it " } ?: ""}${hMonths.getOrElse(u.occasion.hijriMonth - 1) { "" }} — ${u.date.day} ${gMonths.getOrElse(u.date.month.number - 1) { "" }} ${u.date.year}"),
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (u.daysLeft == 0) stringResource(Res.string.occasion_today) else stringResource(Res.string.today_ramadan_in, u.daysLeft),
                    style = MaterialTheme.typography.labelMedium,
                )
                if (u.occasion.description.isNotBlank()) Text(u.occasion.description, style = MaterialTheme.typography.bodyMedium)
                u.occasion.evidence?.let { ev ->
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(stringResource(Res.string.sunnah_evidence), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text(ev, style = MaterialTheme.typography.bodyMedium)
                        u.occasion.evidenceSource?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        },
    )
}

/** شهر هجري بأيامه الميلادية وتنقّل بين الشهور. مع [onPick] يصير اختياراً لتاريخ، ويُحاط اليوم بإطار. */
@Composable
internal fun HijriMonth(
    platform: MahyayPlatform,
    today: LocalDate,
    anchor: LocalDate,
    onAnchor: (LocalDate) -> Unit,
    occasions: List<com.mahyay.core.domain.occasions.Occasion>,
    selected: LocalDate? = null,
    canPick: (LocalDate) -> Boolean = { true },
    onPick: ((LocalDate) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val days = remember(anchor) { platform.hijriMonthDays(anchor) }
    val hMonths = stringArrayResource(Res.array.hijri_months)
    val gMonths = stringArrayResource(Res.array.gregorian_months)
    val weekdays = stringArrayResource(Res.array.calendar_weekdays_short)
    val first = days.first()
    val last = days.last()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val prev = stringResource(Res.string.calendar_prev_month)
        OutlinedIconButton(onClick = { onAnchor(first.first.minus(1, DateTimeUnit.DAY)) }, modifier = Modifier.semantics { contentDescription = prev }) { Text("›") }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(Res.string.hijri_month_year, hMonths.getOrElse(first.second.month - 1) { "" }, ar(first.second.year)),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            )
            Text(
                "${gMonths.getOrElse(first.first.month.number - 1) { "" }} ${ar(first.first.year)} – ${gMonths.getOrElse(last.first.month.number - 1) { "" }} ${ar(last.first.year)}",
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
            )
        }
        val next = stringResource(Res.string.calendar_next_month)
        OutlinedIconButton(onClick = { onAnchor(last.first.plus(1, DateTimeUnit.DAY)) }, modifier = Modifier.semantics { contentDescription = next }) { Text("‹") }
    }
    Row {
        weekdays.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
    }
    val lead = first.first.dayOfWeek.saturdayIndex()
    val cells: List<Pair<LocalDate, HijriDate>?> = List(lead) { null } + days
    cells.chunked(7).forEach { week ->
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0 until 7).forEach { i ->
                val cell = week.getOrNull(i)
                Box(Modifier.weight(1f).height(48.dp), contentAlignment = Alignment.Center) {
                    if (cell != null) {
                        val (g, h) = cell
                        val isToday = if (onPick == null) g == today else g == selected
                                    val off = onPick != null && !canPick(g)
                        val white = h.day in 13..15
                        val hasOccasion = com.mahyay.core.domain.occasions.Occasions.on(occasions, h.month, h.day).isNotEmpty()
                        val bg = when {
                            isToday -> scheme.primary
                            white -> scheme.secondaryContainer
                            else -> Color.Transparent
                        }
                        val fg = if (isToday) scheme.onPrimary else if (off) scheme.onSurface.copy(alpha = 0.35f) else scheme.onSurface
                        Column(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(bg)
                                            .then(if (onPick != null && g == today && !isToday) Modifier.border(1.dp, scheme.primary, RoundedCornerShape(12.dp)) else Modifier)
                                            .then(if (onPick != null && !off) Modifier.selectable(selected = isToday, role = Role.Button) { onPick(g) } else Modifier),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(ar(h.day), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
                            Text(ar(g.day), style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f))
                            if (hasOccasion) Box(Modifier.padding(top = 1.dp).clip(RoundedCornerShape(3.dp)).background(if (isToday) scheme.onPrimary else scheme.tertiary).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
            }
        }
    }
    }
}
