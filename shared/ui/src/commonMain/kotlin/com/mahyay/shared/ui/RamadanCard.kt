package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.fasting.RamadanClock
import com.mahyay.core.domain.fasting.RamadanPhase
import com.mahyay.core.model.HijriDate
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.next_prayer_remaining
import com.mahyay.shared.ui.res.ramadan_card_title
import com.mahyay.shared.ui.res.ramadan_countdown
import com.mahyay.shared.ui.res.ramadan_countdown_note
import com.mahyay.shared.ui.res.ramadan_first_night
import com.mahyay.shared.ui.res.ramadan_iftar_line
import com.mahyay.shared.ui.res.ramadan_imsak_lead_line
import com.mahyay.shared.ui.res.ramadan_imsak_line
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant

/** دقائق الإمساك الاحتياطي قبل الفجر: 10 بقرار صاحب المنتج (2026-12-22). وقت الفجر نفسه لا يتغير. */
internal const val DEFAULT_IMSAK_LEAD = 10
internal const val PREF_IMSAK_LEAD = "ramadan.imsakLead"

private sealed interface RamadanView {
    data class Live(val fastDay: HijriDate, val phase: RamadanPhase, val firstNight: Boolean) : RamadanView
    data class Countdown(val days: Int) : RamadanView
}

private fun MahyayPlatform.hijriOf(date: LocalDate) = Hijri.forDate(hijriCalendar, date, hijriOffset)

private fun MahyayPlatform.ramadanView(now: Instant): RamadanView? {
    val zone = displayZone()
    val date = now.toLocalDateTime(zone).date
    val today = dayTimes(date) ?: return null
    val tomorrow = dayTimes(date.plus(1, DateTimeUnit.DAY)) ?: return null
    val lead = readPref(PREF_IMSAK_LEAD)?.toIntOrNull()?.coerceIn(0, 60) ?: DEFAULT_IMSAK_LEAD
    val phase = RamadanClock.phase(now, today, tomorrow, lead)
    // يوم الصوم المعنيّ: اليوم نهاراً وقبل الفجر، وغداً بعد المغرب.
    val afterMaghrib = phase is RamadanPhase.Night && phase.fajr == tomorrow[com.mahyay.core.model.Prayer.FAJR]
    val fastDate = if (afterMaghrib) date.plus(1, DateTimeUnit.DAY) else date
    val fastDay = hijriOf(fastDate)
    if (fastDay.isRamadan) {
        val firstNight = phase is RamadanPhase.Night && fastDay.day == 1
        return RamadanView.Live(fastDay, phase, firstNight)
    }
    if (hijriOf(date).month == 8) {
        val days = (1..30).firstOrNull { hijriOf(date.plus(it, DateTimeUnit.DAY)).isRamadan } ?: return null
        return RamadanView.Countdown(days)
    }
    return null
}

@Composable
internal fun RamadanCard(platform: MahyayPlatform, now: Instant, tick: Int) {
    val minute = now.epochSeconds / 60
    val view = remember(minute, tick) { platform.ramadanView(now) } ?: return
    val zone = platform.displayZone()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            when (view) {
                is RamadanView.Countdown -> {
                    Text(stringResource(Res.string.ramadan_countdown, view.days), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(Res.string.ramadan_countdown_note),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                is RamadanView.Live -> {
                    Text(stringResource(Res.string.ramadan_card_title, view.fastDay.day), style = MaterialTheme.typography.titleMedium)
                    if (view.firstNight) {
                        Text(stringResource(Res.string.ramadan_first_night), style = MaterialTheme.typography.bodyMedium)
                    }
                    val remaining: Duration = when (val p = view.phase) {
                        is RamadanPhase.Fasting -> {
                            Text(
                                stringResource(Res.string.ramadan_iftar_line, formatTime(p.iftar, zone)),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            p.remaining
                        }
                        is RamadanPhase.Night -> {
                            Text(
                                if (p.imsak == p.fajr) stringResource(Res.string.ramadan_imsak_line, formatTime(p.fajr, zone))
                                else stringResource(Res.string.ramadan_imsak_lead_line, formatTime(p.imsak, zone), formatTime(p.fajr, zone)),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            p.remaining
                        }
                    }
                    val mins = remaining.inWholeMinutes
                    Text(
                        stringResource(Res.string.next_prayer_remaining, (mins / 60).toInt(), (mins % 60).toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
