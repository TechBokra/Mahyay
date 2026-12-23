package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.dev_message_title
import com.mahyay.shared.ui.res.admin_title
import com.mahyay.shared.ui.res.admin_tile_body
import com.mahyay.shared.ui.res.hub_more_subtitle
import com.mahyay.shared.ui.res.hub_more_title
import com.mahyay.shared.ui.res.hub_quran_subtitle
import com.mahyay.shared.ui.res.hub_quran_title
import com.mahyay.shared.ui.res.hub_worship_subtitle
import com.mahyay.shared.ui.res.hub_worship_title
import com.mahyay.shared.ui.res.ic_beads
import com.mahyay.shared.ui.res.ic_book
import com.mahyay.shared.ui.res.ic_calendar
import com.mahyay.shared.ui.res.ic_chart
import com.mahyay.shared.ui.res.ic_clock
import com.mahyay.shared.ui.res.ic_headphones
import com.mahyay.shared.ui.res.ic_moon
import com.mahyay.shared.ui.res.ic_person
import com.mahyay.shared.ui.res.ic_settings
import com.mahyay.shared.ui.res.ic_star
import com.mahyay.shared.ui.res.ic_target
import com.mahyay.shared.ui.res.tile_account
import com.mahyay.shared.ui.res.tile_account_body
import com.mahyay.shared.ui.res.tile_account_signed
import com.mahyay.shared.ui.res.tile_adhkar
import com.mahyay.shared.ui.res.tile_adhkar_body
import com.mahyay.shared.ui.res.tile_calendar
import com.mahyay.shared.ui.res.tile_calendar_body
import com.mahyay.shared.ui.res.tile_goals
import com.mahyay.shared.ui.res.tile_goals_body
import com.mahyay.shared.ui.res.tile_hifz
import com.mahyay.shared.ui.res.tile_hifz_body
import com.mahyay.shared.ui.res.tile_khatma
import com.mahyay.shared.ui.res.tile_khatma_body
import com.mahyay.shared.ui.res.tile_listen
import com.mahyay.shared.ui.res.tile_listen_body
import com.mahyay.shared.ui.res.tile_mushaf
import com.mahyay.shared.ui.res.tile_mushaf_body
import com.mahyay.shared.ui.res.tile_nawafil
import com.mahyay.shared.ui.res.tile_nawafil_body
import com.mahyay.shared.ui.res.tile_settings
import com.mahyay.shared.ui.res.tile_settings_body
import com.mahyay.shared.ui.res.tile_stats
import com.mahyay.shared.ui.res.tile_stats_body
import com.mahyay.shared.ui.res.privacy_policy
import com.mahyay.shared.ui.res.terms_of_use
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource

private data class Tile(val icon: DrawableResource, val title: StringResource, val body: StringResource, val gold: Boolean, val onClick: () -> Unit)

/** شبكة بلاطات بعمودين. */
@Composable
private fun TileGrid(tiles: List<Tile>) {
    tiles.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { t ->
                HubTile(t.icon, stringResource(t.title), stringResource(t.body), t.gold, Modifier.weight(1f), t.onClick)
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** قسم «القرآن»: المصحف والاستماع والحفظ وختمتي، وورد الختمة. */
@Composable
fun QuranHub(platform: MahyayPlatform, onOpenMushaf: () -> Unit, onOpenListen: () -> Unit, onOpenHifz: () -> Unit, onOpenKhatma: () -> Unit) {
    PageColumn {
        HubTitle(stringResource(Res.string.hub_quran_title), stringResource(Res.string.hub_quran_subtitle))
        TileGrid(
            listOf(
                Tile(Res.drawable.ic_book, Res.string.tile_mushaf, Res.string.tile_mushaf_body, false, onOpenMushaf),
                Tile(Res.drawable.ic_headphones, Res.string.tile_listen, Res.string.tile_listen_body, false, onOpenListen),
                Tile(Res.drawable.ic_star, Res.string.tile_hifz, Res.string.tile_hifz_body, true, onOpenHifz),
                Tile(Res.drawable.ic_clock, Res.string.tile_khatma, Res.string.tile_khatma_body, true, onOpenKhatma),
            ),
        )
    }
}

/** قسم «العبادات»: الأذكار والنوافل والأهداف والإحصائيات. */
@Composable
fun WorshipHub(platform: MahyayPlatform, onOpenAdhkar: () -> Unit, onOpenNawafil: () -> Unit, onOpenGoals: () -> Unit, onOpenStats: () -> Unit) {
    PageColumn {
        HubTitle(stringResource(Res.string.hub_worship_title), stringResource(Res.string.hub_worship_subtitle))
        TileGrid(
            buildList {
                add(Tile(Res.drawable.ic_beads, Res.string.tile_adhkar, Res.string.tile_adhkar_body, true, onOpenAdhkar))
                add(Tile(Res.drawable.ic_moon, Res.string.tile_nawafil, Res.string.tile_nawafil_body, false, onOpenNawafil))
                add(Tile(Res.drawable.ic_chart, Res.string.tile_stats, Res.string.tile_stats_body, false, onOpenStats))
                if (platform.account.available) add(Tile(Res.drawable.ic_target, Res.string.tile_goals, Res.string.tile_goals_body, true, onOpenGoals))
            },
        )
    }
}

/** قسم «المزيد»: الحساب والإعدادات والتقويم، وروابط الخصوصية والشروط. */
@Composable
fun MoreHub(platform: MahyayPlatform, onOpenAccount: () -> Unit, onOpenSettings: () -> Unit, onOpenCalendar: () -> Unit, onOpenAdmin: () -> Unit, onOpenLegal: (terms: Boolean) -> Unit = {}, onOpenDevMessage: () -> Unit = {}) {
    val user by platform.account.user.collectAsState()
    var isAdmin by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(user?.uid) { isAdmin = user != null && platform.account.loadProfile()?.isAdmin == true }
    PageColumn {
        HubTitle(stringResource(Res.string.hub_more_title), stringResource(Res.string.hub_more_subtitle))
        if (platform.account.available) {
            SectionCard(onClick = onOpenAccount) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Res.drawable.ic_person)
                    Spacer(Modifier.width(12.dp))
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.tile_account), style = MaterialTheme.typography.titleMedium)
                        Text(
                            user?.let { stringResource(Res.string.tile_account_signed, it.email ?: it.displayName ?: "") } ?: stringResource(Res.string.tile_account_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        TileGrid(
            listOf(
                Tile(Res.drawable.ic_settings, Res.string.tile_settings, Res.string.tile_settings_body, false, onOpenSettings),
                Tile(Res.drawable.ic_calendar, Res.string.tile_calendar, Res.string.tile_calendar_body, true, onOpenCalendar),
            ),
        )
        if (isAdmin) {
            HubTile(Res.drawable.ic_settings, stringResource(Res.string.admin_title), stringResource(Res.string.admin_tile_body), true, Modifier.fillMaxWidth(), onOpenAdmin)
        }
        LegalLinks(onOpenLegal, onOpenDevMessage)
    }
}

/** روابط سياسة الخصوصية وشروط الاستخدام (يشترط Google Play إتاحتها من داخل التطبيق). */
@Composable
internal fun LegalLinks(onOpenLegal: (terms: Boolean) -> Unit, onOpenDevMessage: () -> Unit = {}) {
    // داخل التطبيق نفسه (قرار صاحب المنتج 2026-12-23)، بالنص المنشور على الموقع.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        TextButton(onClick = { onOpenLegal(false) }) {
            Text(stringResource(Res.string.privacy_policy), style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = { onOpenLegal(true) }) {
            Text(stringResource(Res.string.terms_of_use), style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = onOpenDevMessage) {
            Text(stringResource(Res.string.dev_message_title), style = MaterialTheme.typography.bodySmall)
        }
    }
}
