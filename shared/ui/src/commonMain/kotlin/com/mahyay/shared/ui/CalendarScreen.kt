package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.core.model.HijriDate
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.back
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
import org.jetbrains.compose.resources.stringResource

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
    val days = remember(anchor) { platform.hijriMonthDays(anchor) }
    val hMonths = stringArrayResource(Res.array.hijri_months)
    val gMonths = stringArrayResource(Res.array.gregorian_months)
    val weekdays = stringArrayResource(Res.array.calendar_weekdays_short)
    val scheme = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.calendar_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            PageColumnNoInsets {
                val first = days.first()
                val last = days.last()
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val prev = stringResource(Res.string.calendar_prev_month)
                        OutlinedIconButton(onClick = { anchor = first.first.minus(1, DateTimeUnit.DAY) }, modifier = Modifier.semantics { contentDescription = prev }) { Text("›") }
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
                        OutlinedIconButton(onClick = { anchor = last.first.plus(1, DateTimeUnit.DAY) }, modifier = Modifier.semantics { contentDescription = next }) { Text("‹") }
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
                                        val isToday = g == today
                                        val white = h.day in 13..15
                                        val bg = when {
                                            isToday -> scheme.primary
                                            white -> scheme.secondaryContainer
                                            else -> Color.Transparent
                                        }
                                        val fg = if (isToday) scheme.onPrimary else scheme.onSurface
                                        Column(
                                            Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(bg),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(ar(h.day), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
                                            Text(ar(g.day), style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Legend(scheme.primary, stringResource(Res.string.calendar_legend_today))
                        Legend(scheme.secondaryContainer, stringResource(Res.string.calendar_legend_white))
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
