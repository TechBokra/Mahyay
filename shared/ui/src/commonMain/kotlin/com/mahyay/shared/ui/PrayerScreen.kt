package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.mahyay.shared.ui.res.adhan_title
import com.mahyay.shared.ui.res.asr_hanafi
import com.mahyay.shared.ui.res.asr_shafi
import com.mahyay.shared.ui.res.asr_title
import com.mahyay.shared.ui.res.audio_credit
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.hijri_minus
import com.mahyay.shared.ui.res.hijri_plus
import com.mahyay.shared.ui.res.hijri_title
import com.mahyay.shared.ui.res.hijri_zero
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
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** شاشة الصلاة: المواقيت، والموقع، وصوت كل صلاة، والإعدادات، وقسم المنصة (صحة الأذان في أندرويد). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(platform: MahyayPlatform, onBack: (() -> Unit)?, onOpenQibla: () -> Unit, modifier: Modifier = Modifier) {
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
                navigationIcon = { if (onBack != null) TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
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
                Heading(stringResource(Res.string.today_times))
                TodayTimes(platform, refresh)
                PrayerTrackingCard(platform, refresh)
                LocationSection(platform) { changed("location") }
                OutlinedButton(onClick = onOpenQibla) { Text(stringResource(Res.string.qibla_title)) }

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

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

@Composable
private fun TodayTimes(platform: MahyayPlatform, refresh: Int) {
    val zone = platform.displayZone()
    val times = remember(refresh) {
        platform.dayTimes(Clock.System.now().toLocalDateTime(zone).date)
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Prayer.entries.forEach { p ->
                Row {
                    Text(prayerName(p), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(times?.let { formatTime(it[p], zone) } ?: "—", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerModeRow(prayer: Prayer, current: AdhanMode, onSelect: (AdhanMode) -> Unit) {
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

/** صوت الأذان الكامل، ومذهب العصر، وتعديل التاريخ الهجري. كل تغيير يمرّ بـ settingsChanged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdhanSettings(platform: MahyayPlatform, onChanged: () -> Unit) {
    var voice by remember { mutableStateOf(platform.fullAdhanVoice) }
    var asr by remember { mutableStateOf(platform.asrSchool) }
    var hijri by remember { mutableIntStateOf(platform.hijriOffset) }

    if (platform.supportsVoices) {
        Heading(stringResource(Res.string.voice_title))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "adhan_full" to stringResource(Res.string.voice_beirut),
                "adhan_full_cairo" to stringResource(Res.string.voice_cairo),
            ).forEach { (name, label) ->
                FilterChip(selected = voice == name, onClick = {
                    platform.fullAdhanVoice = name; voice = name; onChanged()
                }, label = { Text(label) })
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

    Heading(stringResource(Res.string.hijri_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            -1 to stringResource(Res.string.hijri_minus),
            0 to stringResource(Res.string.hijri_zero),
            1 to stringResource(Res.string.hijri_plus),
        ).forEach { (offset, label) ->
            FilterChip(selected = hijri == offset, onClick = {
                platform.hijriOffset = offset; hijri = offset; onChanged()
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
