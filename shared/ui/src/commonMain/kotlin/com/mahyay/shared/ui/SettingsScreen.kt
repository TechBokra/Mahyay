package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.AdhkarReminderTime
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.prayer_settings_title
import com.mahyay.shared.ui.res.prayer_settings_open
import com.mahyay.shared.ui.res.adhkar_remind_toggle
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.settings_account_open
import com.mahyay.shared.ui.res.settings_account_section
import com.mahyay.shared.ui.res.settings_adhkar_section
import com.mahyay.shared.ui.res.settings_adhkar_web_note
import com.mahyay.shared.ui.res.settings_after_prayer
import com.mahyay.shared.ui.res.settings_evening
import com.mahyay.shared.ui.res.settings_fixed_time
import com.mahyay.shared.ui.res.settings_hour
import com.mahyay.shared.ui.res.settings_imsak_lead
import com.mahyay.shared.ui.res.settings_imsak_note
import com.mahyay.shared.ui.res.settings_minus
import com.mahyay.shared.ui.res.settings_minute
import com.mahyay.shared.ui.res.settings_morning
import com.mahyay.shared.ui.res.settings_offset
import com.mahyay.shared.ui.res.settings_plus
import com.mahyay.shared.ui.res.settings_ramadan_section
import com.mahyay.shared.ui.res.settings_reset
import com.mahyay.shared.ui.res.settings_title
import com.mahyay.shared.ui.res.settings_today_at
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock

internal const val PREF_ADHKAR_MORNING = "adhkar.morning"
internal const val PREF_ADHKAR_EVENING = "adhkar.evening"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(platform: MahyayPlatform, onBack: () -> Unit, onOpenAccount: () -> Unit = {}, modifier: Modifier = Modifier, onOpenPrayerSettings: () -> Unit = {}) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.settings_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (platform.account.available) {
                    Text(stringResource(Res.string.settings_account_section), style = MaterialTheme.typography.titleLarge)
                    androidx.compose.material3.OutlinedButton(onClick = onOpenAccount, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(Res.string.settings_account_open))
                    }
                }
                Text(stringResource(Res.string.prayer_settings_title), style = MaterialTheme.typography.titleLarge)
                androidx.compose.material3.OutlinedButton(onClick = onOpenPrayerSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.prayer_settings_open))
                }
                Text(stringResource(Res.string.settings_adhkar_section), style = MaterialTheme.typography.titleLarge)
                if (platform.isWeb) {
                    Text(stringResource(Res.string.settings_adhkar_web_note), style = MaterialTheme.typography.bodyMedium)
                } else {
                    var remind by remember { mutableStateOf(platform.readPref(PREF_ADHKAR_REMIND) == "1") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.adhkar_remind_toggle), modifier = Modifier.weight(1f))
                        Switch(checked = remind, onCheckedChange = {
                            remind = it
                            platform.writePref(PREF_ADHKAR_REMIND, if (it) "1" else "0")
                            platform.settingsChanged("adhkar-reminders")
                        })
                    }
                    ReminderEditor(platform, Res.string.settings_morning, PREF_ADHKAR_MORNING, AdhkarReminderTime.MORNING_DEFAULT)
                    ReminderEditor(platform, Res.string.settings_evening, PREF_ADHKAR_EVENING, AdhkarReminderTime.EVENING_DEFAULT)
                }

                Text(stringResource(Res.string.settings_ramadan_section), style = MaterialTheme.typography.titleLarge)
                var lead by remember { mutableStateOf(platform.readPref(PREF_IMSAK_LEAD)?.toIntOrNull()?.coerceIn(0, 60) ?: DEFAULT_IMSAK_LEAD) }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Stepper(stringResource(Res.string.settings_imsak_lead, lead), lead, 0, 60, 1) {
                            lead = it; platform.writePref(PREF_IMSAK_LEAD, it.toString())
                        }
                        Text(stringResource(Res.string.settings_imsak_note), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderEditor(platform: MahyayPlatform, title: StringResource, key: String, default: AdhkarReminderTime) {
    var t by remember { mutableStateOf(AdhkarReminderTime.decode(platform.readPref(key), default)) }
    fun set(next: AdhkarReminderTime) {
        t = next
        platform.writePref(key, next.encode())
        platform.settingsChanged("adhkar-reminders")
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Prayer.entries.forEach { p ->
                    FilterChip(selected = t.anchor == p, onClick = { set(t.copy(anchor = p)) }, label = { Text(stringResource(Res.string.settings_after_prayer, prayerName(p))) })
                }
                FilterChip(selected = t.isFixed, onClick = { set(t.copy(anchor = null)) }, label = { Text(stringResource(Res.string.settings_fixed_time)) })
            }
            if (t.isFixed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumberField(stringResource(Res.string.settings_hour), t.fixed.hour, 0, 23, Modifier.weight(1f)) { set(t.copy(fixed = LocalTime(it, t.fixed.minute))) }
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    NumberField(stringResource(Res.string.settings_minute), t.fixed.minute, 0, 59, Modifier.weight(1f)) { set(t.copy(fixed = LocalTime(t.fixed.hour, it))) }
                }
            } else {
                Stepper(stringResource(Res.string.settings_offset, t.offsetMinutes), t.offsetMinutes, AdhkarReminderTime.MIN_OFFSET, AdhkarReminderTime.MAX_OFFSET, 5) {
                    set(t.copy(offsetMinutes = it))
                }
            }
            val zone = platform.displayZone()
            val today = Clock.System.now().toLocalDateTime(zone).date
            val at = remember(t) { platform.dayTimes(today)?.let { t.at(it, zone) } }
            if (at != null) Text(stringResource(Res.string.settings_today_at, formatTime(at, zone)), color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = { set(default) }) { Text(stringResource(Res.string.settings_reset)) }
        }
    }
}

@Composable
internal fun Stepper(label: String, value: Int, min: Int, max: Int, step: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        OutlinedButton(enabled = value > min, onClick = { onChange((value - step).coerceAtLeast(min)) }) { Text(stringResource(Res.string.settings_minus)) }
        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        OutlinedButton(enabled = value < max, onClick = { onChange((value + step).coerceAtMost(max)) }) { Text(stringResource(Res.string.settings_plus)) }
    }
}

@Composable
internal fun NumberField(label: String, value: Int, min: Int, max: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { v ->
            text = v.filter { it.isDigit() }.take(max.toString().length)
            text.toIntOrNull()?.takeIf { it in min..max }?.let(onChange)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
