package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.mahyay.shared.ui.res.sunnah_evidence
import com.mahyay.shared.ui.res.sunnah_post
import com.mahyay.shared.ui.res.sunnah_pre
import com.mahyay.shared.ui.res.sunnah_recommended
import com.mahyay.core.domain.tracking.SunnahType
import com.mahyay.core.domain.tracking.SunanContent
import com.mahyay.core.domain.tracking.LocalSunnahLog
import androidx.compose.ui.Alignment
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.domain.tracking.PrayerTracking
import com.mahyay.core.domain.tracking.hijriMonthKey
import com.mahyay.core.domain.tracking.trackingKey
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.track_completed
import com.mahyay.shared.ui.res.track_early
import com.mahyay.shared.ui.res.track_guest_note
import com.mahyay.shared.ui.res.track_late
import com.mahyay.shared.ui.res.track_missed
import com.mahyay.shared.ui.res.track_not_yet
import com.mahyay.shared.ui.res.track_on_time
import com.mahyay.shared.ui.res.track_points_added
import com.mahyay.shared.ui.res.track_save_failed
import com.mahyay.shared.ui.res.track_title
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

internal const val PREF_PRAYER_LOG = "tracking.prayers"
internal const val PREF_SUNNAH_LOG = "tracking.sunan"

/** محتوى السنن الرواتب من 1.3.1 (يُقرأ مرة). */
internal object SunanCache {
    var content: SunanContent? = null

    @OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
    suspend fun bundled(): String = Res.readBytes("files/prayers/sunan-1.3.1.json").decodeToString()

    /** آخر نسخة جُلبت من لوحة الإدارة إن كانت صالحة، وإلا الملف المضمّن. */
    suspend fun load(platform: MahyayPlatform? = null): SunanContent = content ?: run {
        val remote = platform?.readPref(PREF_REMOTE_SUNAN)?.let { r -> runCatching { SunanContent.parse(r) }.getOrNull()?.takeIf { it.all.isNotEmpty() } }
        (remote ?: SunanContent.parse(bundled())).also { content = it }
    }
}

@Composable
private fun statusLabel(s: PrayerStatus) = stringResource(
    when (s) {
        PrayerStatus.EARLY -> Res.string.track_early
        PrayerStatus.ON_TIME -> Res.string.track_on_time
        PrayerStatus.LATE -> Res.string.track_late
        PrayerStatus.MISSED -> Res.string.track_missed
    },
)

/** تتبع الصلوات بطريقة 1.3.1: في الحساب إن سُجّل الدخول، وعلى الجهاز دائماً. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrayerTrackingCard(platform: MahyayPlatform, refresh: Int) {
    val zone = platform.displayZone()
    val now = remember(refresh) { Clock.System.now() }
    val date = now.toLocalDateTime(zone).date
    val times = remember(refresh, date) { platform.dayTimes(date) } ?: return
    val account = platform.account
    val user by account.user.collectAsState()
    var local by remember { mutableStateOf(LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG))) }
    var statuses by remember(date) { mutableStateOf(local.statuses(date)) }
    var lastPoints by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // المسجّل: حالات اليوم من حسابه (قد سجّلها من جهاز آخر أو من 1.3.1)، مدموجة مع المحلي.
    var sunan by remember { mutableStateOf(SunanCache.content) }
    LaunchedEffect(Unit) { if (sunan == null) sunan = SunanCache.load(platform) }
    var sunnahLog by remember { mutableStateOf(LocalSunnahLog.decode(platform.readPref(PREF_SUNNAH_LOG))) }
    var sunnahDone by remember(date) { mutableStateOf(sunnahLog.done(date)) }
    LaunchedEffect(user?.uid, date) {
        if (user != null) {
            val profile = account.loadProfile()
            profile?.dailyPrayers?.get(date)?.let { remote ->
                statuses = remote.mapNotNull { (k, v) -> PrayerStatus.of(v)?.let { k to it } }.toMap() + statuses.filterKeys { it !in remote }
            }
            profile?.dailySunnah?.get(date)?.let { sunnahDone = sunnahDone + it }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.track_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(Res.string.track_completed, statuses.values.count { it != PrayerStatus.MISSED }),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Prayer.adhanPrayers.forEach { prayer ->
                val key = prayer.trackingKey ?: return@forEach
                Text(prayerName(prayer), style = MaterialTheme.typography.titleSmall)
                if (times[prayer] > now) {
                    Text(stringResource(Res.string.track_not_yet), style = MaterialTheme.typography.bodySmall)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrayerStatus.entries.forEach { status ->
                            val label = statusLabel(status)
                            val description = "${prayerName(prayer)}: $label"
                            FilterChip(
                                selected = statuses[key] == status,
                                onClick = {
                                    val record = PrayerTracking.record(date, prayer, status, statuses) ?: return@FilterChip
                                    statuses = statuses + (key to status)
                                    local = local.with(record)
                                    platform.writePref(PREF_PRAYER_LOG, LocalPrayerLog.encode(local))
                                    lastPoints = record.pointsToAdd
                                    failed = false
                                    if (user != null) {
                                        val h = Hijri.forDate(platform.hijriCalendar, date, platform.hijriOffset)
                                        scope.launch {
                                            failed = account.recordPrayer(record, hijriMonthKey(h.year, h.month)) is AccountResult.Failed
                                        }
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.semantics { contentDescription = description },
                            )
                        }
                    }
                    // السنن الرواتب لهذه الصلاة (محتوى 1.3.1): تُسجَّل مرة يومياً ولا تُلغى، كما في 1.3.1.
                    sunan?.forPrayer(key)?.forEach { s ->
                        val done = s.entryKey in sunnahDone
                        var showText by remember(s.entryKey) { mutableStateOf(false) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = done, enabled = !done, onCheckedChange = { checked ->
                                if (!checked || done) return@Checkbox
                                sunnahDone = sunnahDone + s.entryKey
                                sunnahLog = sunnahLog.with(date, s.entryKey)
                                platform.writePref(PREF_SUNNAH_LOG, LocalSunnahLog.encode(sunnahLog))
                                lastPoints = s.rewardPoints
                                failed = false
                                if (user != null) {
                                    scope.launch { failed = account.recordSunnah(date, s, platform.hijriKeyOf(date)) is AccountResult.Failed }
                                }
                            })
                            Text(
                                stringResource(if (s.type == SunnahType.PRE) Res.string.sunnah_pre else Res.string.sunnah_post, arabicDigits(s.rakats)) +
                                    if (s.recommendedOnly) " · " + stringResource(Res.string.sunnah_recommended) else "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { showText = !showText }) { Text(stringResource(Res.string.sunnah_evidence)) }
                        }
                        if (showText) Text(s.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (lastPoints > 0 && user != null && !failed) {
                Text(stringResource(Res.string.track_points_added, lastPoints), color = MaterialTheme.colorScheme.primary)
            }
            if (failed) Text(stringResource(Res.string.track_save_failed), color = MaterialTheme.colorScheme.error)
            if (user == null) Text(stringResource(Res.string.track_guest_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}
