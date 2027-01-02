package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.ic_calendar
import com.mahyay.shared.ui.res.hijri_title
import com.mahyay.shared.ui.res.hijri_minus
import com.mahyay.shared.ui.res.hijri_zero
import com.mahyay.shared.ui.res.hijri_plus
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.setValue
import com.mahyay.shared.ui.res.ic_clock
import com.mahyay.shared.ui.res.ic_mosque
import com.mahyay.shared.ui.res.ic_person
import com.mahyay.shared.ui.res.ic_settings
import com.mahyay.shared.ui.res.more_account_guest
import com.mahyay.shared.ui.res.more_prayer_body
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.more_mushaf_body
import com.mahyay.shared.ui.res.mushaf_edition
import com.mahyay.shared.ui.res.more_reminders
import com.mahyay.shared.ui.res.more_reminders_body
import com.mahyay.shared.ui.res.more_section_account
import com.mahyay.shared.ui.res.more_section_settings
import com.mahyay.shared.ui.res.notif_row_body
import com.mahyay.shared.ui.res.notif_title
import com.mahyay.shared.ui.res.prayer_settings_title
import com.mahyay.shared.ui.res.settings_hub_title
import com.mahyay.shared.ui.res.tile_account
import com.mahyay.shared.ui.res.tile_account_signed

/** «حسابي والإعدادات»: الحساب، ثم إعدادات التطبيق (الإشعارات، والصلاة، والتذكيرات، والمظهر). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHubScreen(
    platform: MahyayPlatform,
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenMushafSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val user by platform.account.user.collectAsState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(Res.string.settings_hub_title)) }, navigationIcon = { BackPill(onClick = onBack) }) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            PageColumnNoInsets {
                if (platform.account.available) {
                    MoreSection(stringResource(Res.string.more_section_account)) {
                        MoreRow(
                            Res.drawable.ic_person, stringResource(Res.string.tile_account),
                            user?.let { stringResource(Res.string.tile_account_signed, it.email ?: it.displayName ?: "") } ?: stringResource(Res.string.more_account_guest),
                            onClick = onOpenAccount,
                        )
                    }
                }
                MoreSection(stringResource(Res.string.more_section_settings)) {
                    MoreRow(Res.drawable.ic_clock, stringResource(Res.string.notif_title), stringResource(Res.string.notif_row_body), gold = true, onClick = onOpenNotifications)
                    MoreRow(Res.drawable.ic_mosque, stringResource(Res.string.prayer_settings_title), stringResource(Res.string.more_prayer_body), onClick = onOpenPrayerSettings)
                    MoreRow(Res.drawable.ic_settings, stringResource(Res.string.more_reminders), stringResource(Res.string.more_reminders_body), gold = true, onClick = onOpenReminders)
                    MoreRow(Res.drawable.ic_book, stringResource(Res.string.mushaf_edition), stringResource(Res.string.more_mushaf_body), onClick = onOpenMushafSettings)
                    ThemeRow(platform)
                    HijriOffsetRow(platform)
                    WhoRow(platform)
                }
            }
        }
    }
}

/** تعديل التاريخ الهجري يوماً للأمام أو للخلف ليوافق رؤية بلدك. يؤثر في التقويم والمناسبات ورمضان. */
@Composable
private fun HijriOffsetRow(platform: MahyayPlatform) {
    var offset by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(platform.hijriOffset) }
    androidx.compose.foundation.layout.Row(
        Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        IconTile(Res.drawable.ic_calendar, false)
        androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.hijri_title), style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                listOf(-1 to Res.string.hijri_minus, 0 to Res.string.hijri_zero, 1 to Res.string.hijri_plus).forEach { (v, label) ->
                    androidx.compose.material3.FilterChip(
                        selected = offset == v,
                        onClick = { platform.hijriOffset = v; offset = v },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        }
    }
}
