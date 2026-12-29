package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.fasting.FastingScheduler
import com.mahyay.core.domain.fasting.FastingSettings
import com.mahyay.core.domain.fasting.QadaPlan
import com.mahyay.core.domain.fasting.ScheduleWarning
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.qada_delete
import com.mahyay.shared.ui.res.qada_done
import com.mahyay.shared.ui.res.qada_done_list
import com.mahyay.shared.ui.res.qada_done_today
import com.mahyay.shared.ui.res.qada_finished
import com.mahyay.shared.ui.res.qada_how_many
import com.mahyay.shared.ui.res.qada_intro
import com.mahyay.shared.ui.res.qada_next_days
import com.mahyay.shared.ui.res.qada_remaining
import com.mahyay.shared.ui.res.qada_save
import com.mahyay.shared.ui.res.qada_deadline
import com.mahyay.shared.ui.res.qada_title
import com.mahyay.shared.ui.res.qada_undo
import com.mahyay.shared.ui.res.qada_warn_insufficient
import com.mahyay.shared.ui.res.qada_warn_tight
import com.mahyay.shared.ui.res.qada_weekdays
import com.mahyay.shared.ui.res.qada_reminder_note
import com.mahyay.shared.ui.res.weekday_names
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.stringArrayResource

internal const val PREF_QADA = "qada.state"

/**
 * قضاء رمضان: عدد الأيام وأيام الأسبوع المفضّلة، فتُقترح الأيام حتى رمضان القادم
 * (بلا رمضان ولا العيدين ولا التشريق)، ويُعلَّم ما صامه المستخدم. على الجهاز فقط.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QadaScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val today = remember { khatmaDate(platform) }
    var plan by remember { mutableStateOf(QadaPlan.decode(platform.readPref(PREF_QADA))) }
    fun save(p: QadaPlan?) { plan = p; platform.writePref(PREF_QADA, QadaPlan.encode(p)) }
    val weekdays = stringArrayResource(Res.array.weekday_names) // الاثنين أولاً (ISO 1..7)
    val hMonths = stringArrayResource(Res.array.hijri_months)
    fun dateText(d: kotlinx.datetime.LocalDate): String {
        val h = Hijri.forDate(platform.hijriCalendar, d, platform.hijriOffset)
        return weekdays.getOrElse(d.dayOfWeek.ordinal) { "" } + " " + ar(h.day) + " " + hMonths.getOrElse(h.month - 1) { "" } +
            " — " + ar(d.day) + "/" + ar(d.month.ordinal + 1)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(Res.string.qada_title)) }, navigationIcon = { BackPill(onClick = onBack) }) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            PageColumnNoInsets {
                Text(stringResource(Res.string.qada_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val p = plan
                if (p == null) {
                    var count by remember { mutableIntStateOf(7) }
                    var days by remember { mutableStateOf(setOf(1, 4)) }
                    SectionCard {
                        CardTitle(stringResource(Res.string.qada_how_many))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(enabled = count > 1, onClick = { count-- }) { Text("−") }
                            Text(daysText(count), style = MaterialTheme.typography.titleLarge)
                            OutlinedButton(enabled = count < 30, onClick = { count++ }) { Text("+") }
                        }
                        Text(stringResource(Res.string.qada_weekdays), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..7).forEach { iso ->
                                FilterChip(selected = iso in days, onClick = {
                                    days = if (iso in days) (days - iso).ifEmpty { days } else days + iso
                                }, label = { Text(weekdays.getOrElse(iso - 1) { "" }) })
                            }
                        }
                        Button(onClick = { save(QadaPlan(count, days)) }) { Text(stringResource(Res.string.qada_save)) }
                    }
                } else {
                    val schedule = remember(p, today) {
                        p.schedule({ d -> FastingScheduler(platform.hijriCalendar, platform.hijriOffset, FastingSettings(automaticDays = d)) }, today)
                    }
                    SectionCard {
                        if (p.remaining == 0) {
                            CardTitle(stringResource(Res.string.qada_finished))
                        } else {
                            CardTitle(stringResource(Res.string.qada_remaining, daysText(p.remaining), ar(p.total)))
                            ProgressBar((p.total - p.remaining).toFloat() / p.total)
                            Text(
                                stringResource(Res.string.qada_deadline, dateText(schedule.nextRamadan), daysText(today.daysUntil(schedule.nextRamadan))),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            when (schedule.warning) {
                                ScheduleWarning.INSUFFICIENT -> Text(stringResource(Res.string.qada_warn_insufficient, daysText(schedule.unscheduled)), color = MaterialTheme.colorScheme.error)
                                ScheduleWarning.TIGHT -> Text(stringResource(Res.string.qada_warn_tight), color = MaterialTheme.colorScheme.tertiary)
                                ScheduleWarning.NONE -> {}
                            }
                            if (today !in p.doneDates) Button(onClick = { save(p.markDone(today)) }) { Text(stringResource(Res.string.qada_done_today)) }
                            else Text(stringResource(Res.string.qada_done), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (p.remaining > 0 && schedule.dates.isNotEmpty()) {
                        SectionCard {
                            CardTitle(stringResource(Res.string.qada_next_days))
                            schedule.dates.take(12).forEach { d -> Text(dateText(d), style = MaterialTheme.typography.bodyMedium) }
                            Text(stringResource(Res.string.qada_reminder_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (p.doneDates.isNotEmpty()) {
                        SectionCard {
                            CardTitle(stringResource(Res.string.qada_done_list))
                            p.doneDates.sortedDescending().forEach { d ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(dateText(d), modifier = Modifier.weight(1f))
                                    TextButton(onClick = { save(p.unmark(d)) }) { Text(stringResource(Res.string.qada_undo)) }
                                }
                            }
                        }
                    }
                    TextButton(onClick = { save(null) }) { Text(stringResource(Res.string.qada_delete), color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}
