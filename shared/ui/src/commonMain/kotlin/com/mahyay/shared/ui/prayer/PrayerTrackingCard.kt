package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.mahyay.shared.ui.res.sunnah_section
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.ic_star
import com.mahyay.shared.ui.res.ic_check
import com.mahyay.shared.ui.res.ic_clock
import com.mahyay.shared.ui.res.ic_cross
import com.mahyay.shared.ui.res.fadl_short
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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
import kotlin.time.Clock

internal const val PREF_PRAYER_LOG = "tracking.prayers"
internal const val PREF_SUNNAH_LOG = "tracking.sunan"

/** محتوى السنن الرواتب من 1.3.1 (يُقرأ مرة). */
internal object SunanCache {
    var content: SunanContent? = null

    @OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
    suspend fun bundled(): String = Res.readBytes("files/prayers/sunan.json").decodeToString()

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
internal fun PrayerTrackingCards(platform: MahyayPlatform, refresh: Int) {
    val zone = platform.displayZone()
    val now = remember(refresh) { Clock.System.now() }
    val date = now.toLocalDateTime(zone).date
    val times = remember(refresh, date) { platform.dayTimes(date) } ?: return
    val account = platform.account
    val user by account.user.collectAsState()
    var local by remember { mutableStateOf(LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG))) }
    var statuses by remember(date) { mutableStateOf(local.statuses(date)) }
    var lastPoints by remember { mutableStateOf(0) }
    var lastKey by remember { mutableStateOf<String?>(null) } // الصلاة التي سُجّل فيها آخر شيء: النتيجة تظهر في بطاقتها
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var excused by remember { mutableStateOf(excusedDays(platform)) }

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

    SectionCard {
        Text(stringResource(Res.string.track_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (date !in excused) Text(
            stringResource(Res.string.track_completed, statuses.values.count { it != PrayerStatus.MISSED }),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (Who.get(platform) == Who.WOMAN) ExcusedRow(platform, date, excused) { excused = it }
        if (user == null) Text(stringResource(Res.string.track_guest_note), style = MaterialTheme.typography.bodySmall)
    }
    if (date in excused) return
    Prayer.adhanPrayers.forEachIndexed { index, prayer ->
        val key = prayer.trackingKey ?: return@forEachIndexed
        val due = times[prayer] <= now
        var showFadl by remember(key) { mutableStateOf(false) }
        PrayerCard(index) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(prayerName(prayer), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(formatTime(times[prayer], zone), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                statuses[key]?.let {
                    Icon(painterResource(statusIcon(it)), null, tint = statusColor(it), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(statusLabel(it), style = MaterialTheme.typography.labelMedium, color = statusColor(it))
                    Spacer(Modifier.width(6.dp))
                }
                val fadlText = sunan?.fadl(key)?.trim()
                if (fadlText != null) {
                    TextButton(onClick = { showFadl = !showFadl }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) {
                        Icon(painterResource(Res.drawable.ic_book), null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(Res.string.fadl_short), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            sunan?.fadl(key)?.trim()?.takeIf { showFadl }?.let { text ->
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = androidx.compose.ui.unit.TextUnit(26f, androidx.compose.ui.unit.TextUnitType.Sp),
                    modifier = Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)).padding(12.dp),
                )
            }
            if (!due) {
                Text(stringResource(Res.string.track_not_yet), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                // صف واحد (الأول أعرض لأن نصه أطول) حتى يُقرأ الترتيب كما هو على الشاشات الضيقة.
                androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    STATUS_ORDER.forEach { status ->
                        val label = statusLabel(status)
                        val description = "${prayerName(prayer)}: $label"
                        StatusChip(
                            status = status,
                            label = label,
                            selected = statuses[key] == status,
                            modifier = Modifier.weight(if (status == PrayerStatus.EARLY) 1.35f else 1f).semantics { contentDescription = description },
                            onClick = {
                                val record = PrayerTracking.record(date, prayer, status, statuses) ?: return@StatusChip
                                statuses = statuses + (key to status)
                                local = local.with(record)
                                platform.writePref(PREF_PRAYER_LOG, LocalPrayerLog.encode(local))
                                lastPoints = record.pointsToAdd
                                lastKey = key
                                failed = false
                                if (user != null) {
                                    val h = Hijri.forDate(platform.hijriCalendar, date, platform.hijriOffset)
                                    scope.launch {
                                        failed = account.recordPrayer(record, hijriMonthKey(h.year, h.month)) is AccountResult.Failed
                                    }
                                }
                            },
                        )
                    }
                }
            }
            // السنن الرواتب (محتوى 1.3.1): ظاهرة دائماً بدليلها، وتُسجَّل بعد دخول الوقت مرة يومياً ولا تُلغى، كما في 1.3.1.
            val list = sunan?.forPrayer(key).orEmpty()
            if (list.isNotEmpty()) {
                val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape).padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(Res.drawable.ic_star), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.sunnah_section), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                    list.forEach { s ->
                        val done = s.entryKey in sunnahDone
                        var showText by remember(s.entryKey) { mutableStateOf(false) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = done, enabled = due && !done, onCheckedChange = { checked ->
                                if (!checked || done) return@Checkbox
                                sunnahDone = sunnahDone + s.entryKey
                                sunnahLog = sunnahLog.with(date, s.entryKey)
                                platform.writePref(PREF_SUNNAH_LOG, LocalSunnahLog.encode(sunnahLog))
                                lastPoints = s.rewardPoints
                                lastKey = key
                                failed = false
                                if (user != null) {
                                    scope.launch { failed = account.recordSunnah(date, s, platform.hijriKeyOf(date)) is AccountResult.Failed }
                                }
                            })
                            Text(
                                stringResource(if (s.type == SunnahType.PRE) Res.string.sunnah_pre else Res.string.sunnah_post, rakaat(s.rakats)) +
                                    if (s.recommendedOnly) " — " + stringResource(Res.string.sunnah_recommended) else "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            androidx.compose.material3.FilledTonalButton(
                                onClick = { showText = !showText },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                            ) {
                                Icon(painterResource(Res.drawable.ic_book), null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(Res.string.sunnah_evidence))
                            }
                        }
                        if (showText) {
                            Text(
                                s.description,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(10.dp),
                            )
                        }
                    }
                }
            }
            if (lastKey == key) {
                if (lastPoints > 0 && user != null && !failed) Text(stringResource(Res.string.track_points_added, lastPoints), color = MaterialTheme.colorScheme.primary)
                if (failed) Text(stringResource(Res.string.track_save_failed), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** بطاقة صلاة بخلفية متدرجة: من ذهب الشعار إلى أخضره عبر صلوات اليوم، فتتميز كل صلاة عن جارتها. */
@Composable
private fun PrayerCard(index: Int, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val base = scheme.surfaceContainerHighest
    val tint = androidx.compose.ui.graphics.lerp(scheme.secondaryContainer, scheme.primaryContainer, index / 4f)
    Column(
        Modifier.fillMaxWidth().clip(CardShape)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(tint, androidx.compose.ui.graphics.lerp(tint, base, 0.75f))))
            .border(1.dp, scheme.outlineVariant, CardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** ترتيب الأداء ثابت كما في 1.3.1: في أول الوقت، في وقتها، قضاء، فاتتني (القيم المخزّنة early/on_time/late/missed لا تتغير). */
internal val STATUS_ORDER = listOf(PrayerStatus.EARLY, PrayerStatus.ON_TIME, PrayerStatus.LATE, PrayerStatus.MISSED)

/** لون ورمز كل حالة: أول الوقت نجمة خضراء، وفي وقتها علامة صح، والقضاء ساعة كهرمانية، والفوات علامة خطأ حمراء. */
@Composable
internal fun statusColor(status: PrayerStatus): androidx.compose.ui.graphics.Color {
    val dark = LocalDarkTheme.current
    return when (status) {
        PrayerStatus.EARLY -> if (dark) androidx.compose.ui.graphics.Color(0xFF5FD39A) else androidx.compose.ui.graphics.Color(0xFF1E7A4C)
        PrayerStatus.ON_TIME -> if (dark) androidx.compose.ui.graphics.Color(0xFF7FB8F0) else androidx.compose.ui.graphics.Color(0xFF1F5FA8)
        PrayerStatus.LATE -> if (dark) androidx.compose.ui.graphics.Color(0xFFF2B85C) else androidx.compose.ui.graphics.Color(0xFFA86400)
        PrayerStatus.MISSED -> if (dark) androidx.compose.ui.graphics.Color(0xFFF08A8A) else androidx.compose.ui.graphics.Color(0xFFB3261E)
    }
}

internal fun statusIcon(status: PrayerStatus) = when (status) {
    PrayerStatus.EARLY -> Res.drawable.ic_star
    PrayerStatus.ON_TIME -> Res.drawable.ic_check
    PrayerStatus.LATE -> Res.drawable.ic_clock
    PrayerStatus.MISSED -> Res.drawable.ic_cross
}

/** زر حالة: رمز ملوّن فوق الاسم، ويمتلئ بلون الحالة عند اختيارها، حتى يُفهم الفرق بنظرة. */
@Composable
private fun StatusChip(status: PrayerStatus, label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val color = statusColor(status)
    val onColor = if (LocalDarkTheme.current) androidx.compose.ui.graphics.Color(0xFF10201A) else androidx.compose.ui.graphics.Color.White
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        color = if (selected) color else color.copy(alpha = 0.08f),
        contentColor = if (selected) onColor else color,
        border = androidx.compose.foundation.BorderStroke(if (selected) 0.dp else 1.dp, color.copy(alpha = if (selected) 0f else 0.45f)),
        modifier = modifier.heightIn(min = 58.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
        ) {
            Icon(painterResource(statusIcon(status)), null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(3.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
