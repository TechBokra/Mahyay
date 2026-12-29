package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.border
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.domain.Cities
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.fasting.DayId
import com.mahyay.core.domain.fasting.FastingScheduler
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.greeting_named
import com.mahyay.shared.ui.res.greeting_evening
import com.mahyay.shared.ui.res.greeting_morning
import com.mahyay.shared.ui.res.ic_theme
import com.mahyay.shared.ui.res.theme_to_dark
import com.mahyay.shared.ui.res.theme_to_light
import com.mahyay.shared.ui.res.today_my_location
import com.mahyay.shared.ui.res.dayid_six_shawwal
import com.mahyay.shared.ui.res.dayid_ashura
import com.mahyay.shared.ui.res.dayid_tasua
import com.mahyay.shared.ui.res.dayid_arafah
import com.mahyay.shared.ui.res.dayid_white_days
import com.mahyay.shared.ui.res.dayid_thursday
import com.mahyay.shared.ui.res.dayid_monday
import com.mahyay.shared.ui.res.dayid_tashriq
import com.mahyay.shared.ui.res.dayid_eid_adha
import com.mahyay.shared.ui.res.dayid_eid_fitr
import com.mahyay.shared.ui.res.dayid_ramadan
import com.mahyay.shared.ui.res.today_is
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.app_name
import com.mahyay.shared.ui.res.dev_build_badge
import com.mahyay.shared.ui.res.gregorian_date
import com.mahyay.shared.ui.res.gregorian_months
import com.mahyay.shared.ui.res.hijri_date
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.ic_calendar
import com.mahyay.shared.ui.res.ic_pin
import com.mahyay.shared.ui.res.today_ramadan_in
import com.mahyay.shared.ui.res.today_ramadan_label
import com.mahyay.shared.ui.res.today_voluntary_fast
import com.mahyay.shared.ui.res.web_badge
import com.mahyay.shared.ui.res.weekdays
import com.mahyay.shared.ui.res.ayah_ref_anam_162
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource

/** آية الأنعام 162 التي منها اسم التطبيق: تُقرأ من نص المصحف نفسه (Tanzil)، لا تُكتب في الكود. */
private val NAME_AYAH = AyahRef(6, 162)

@Composable
internal fun TodayHeader(platform: MahyayPlatform, scrolled: Boolean, onOpenPrayer: () -> Unit, onOpenInbox: () -> Unit, tick: Int) {
    val scheme = MaterialTheme.colorScheme
    val line by androidx.compose.animation.core.animateFloatAsState(if (scrolled) 1f else 0f)
    Column(Modifier.fillMaxWidth().background(scheme.background), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MahyayLogo(48.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.app_name),
                    fontFamily = FontFamily(Font(Res.font.amiri_quran)),
                    fontSize = 24.sp,
                    lineHeight = 38.sp,
                    color = scheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                val badge = when {
                    platform.isWeb -> Res.string.web_badge
                    platform.isDevBuild -> Res.string.dev_build_badge
                    else -> null
                }
                if (badge != null) Text(stringResource(badge), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
            // الموقع دائماً: اسم المدينة المختارة، أو أقرب مدينة لإحداثيات GPS، أو «موقعي».
            val loc = platform.location
            val city = remember(platform.cityId, loc) { Cities.byId(platform.cityId) ?: loc?.let { Cities.nearest(it) } }
            if (city != null || loc != null) {
                AssistChip(
                    onClick = onOpenPrayer,
                    label = { Text(city?.nameAr ?: stringResource(Res.string.today_my_location), maxLines = 1) },
                    leadingIcon = { Icon(painterResource(Res.drawable.ic_pin), null, Modifier.size(16.dp), tint = scheme.primary) },
                    shape = RoundedCornerShape(18.dp),
                )
            }
            InboxBell(platform, tick, onOpenInbox)
            // تبديل سريع بين الفاتح والداكن؛ «تلقائي» يبقى في المزيد ← المظهر.
            val dark = LocalDarkTheme.current
            androidx.compose.material3.IconButton(modifier = Modifier.size(42.dp), onClick = {
                val next = if (dark) "light" else "dark"
                ThemeMode.mode = next
                platform.writePref(ThemeMode.PREF_THEME, next)
            }) {
                Icon(
                    painterResource(Res.drawable.ic_theme),
                    stringResource(if (dark) Res.string.theme_to_light else Res.string.theme_to_dark),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outlineVariant.copy(alpha = 0.6f * line)))
    }
}

@OptIn(ExperimentalResourceApi::class)
/** تحية بحسب وقت اليوم، وباسم المستخدم الأول إن سجّل الدخول. */
@Composable
internal fun Greeting(platform: MahyayPlatform, hour: Int) {
    val user by platform.account.user.collectAsState()
    val first = user?.displayName?.trim()?.substringBefore(' ')?.takeIf { it.isNotBlank() }
    val base = stringResource(if (hour in 4..11) Res.string.greeting_morning else Res.string.greeting_evening)
    Text(
        if (first != null) stringResource(Res.string.greeting_named, base, first) else base,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun NameAyah() {
    val text = QuranData.text.loaded()
    // المكان محجوز من أول رسم، فلا تتحرك الشاشة حين يصل النص.
    val ayah = text?.ayah(NAME_AYAH)?.text
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surfaceContainerHigh)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(18.dp)).starPattern(scheme.tertiary, cell = 36.dp, alpha = 0.07f)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // سطر واحد في كل عرض: الخط يصغر حتى تسع الآية كاملة، ولا تُقطع.
        androidx.compose.foundation.text.BasicText(
            ayah?.let { "\uFD3F$it\uFD3E" } ?: " ",
            maxLines = 1,
            softWrap = false,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 24.sp, stepSize = 0.5.sp),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = FontFamily(Font(Res.font.amiri_quran)), lineHeight = 38.sp, textAlign = TextAlign.Center, color = scheme.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(Res.string.ayah_ref_anam_162), style = MaterialTheme.typography.labelMedium, color = scheme.secondary)
    }
}

@Composable
internal fun DateCard(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpen: () -> Unit) {
    val hijri = remember(date, tick) { Hijri.forDate(platform.hijriCalendar, date, platform.hijriOffset) }
    val hMonths = stringArrayResource(Res.array.hijri_months)
    val weekdays = stringArrayResource(Res.array.weekdays)
    val months = stringArrayResource(Res.array.gregorian_months)
    val daysToRamadan = remember(date, tick) {
        if (hijri.isRamadan) null
        else (1..360).firstOrNull { Hijri.forDate(platform.hijriCalendar, date.plus(it, DateTimeUnit.DAY), platform.hijriOffset).let { h -> h.month == 9 && h.day == 1 } }
    }
    SectionCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.hijri_date, hijri.day, hMonths.getOrElse(hijri.month - 1) { "" }, hijri.year),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(
                        Res.string.gregorian_date,
                        weekdays.getOrElse(date.dayOfWeek.ordinal) { "" },
                        date.day,
                        months.getOrElse(date.month.number - 1) { "" },
                        date.year,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconTile(Res.drawable.ic_calendar)
        }
        // أيام الصيام من المجدول المعتمد (ق3): يستبعد التشريق وغيره، فلا تُكرَّر القواعد هنا.
        val scheduler = remember(tick) { FastingScheduler(platform.hijriCalendar, platform.hijriOffset) }
        val todayIds = remember(date, tick) { scheduler.reminders(date, date.plus(1, DateTimeUnit.DAY)).firstOrNull()?.ids.orEmpty() }
        val upcoming = remember(date, tick) {
            scheduler.reminders(date.plus(1, DateTimeUnit.DAY), date.plus(45, DateTimeUnit.DAY))
                .firstNotNullOfOrNull { r -> r.ids.firstOrNull { it in NOTABLE }?.let { it to date.daysUntil(r.date) } }
        }
        val todayLabel = todayIds.firstOrNull { it in NOTABLE } ?: todayIds.firstOrNull()
        val lines = buildList<@Composable () -> Unit> {
            if (todayLabel != null && !hijri.isRamadan) add { NoteLine(stringResource(Res.string.today_is, dayIdName(todayLabel)), stringResource(Res.string.today_voluntary_fast), gold = true) }
            if (upcoming != null && upcoming.first != todayLabel) add { NoteLine(dayIdName(upcoming.first), stringResource(Res.string.today_ramadan_in, upcoming.second)) }
            if (daysToRamadan != null) add { NoteLine(stringResource(Res.string.today_ramadan_label, hijri.year + if (hijri.month >= 9) 1 else 0), stringResource(Res.string.today_ramadan_in, daysToRamadan)) }
        }
        if (lines.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.surfaceVariant))
                lines.forEach { it() }
            }
        }
    }
}

/** مناسبات الصيام التي تُذكر بالاسم قبل حلولها. */
private val NOTABLE = setOf(DayId.ARAFAH, DayId.TASUA, DayId.ASHURA, DayId.EID_FITR, DayId.EID_ADHA, DayId.SIX_SHAWWAL)

@Composable
private fun dayIdName(id: DayId): String = stringResource(
    when (id) {
        DayId.RAMADAN -> Res.string.dayid_ramadan
        DayId.EID_FITR -> Res.string.dayid_eid_fitr
        DayId.EID_ADHA -> Res.string.dayid_eid_adha
        DayId.TASHRIQ -> Res.string.dayid_tashriq
        DayId.MONDAY -> Res.string.dayid_monday
        DayId.THURSDAY -> Res.string.dayid_thursday
        DayId.WHITE_DAYS -> Res.string.dayid_white_days
        DayId.ARAFAH -> Res.string.dayid_arafah
        DayId.TASUA -> Res.string.dayid_tasua
        DayId.ASHURA -> Res.string.dayid_ashura
        DayId.SIX_SHAWWAL -> Res.string.dayid_six_shawwal
    },
)

@Composable
private fun NoteLine(text: String, trailing: String, gold: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (gold) scheme.tertiary else scheme.primary))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(trailing, style = MaterialTheme.typography.bodySmall, color = if (gold) scheme.primary else scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
    }
}
