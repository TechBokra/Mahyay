package com.mahyay.shared.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import org.jetbrains.compose.resources.painterResource
import com.mahyay.shared.ui.res.ic_play
import com.mahyay.shared.ui.res.ic_pause
import com.mahyay.shared.ui.res.voice_preview
import com.mahyay.shared.ui.res.voice_preview_stop
import com.mahyay.shared.ui.res.voice_preview_hint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.mahyay.shared.ui.res.sunnah_recommended
import com.mahyay.shared.ui.res.sunnah_chip_post
import com.mahyay.shared.ui.res.sunnah_chip_pre
import com.mahyay.shared.ui.res.prayer_settings_title
import com.mahyay.shared.ui.res.ic_compass
import com.mahyay.core.domain.tracking.trackingKey
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.model.AdhanMode
import com.mahyay.core.model.AsrSchool
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.prayer_hub_hadith
import com.mahyay.shared.ui.res.more_qada
import com.mahyay.shared.ui.res.tile_nawafil
import com.mahyay.shared.ui.res.quick_qibla
import com.mahyay.shared.ui.res.quick_mosque
import com.mahyay.shared.ui.res.mosque_query
import com.mahyay.shared.ui.res.ic_mosque
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.ic_calendar
import com.mahyay.shared.ui.res.ic_moon
import com.mahyay.shared.ui.res.adhan_card_bad
import com.mahyay.shared.ui.res.adhan_card_warn
import com.mahyay.shared.ui.res.ic_settings
import com.mahyay.shared.ui.res.adhan_title
import com.mahyay.shared.ui.res.asr_hanafi
import com.mahyay.shared.ui.res.asr_shafi
import com.mahyay.shared.ui.res.asr_title
import com.mahyay.shared.ui.res.audio_credit
import com.mahyay.shared.ui.res.mode_full
import com.mahyay.shared.ui.res.mode_description
import com.mahyay.shared.ui.res.method_change_description
import com.mahyay.shared.ui.res.mode_off
import com.mahyay.shared.ui.res.mode_silent
import com.mahyay.shared.ui.res.mode_takbir
import com.mahyay.shared.ui.res.qibla_title
import com.mahyay.shared.ui.res.sound_per_prayer
import com.mahyay.shared.ui.res.today_times
import com.mahyay.shared.ui.res.voice_beirut
import com.mahyay.shared.ui.res.voice_cairo
import com.mahyay.shared.ui.res.voice_mahyay
import com.mahyay.shared.ui.res.voice_title
import com.mahyay.shared.ui.res.web_adhan_body
import com.mahyay.shared.ui.res.web_adhan_title
import com.mahyay.shared.ui.res.web_settings_note
import com.mahyay.shared.ui.res.method_title
import com.mahyay.shared.ui.res.method_auto
import com.mahyay.shared.ui.res.method_auto_short
import com.mahyay.shared.ui.res.method_change
import com.mahyay.shared.ui.res.method_note
import com.mahyay.shared.ui.res.cancel
import com.mahyay.shared.ui.res.m_egyptian
import com.mahyay.shared.ui.res.m_umm_al_qura
import com.mahyay.shared.ui.res.m_dubai
import com.mahyay.shared.ui.res.m_kuwait
import com.mahyay.shared.ui.res.m_qatar
import com.mahyay.shared.ui.res.m_mwl
import com.mahyay.shared.ui.res.m_karachi
import com.mahyay.shared.ui.res.m_turkey
import com.mahyay.shared.ui.res.m_jordan
import com.mahyay.shared.ui.res.m_algeria
import com.mahyay.shared.ui.res.m_tunisia
import com.mahyay.shared.ui.res.m_18_18
import com.mahyay.core.domain.CountryMethodTable
import com.mahyay.core.model.CalcMethod
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** شاشة الصلاة: المواقيت، والموقع، وصوت كل صلاة، والإعدادات، وقسم المنصة (صحة الأذان في أندرويد). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(
    platform: MahyayPlatform, onBack: (() -> Unit)?, onOpenQibla: () -> Unit, modifier: Modifier = Modifier, onOpenSettings: () -> Unit = {},
    onOpenNawafil: () -> Unit = {}, onOpenQada: () -> Unit = {}, onOpenHadith: () -> Unit = {},
    showNawafil: Boolean = true,
) {
    val tick = platform.rememberResumeTick()
    var local by remember { mutableIntStateOf(0) }
    val refresh = tick + local
    val changed: (String) -> Unit = { reason ->
        platform.settingsChanged(reason)
        local++
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.adhan_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { if (onBack != null) BackPill(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TodayTimes(platform, refresh, onOpenQibla)
                // صفحة الصلاة محور: اختصارات لما يتصل بالصلاة والصيام.
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                val mosqueQuery = stringResource(Res.string.mosque_query)
                val quick = buildList<Triple<org.jetbrains.compose.resources.DrawableResource, String, () -> Unit>> {
                    add(Triple(Res.drawable.ic_compass, stringResource(Res.string.quick_qibla), onOpenQibla))
                    // رابط بحث في الخرائط، بلا إرسال موقع المستخدم منّا: تطبيق الخرائط يعرف موقعه بنفسه.
                    add(Triple(Res.drawable.ic_mosque, stringResource(Res.string.quick_mosque)) { runCatching { uri.openUri("https://www.google.com/maps/search/?api=1&query=" + percentEncode(mosqueQuery)) } })
                    if (showNawafil) add(Triple(Res.drawable.ic_moon, stringResource(Res.string.tile_nawafil), onOpenNawafil))
                    if (qadaVisible(platform)) add(Triple(Res.drawable.ic_calendar, stringResource(Res.string.more_qada), onOpenQada))
                    add(Triple(Res.drawable.ic_book, stringResource(Res.string.prayer_hub_hadith), onOpenHadith))
                }
                quick.chunked(if (quick.size > 4) 3 else 4).forEachIndexed { r, row ->
                    Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEachIndexed { i, (icon, label, open) -> QuickAction(icon, label, (r * 3 + i) % 2 == 1, Modifier.weight(1f).fillMaxHeight(), open) }
                    }
                }
                PrayerTrackingCards(platform, refresh)
                PrayerSettingsEntry(platform, refresh, onOpenSettings)
                Spacer(Modifier.padding(8.dp))
            }
        }
    }
}

/**
 * إعدادات الصلاة والأذان في صفحة مستقلة (قرار صاحب المنتج 2026-12-23: صفحة الصلاة كانت مزدحمة):
 * الموقع، وطريقة الحساب، وحالة الأذان، وصوت كل صلاة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerSettingsScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val tick = platform.rememberResumeTick()
    var local by remember { mutableIntStateOf(0) }
    val refresh = tick + local
    val changed: (String) -> Unit = { reason ->
        platform.settingsChanged(reason)
        local++
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.prayer_settings_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LocationSection(platform) { changed("location") }

                platform.AdhanControls(refresh) { local++ }

                // الويب لا يرفع أذاناً، فلا معنى لاختيار الصوت هناك.
                if (!platform.isWeb) {
                    Heading(stringResource(Res.string.sound_per_prayer))
                    Prayer.adhanPrayers.forEach { prayer ->
                        PrayerModeRow(prayer, remember(refresh) { platform.mode(prayer) }) { mode ->
                            platform.setMode(prayer, mode)
                            changed("settings")
                        }
                    }
                }
                AdhanSettings(platform) { changed("settings") }
                if (platform.supportsVoices) {
                    Text(
                        stringResource(Res.string.audio_credit),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.padding(8.dp))
            }
        }
    }
}

/** بطاقة صغيرة في صفحة الصلاة تفتح الإعدادات، وتنبّه إن كان شيء يمنع الأذان. */
@Composable
private fun PrayerSettingsEntry(platform: MahyayPlatform, refresh: Int, onOpen: () -> Unit) {
    val level = remember(refresh) { platform.adhanStatus() }
    val city = remember(platform.cityId, platform.location) {
        com.mahyay.core.domain.Cities.byId(platform.cityId) ?: platform.location?.let { com.mahyay.core.domain.Cities.nearest(it) }
    }
    val scheme = MaterialTheme.colorScheme
    androidx.compose.material3.Surface(onClick = onOpen, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp), color = scheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Res.drawable.ic_settings)
            Spacer(Modifier.padding(6.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.prayer_settings_title), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Text(
                    listOfNotNull(city?.nameAr, methodName(remember(refresh) { platform.calcMethod ?: CountryMethodTable.methodFor(platform.calcSettings().countryCode) })).joinToString(" — "),
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                )
                if (!platform.isWeb && level != StatusLevel.OK) {
                    Text(
                        stringResource(if (level == StatusLevel.WARN) Res.string.adhan_card_warn else Res.string.adhan_card_bad),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (level == StatusLevel.WARN) scheme.tertiary else scheme.error,
                    )
                }
            }
            Text("‹", style = MaterialTheme.typography.titleLarge, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

@Composable
private fun TodayTimes(platform: MahyayPlatform, refresh: Int, onOpenQibla: () -> Unit) {
    val zone = platform.displayZone()
    val now = Clock.System.now()
    val times = remember(refresh) { platform.dayTimes(now.toLocalDateTime(zone).date) }
    val next = remember(refresh) { platform.nextPrayer(now)?.first }
    var sunan by remember { mutableStateOf(SunanCache.content) }
    LaunchedEffect(Unit) { if (sunan == null) sunan = SunanCache.load(platform) }
    val city = remember(refresh) { com.mahyay.core.domain.Cities.byId(platform.cityId) }
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            city?.nameAr ?: stringResource(Res.string.today_times),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        androidx.compose.material3.Button(onClick = onOpenQibla) {
            androidx.compose.material3.Icon(org.jetbrains.compose.resources.painterResource(Res.drawable.ic_compass), null, Modifier.padding(end = 6.dp))
            Text(stringResource(Res.string.qibla_title))
        }
    }
    SectionCard(padding = 8.dp) {
        Prayer.entries.forEach { p ->
            val isNext = p == next
            val rowMod = if (isNext) Modifier.fillMaxWidth().background(heroColor(), androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) else Modifier.fillMaxWidth()
            val fg = if (isNext) androidx.compose.ui.graphics.Color.White else scheme.onSurface
            Row(rowMod.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        prayerName(p),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (p == Prayer.SUNRISE) FontWeight.Normal else FontWeight.Bold,
                        color = if (p == Prayer.SUNRISE && !isNext) scheme.onSurfaceVariant else fg,
                    )
                    val key = p.trackingKey
                    val list = key?.let { sunan?.forPrayer(it) }.orEmpty()
                    if (list.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            list.forEach { s ->
                                val label = stringResource(
                                    if (s.type == com.mahyay.core.domain.tracking.SunnahType.PRE) Res.string.sunnah_chip_pre else Res.string.sunnah_chip_post,
                                    rakaat(s.rakats),
                                ) + if (s.recommendedOnly) " — " + stringResource(Res.string.sunnah_recommended) else ""
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isNext) MahyayGoldLight else scheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .background(if (isNext) androidx.compose.ui.graphics.Color(0x33FFFFFF) else scheme.secondaryContainer, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
                Text(
                    times?.let { formatTime(it[p], zone) } ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (p == Prayer.SUNRISE && !isNext) scheme.onSurfaceVariant else fg,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrayerModeRow(prayer: Prayer, current: AdhanMode, onSelect: (AdhanMode) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(prayerName(prayer), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                AdhanMode.FULL to stringResource(Res.string.mode_full),
                AdhanMode.TAKBIR to stringResource(Res.string.mode_takbir),
                AdhanMode.SILENT to stringResource(Res.string.mode_silent),
                AdhanMode.OFF to stringResource(Res.string.mode_off),
            ).forEach { (mode, label) ->
                val description = stringResource(Res.string.mode_description, prayerName(prayer), label)
                FilterChip(
                    selected = current == mode,
                    onClick = { onSelect(mode) },
                    label = { Text(label) },
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }
        }
    }
}

/** صوت بزر تجربة. [selected] ‏null: صوت يُجرَّب ولا يُختار من هنا (التكبير يُختار لكل صلاة). */
@Composable
private fun VoiceRow(label: String, selected: Boolean?, playing: Boolean, onPreview: (() -> Unit)?, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).then(if (selected != null) Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected != null) RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(horizontal = 12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(start = if (selected == null) 44.dp else 0.dp))
        if (onPreview != null) {
            val action = stringResource(if (playing) Res.string.voice_preview_stop else Res.string.voice_preview)
            FilledTonalButton(onClick = onPreview, modifier = Modifier.semantics { contentDescription = "$action: $label" }) {
                Icon(painterResource(if (playing) Res.drawable.ic_pause else Res.drawable.ic_play), null, modifier = Modifier.size(18.dp))
                Text(action, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** صوت الأذان الكامل، ومذهب العصر، وتعديل التاريخ الهجري. كل تغيير يمرّ بـ settingsChanged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdhanSettings(platform: MahyayPlatform, onChanged: () -> Unit) {
    var voice by remember { mutableStateOf(platform.fullAdhanVoice) }
    var asr by remember { mutableStateOf(platform.asrSchool) }
    var hijri by remember { mutableIntStateOf(platform.hijriOffset) }

    if (platform.supportsVoices) {
        Heading(stringResource(Res.string.voice_title))
        val preview = platform.adhanPreview
        val playing = preview?.playing?.collectAsState()?.value
        if (preview != null) DisposableEffect(Unit) { onDispose { preview.stop() } }
        Column(Modifier.fillMaxWidth()) {
            listOf(
                "adhan_full_mahyay" to stringResource(Res.string.voice_mahyay),
                "adhan_full" to stringResource(Res.string.voice_beirut),
                "adhan_full_cairo" to stringResource(Res.string.voice_cairo),
            ).forEach { (name, label) ->
                VoiceRow(label, voice == name, playing == name, preview?.let { p -> { if (playing == name) p.stop() else p.play(name) } }) {
                    platform.fullAdhanVoice = name; voice = name; onChanged()
                }
            }
            if (preview != null) {
                VoiceRow(stringResource(Res.string.mode_takbir), null, playing == "takbir", { if (playing == "takbir") preview.stop() else preview.play("takbir") }) {}
                Text(stringResource(Res.string.voice_preview_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    MethodSetting(platform, onChanged)

    Heading(stringResource(Res.string.asr_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            AsrSchool.SHAFI to stringResource(Res.string.asr_shafi),
            AsrSchool.HANAFI to stringResource(Res.string.asr_hanafi),
        ).forEach { (school, label) ->
            FilterChip(selected = asr == school, onClick = {
                platform.asrSchool = school; asr = school; onChanged()
            }, label = { Text(label) })
        }
    }
}

/** بطاقة نسخة الويب مكان فحص صحة الأذان في أندرويد. */
@Composable
fun WebAdhanNotice() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.web_adhan_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(Res.string.web_adhan_body), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(Res.string.web_settings_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun methodName(m: CalcMethod): String = stringResource(
    when (m) {
        CalcMethod.EGYPTIAN -> Res.string.m_egyptian
        CalcMethod.UMM_AL_QURA -> Res.string.m_umm_al_qura
        CalcMethod.DUBAI -> Res.string.m_dubai
        CalcMethod.KUWAIT -> Res.string.m_kuwait
        CalcMethod.QATAR -> Res.string.m_qatar
        CalcMethod.MUSLIM_WORLD_LEAGUE -> Res.string.m_mwl
        CalcMethod.KARACHI -> Res.string.m_karachi
        CalcMethod.TURKEY -> Res.string.m_turkey
        CalcMethod.JORDAN -> Res.string.m_jordan
        CalcMethod.ALGERIA -> Res.string.m_algeria
        CalcMethod.TUNISIA -> Res.string.m_tunisia
        CalcMethod.ANGLES_18_18 -> Res.string.m_18_18
    },
)

/** طريقة الحساب: تلقائياً حسب الدولة (الافتراضي) أو يختارها المستخدم. */
@Composable
private fun MethodSetting(platform: MahyayPlatform, onChanged: () -> Unit) {
    var chosen by remember { mutableStateOf(platform.calcMethod) }
    var open by remember { mutableStateOf(false) }
    val auto = CountryMethodTable.methodFor(platform.calcSettings().countryCode)

    Heading(stringResource(Res.string.method_title))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            chosen?.let { methodName(it) } ?: stringResource(Res.string.method_auto, methodName(auto)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        val description = stringResource(Res.string.method_change_description)
        TextButton(
            onClick = { open = true },
            modifier = Modifier.semantics { contentDescription = description },
        ) { Text(stringResource(Res.string.method_change)) }
    }
    Text(
        stringResource(Res.string.method_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (open) {
        val options: List<CalcMethod?> = listOf(null) + CalcMethod.entries
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(Res.string.method_title)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(options) { m ->
                        val pick = {
                            platform.calcMethod = m
                            chosen = m
                            open = false
                            onChanged()
                        }
                        // نقطة تركيز واحدة للصف كله: الاسم والحالة يُعلنان معاً على أندرويد والويب.
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(selected = chosen == m, onClick = pick, role = Role.RadioButton)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val label = if (m == null) {
                                stringResource(Res.string.method_auto_short, methodName(auto))
                            } else methodName(m)
                            RadioButton(selected = chosen == m, onClick = null)
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}
