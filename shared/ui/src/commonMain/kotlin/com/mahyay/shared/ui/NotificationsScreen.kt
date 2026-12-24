package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.adhan_card_bad
import com.mahyay.shared.ui.res.adhan_card_warn
import com.mahyay.shared.ui.res.adhkar_remind_toggle
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.notif_adhan_ok
import com.mahyay.shared.ui.res.notif_adhan_title
import com.mahyay.shared.ui.res.notif_adhkar_title
import com.mahyay.shared.ui.res.notif_open_adhkar
import com.mahyay.shared.ui.res.notif_open_prayer_settings
import com.mahyay.shared.ui.res.notif_open_reminder_times
import com.mahyay.shared.ui.res.notif_title
import com.mahyay.shared.ui.res.notif_web_note

/**
 * إدارة الإشعارات في مكان واحد: أذان كل صلاة، وتذكير الأذكار. كل قسم يتحكم مباشرة،
 * ويفتح كذلك مكانه الأصلي (إعدادات الصلاة والأذان، أوقات التذكير، الأذكار).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    platform: MahyayPlatform,
    onBack: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenReminderTimes: () -> Unit,
    onOpenAdhkar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tick = platform.rememberResumeTick()
    var local by remember { mutableIntStateOf(0) }
    val refresh = tick + local
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.notif_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (platform.isWeb) {
                    SectionCard { Text(stringResource(Res.string.notif_web_note), style = MaterialTheme.typography.bodyMedium) }
                    return@Column
                }
                val scheme = MaterialTheme.colorScheme
                SectionCard {
                    CardTitle(stringResource(Res.string.notif_adhan_title))
                    val level = remember(refresh) { platform.adhanStatus() }
                    Text(
                        stringResource(
                            when (level) {
                                StatusLevel.OK -> Res.string.notif_adhan_ok
                                StatusLevel.WARN -> Res.string.adhan_card_warn
                                else -> Res.string.adhan_card_bad
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = when (level) { StatusLevel.OK -> scheme.primary; StatusLevel.WARN -> scheme.tertiary; else -> scheme.error },
                    )
                    Prayer.adhanPrayers.forEach { prayer ->
                        PrayerModeRow(prayer, remember(refresh) { platform.mode(prayer) }) { mode ->
                            platform.setMode(prayer, mode)
                            platform.settingsChanged("settings")
                            local++
                        }
                    }
                    TextButton(onClick = onOpenPrayerSettings, modifier = Modifier.align(Alignment.End)) { Text(stringResource(Res.string.notif_open_prayer_settings)) }
                }
                SectionCard {
                    CardTitle(stringResource(Res.string.notif_adhkar_title))
                    var remind by remember { mutableStateOf(platform.readPref(PREF_ADHKAR_REMIND) == "1") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.adhkar_remind_toggle), modifier = Modifier.weight(1f))
                        Switch(checked = remind, onCheckedChange = {
                            remind = it
                            platform.writePref(PREF_ADHKAR_REMIND, if (it) "1" else "0")
                            platform.settingsChanged("adhkar-reminders")
                        })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onOpenAdhkar) { Text(stringResource(Res.string.notif_open_adhkar)) }
                        TextButton(onClick = onOpenReminderTimes) { Text(stringResource(Res.string.notif_open_reminder_times)) }
                    }
                }
            }
        }
    }
}
