package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.mahyay.shared.ui.res.push_status_fail
import com.mahyay.shared.ui.res.push_status_ok
import com.mahyay.shared.ui.res.push_status_title
import com.mahyay.shared.ui.res.notif_khatma_body
import com.mahyay.shared.ui.res.notif_khatma
import com.mahyay.shared.ui.res.notif_occasions_body
import com.mahyay.shared.ui.res.notif_occasions
import com.mahyay.shared.ui.res.notif_fasting_body
import com.mahyay.shared.ui.res.notif_fasting
import com.mahyay.shared.ui.res.notif_daily_title
import com.mahyay.shared.ui.res.adhan_card_bad
import com.mahyay.shared.ui.res.adhan_card_warn
import com.mahyay.shared.ui.res.adhkar_remind_toggle
import com.mahyay.shared.ui.res.notif_adhan_ok
import com.mahyay.shared.ui.res.notif_adhan_title
import com.mahyay.shared.ui.res.notif_adhkar_title
import com.mahyay.shared.ui.res.notif_after
import com.mahyay.shared.ui.res.notif_after_body
import com.mahyay.shared.ui.res.notif_after_min
import com.mahyay.shared.ui.res.notif_open_adhkar
import com.mahyay.shared.ui.res.notif_open_prayer_settings
import com.mahyay.shared.ui.res.notif_open_reminder_times
import com.mahyay.shared.ui.res.notif_title
import com.mahyay.shared.ui.res.notif_next
import com.mahyay.shared.ui.res.notif_next_body
import com.mahyay.shared.ui.res.notif_next_title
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
                navigationIcon = { BackPill(onClick = onBack) },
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
                    CardTitle(stringResource(Res.string.notif_next_title))
                    DailyToggle(platform, PREF_NEXT_PRAYER, stringResource(Res.string.notif_next), stringResource(Res.string.notif_next_body))
                }
                // إعلانات الإدارة: هل اشترك الجهاز في موضوع الإعلانات؟ (يحفظه Announcements عند التشغيل)
                platform.readPref("push.status")?.let { st ->
                    SectionCard {
                        CardTitle(stringResource(Res.string.push_status_title))
                        Text(
                            if (st == "ok") stringResource(Res.string.push_status_ok) else stringResource(Res.string.push_status_fail, st.removePrefix("fail:")),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (st == "ok") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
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
                    AfterPrayerToggle(platform)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onOpenAdhkar) { Text(stringResource(Res.string.notif_open_adhkar)) }
                        TextButton(onClick = onOpenReminderTimes) { Text(stringResource(Res.string.notif_open_reminder_times)) }
                    }
                }
                SectionCard {
                    CardTitle(stringResource(Res.string.notif_daily_title))
                    DailyToggle(platform, PREF_REMIND_FASTING, stringResource(Res.string.notif_fasting), stringResource(Res.string.notif_fasting_body))
                    DailyToggle(platform, PREF_REMIND_OCCASIONS, stringResource(Res.string.notif_occasions), stringResource(Res.string.notif_occasions_body))
                    DailyToggle(platform, PREF_REMIND_KHATMA, stringResource(Res.string.notif_khatma), stringResource(Res.string.notif_khatma_body))
                }
            }
        }
    }
}

/** يقرؤهما AfterPrayerReminder، والافتراضي فيه أيضاً. */
private const val PREF_AFTER_PRAYER = "adhkar.after"
private const val PREF_AFTER_MINUTES = "adhkar.after.min"
private const val AFTER_DEFAULT = 25

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AfterPrayerToggle(platform: MahyayPlatform) {
    var on by remember { mutableStateOf(platform.readPref(PREF_AFTER_PRAYER) == "1") }
    DailyToggle(platform, PREF_AFTER_PRAYER, stringResource(Res.string.notif_after), stringResource(Res.string.notif_after_body)) { on = it }
    if (!on) return
    var minutes by remember { mutableIntStateOf(platform.readPref(PREF_AFTER_MINUTES)?.toIntOrNull() ?: AFTER_DEFAULT) }
    Text(stringResource(Res.string.notif_after_min, ar(minutes)), style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(15, 20, 25, 30, 40).forEach { m ->
            FilterChip(selected = m == minutes, onClick = {
                minutes = m
                platform.writePref(PREF_AFTER_MINUTES, m.toString())
                platform.settingsChanged("adhkar-reminders")
            }, label = { Text(ar(m)) })
        }
    }
}

/** الإشعار الثابت؛ يقرؤه NextPrayerNotification. */
internal const val PREF_NEXT_PRAYER = "notif.next"
/** مفاتيح التذكيرات اليومية؛ تقرؤها DailyReminders في أندرويد من التفضيلات نفسها. */
internal const val PREF_REMIND_FASTING = "remind.fasting"
internal const val PREF_REMIND_OCCASIONS = "remind.occasions"
internal const val PREF_REMIND_KHATMA = "remind.khatma"

@Composable
private fun DailyToggle(platform: MahyayPlatform, key: String, title: String, body: String, onChange: (Boolean) -> Unit = {}) {
    var on by remember { mutableStateOf(platform.readPref(key) == "1") }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = on, onCheckedChange = {
            on = it
            onChange(it)
            platform.writePref(key, if (it) "1" else "0")
            platform.settingsChanged("daily-reminders")
        })
    }
}
