package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.mahyay.shared.ui.res.report_title
import com.mahyay.shared.ui.res.report_row_body
import com.mahyay.shared.ui.res.more_hadith_body
import com.mahyay.shared.ui.res.more_hadith
import com.mahyay.shared.ui.res.more_qada_body
import com.mahyay.shared.ui.res.more_qada
import com.mahyay.shared.ui.res.ic_search
import com.mahyay.shared.ui.res.quran_search_hint
import com.mahyay.shared.ui.res.worship_hub_body
import com.mahyay.shared.ui.res.worship_hub_title
import com.mahyay.shared.ui.res.settings_hub_body_guest
import com.mahyay.shared.ui.res.settings_hub_title
import com.mahyay.shared.ui.res.ic_theme
import com.mahyay.shared.ui.res.qtile_khatma_body
import com.mahyay.shared.ui.res.qtile_hifz_body
import com.mahyay.shared.ui.res.qtile_listen_body
import com.mahyay.shared.ui.res.qtile_mushaf_body
import com.mahyay.shared.ui.res.theme_dark
import com.mahyay.shared.ui.res.theme_light
import com.mahyay.shared.ui.res.theme_system
import com.mahyay.shared.ui.res.theme_title
import com.mahyay.shared.ui.res.about_version
import com.mahyay.shared.ui.res.quran_tafsir_hint
import com.mahyay.shared.ui.res.notif_title
import com.mahyay.shared.ui.res.notif_row_body
import com.mahyay.shared.ui.res.dev_message_title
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
import com.mahyay.shared.ui.res.ic_palm
import com.mahyay.shared.ui.res.ic_bell
import com.mahyay.shared.ui.res.inbox_title
import com.mahyay.shared.ui.res.faq_title
import com.mahyay.shared.ui.res.faq_row_body
import com.mahyay.shared.ui.res.inbox_unread
import com.mahyay.shared.ui.res.inbox_row_body
import com.mahyay.shared.ui.res.kids_palm_title
import com.mahyay.shared.ui.res.palm_row_body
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import kotlinx.datetime.toLocalDateTime
import com.mahyay.shared.ui.res.surah_names
import com.mahyay.shared.ui.res.mushaf_surahs
import com.mahyay.shared.ui.res.mushaf_ajza
import com.mahyay.shared.ui.res.mushaf_juz
import com.mahyay.shared.ui.res.index_page_short
import com.mahyay.shared.ui.res.index_bookmark_at
import com.mahyay.shared.ui.res.quran_tab_index
import com.mahyay.shared.ui.res.more_section_account
import com.mahyay.shared.ui.res.more_section_settings
import com.mahyay.shared.ui.res.more_section_worship
import com.mahyay.shared.ui.res.more_section_about
import com.mahyay.shared.ui.res.more_account_guest
import com.mahyay.shared.ui.res.more_reminders
import com.mahyay.shared.ui.res.more_reminders_body
import com.mahyay.shared.ui.res.more_prayer_body
import com.mahyay.shared.ui.res.prayer_settings_title
import com.mahyay.shared.ui.res.dev_message_waqf
import com.mahyay.shared.ui.res.ic_mosque
import com.mahyay.shared.ui.res.ic_heart
import com.mahyay.shared.ui.res.ic_info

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

/**
 * تبويب «القرآن»: استكمال القراءة وورد الختمة، واختصارات المصحف والاستماع والحفظ والختمة،
 * ثم فهرس السور والأجزاء كاملاً في الصفحة نفسها؛ لمسة على سورة تفتح صفحتها مباشرة.
 */
@Composable
fun QuranHub(platform: MahyayPlatform, onOpenMushaf: () -> Unit, onOpenListen: () -> Unit, onOpenHifz: () -> Unit, onOpenKhatma: () -> Unit, onOpenSearch: () -> Unit = {}) {
    val tick = platform.rememberResumeTick()
    val today = remember(tick) { kotlin.time.Clock.System.now().toLocalDateTime(platform.displayZone()).date }
    val names = org.jetbrains.compose.resources.stringArrayResource(Res.array.surah_names)
    var juzTab by rememberSaveable { mutableIntStateOf(0) }
    val bookmark = remember(tick) { platform.readPref(PREF_BOOKMARK_PAGE)?.toIntOrNull()?.takeIf { it in 1..604 } }
    fun openAt(page: Int) {
        platform.writePref(PREF_LAST_PAGE, page.toString())
        platform.writePref(PREF_MUSHAF_DIRECT, "1")
        onOpenMushaf()
    }
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val w = Modifier.widthIn(max = 640.dp).fillMaxWidth()
        item { Column(w) { HubTitle(stringResource(Res.string.hub_quran_title), stringResource(Res.string.hub_quran_subtitle)) } }
        item {
            // البحث في المصحف بالكلمة أو باسم السورة.
            androidx.compose.material3.Surface(
                onClick = onOpenSearch,
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = w,
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(painterResource(Res.drawable.ic_search), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(Res.string.quran_search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Column(w, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureTile(Res.drawable.ic_book, stringResource(Res.string.tile_mushaf), stringResource(Res.string.qtile_mushaf_body), TileTone.GREEN, Modifier.weight(1f).fillMaxHeight(), onOpenMushaf)
                    FeatureTile(Res.drawable.ic_headphones, stringResource(Res.string.tile_listen), stringResource(Res.string.qtile_listen_body), TileTone.NIGHT, Modifier.weight(1f).fillMaxHeight(), onOpenListen)
                }
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureTile(Res.drawable.ic_star, stringResource(Res.string.tile_hifz), stringResource(Res.string.qtile_hifz_body), TileTone.TEAL, Modifier.weight(1f).fillMaxHeight(), onOpenHifz)
                    FeatureTile(Res.drawable.ic_clock, stringResource(Res.string.tile_khatma), stringResource(Res.string.qtile_khatma_body), TileTone.GOLD, Modifier.weight(1f).fillMaxHeight(), onOpenKhatma)
                }
            }
        }
        item { Column(w) { ContinueReading(platform, today, tick, onOpenMushaf, onOpenKhatma) } }
        item {
            // إظهار أن في المصحف تفسيراً (ملاحظة صاحب المنتج 2026-12-24).
            Surface(onClick = onOpenMushaf, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f), modifier = w) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Res.drawable.ic_info, true)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(Res.string.quran_tafsir_hint), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            Column(w.padding(top = 6.dp)) {
                CardTitle(stringResource(Res.string.quran_tab_index))
                androidx.compose.material3.TabRow(selectedTabIndex = juzTab) {
                    androidx.compose.material3.Tab(juzTab == 0, { juzTab = 0 }, text = { Text(stringResource(Res.string.mushaf_surahs)) })
                    androidx.compose.material3.Tab(juzTab == 1, { juzTab = 1 }, text = { Text(stringResource(Res.string.mushaf_ajza)) })
                }
            }
        }
        if (juzTab == 0) {
            items((1..com.mahyay.core.content.QuranIndex.surahCount).toList(), key = { "s$it" }) { s ->
                val page = com.mahyay.core.content.QuranIndex.page(com.mahyay.core.content.AyahRef(s, 1))
                val marked = bookmark != null && com.mahyay.core.content.QuranIndex.pageRange(bookmark).let { r -> s in r.first.surah..r.last.surah }
                IndexLine(w, ar(s), names.getOrElse(s - 1) { "" }, page, if (marked) bookmark else null) { openAt(page) }
            }
        } else {
            items((1..30).toList(), key = { "j$it" }) { j ->
                val page = juzStartPage(j)
                val marked = bookmark != null && (1..30).last { juzStartPage(it) <= bookmark } == j
                IndexLine(w, ar(j), stringResource(Res.string.mushaf_juz, j), page, if (marked) bookmark else null) { openAt(page) }
            }
        }
    }
}

@Composable
private fun IndexLine(modifier: Modifier, number: String, label: String, page: Int, bookmark: Int?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = scheme.surfaceContainerHighest, modifier = modifier) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(scheme.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Text(number, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (bookmark != null) Text(stringResource(Res.string.index_bookmark_at, bookmark), style = MaterialTheme.typography.labelSmall, color = scheme.tertiary)
            }
            Text(stringResource(Res.string.index_page_short, page), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
    }
}

/** صف في قائمة «المزيد»: أيقونة صغيرة، وعنوان، وسطر وصف، وسهم. */
@Composable
internal fun MoreRow(icon: DrawableResource, title: String, body: String?, gold: Boolean = false, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, gold)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (body != null) Text(body, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2)
        }
        Text("‹", style = MaterialTheme.typography.titleLarge, color = scheme.onSurfaceVariant)
    }
}

@Composable
internal fun MoreSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
    SectionCard(padding = 8.dp, content = content)
}

/** «المظهر»: تلقائي حسب الجهاز، أو فاتح، أو داكن. يتغيّر فوراً ويُحفظ. */
@Composable
internal fun ThemeRow(platform: MahyayPlatform) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(Res.drawable.ic_theme, true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.theme_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                listOf(
                    "system" to stringResource(Res.string.theme_system),
                    "light" to stringResource(Res.string.theme_light),
                    "dark" to stringResource(Res.string.theme_dark),
                ).forEach { (mode, label) ->
                    androidx.compose.material3.FilterChip(
                        selected = (ThemeMode.mode ?: "system") == mode,
                        onClick = { ThemeMode.mode = mode; platform.writePref(ThemeMode.PREF_THEME, mode) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

/** قسم «المزيد»: قائمة مقسّمة — حسابي، وإعدادات التطبيق، والعبادات، وعن التطبيق. */
@Composable
fun MoreHub(
    platform: MahyayPlatform,
    onOpenAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenLegal: (terms: Boolean) -> Unit = {},
    onOpenDevMessage: () -> Unit = {},
    onOpenPrayerSettings: () -> Unit = {},
    onOpenNawafil: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenSettingsHub: () -> Unit = {},
    onOpenQada: () -> Unit = {},
    onOpenHadith: () -> Unit = {},
    onOpenFaq: () -> Unit = {},
    onOpenReport: () -> Unit = {},
    onOpenPalm: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
) {
    val user by platform.account.user.collectAsState()
    val qadaShown = remember { qadaVisible(platform) }
    PageColumn {
        HubTitle(stringResource(Res.string.hub_more_title), stringResource(Res.string.hub_more_subtitle))
        // الحساب وإعدادات التطبيق في صف واحد، وتفاصيلها في شاشة «حسابي والإعدادات».
        MoreSection(stringResource(Res.string.more_section_settings)) {
            MoreRow(
                Res.drawable.ic_person, stringResource(Res.string.settings_hub_title),
                user?.let { stringResource(Res.string.tile_account_signed, it.email ?: it.displayName ?: "") } ?: stringResource(Res.string.settings_hub_body_guest),
                gold = true, onClick = onOpenSettingsHub,
            )
            val unread = remember(InboxStore.version) { InboxStore.unread(platform) }
            MoreRow(Res.drawable.ic_bell, stringResource(Res.string.inbox_title), if (unread > 0) stringResource(Res.string.inbox_unread, unread) else stringResource(Res.string.inbox_row_body), onClick = onOpenInbox)
        }
        MoreSection(stringResource(Res.string.more_section_worship)) {
            MoreRow(Res.drawable.ic_palm, stringResource(Res.string.kids_palm_title), stringResource(Res.string.palm_row_body), onClick = onOpenPalm)
            MoreRow(Res.drawable.ic_calendar, stringResource(Res.string.tile_calendar), stringResource(Res.string.tile_calendar_body), gold = true, onClick = onOpenCalendar)
            if (qadaShown) MoreRow(Res.drawable.ic_moon, stringResource(Res.string.more_qada), stringResource(Res.string.more_qada_body), onClick = onOpenQada)
            MoreRow(Res.drawable.ic_book, stringResource(Res.string.more_hadith), stringResource(Res.string.more_hadith_body), onClick = onOpenHadith)
        }
        MoreSection(stringResource(Res.string.more_section_about)) {
            MoreRow(Res.drawable.ic_info, stringResource(Res.string.faq_title), stringResource(Res.string.faq_row_body), gold = true, onClick = onOpenFaq)
            MoreRow(Res.drawable.ic_info, stringResource(Res.string.report_title), stringResource(Res.string.report_row_body), onClick = onOpenReport)
            MoreRow(Res.drawable.ic_heart, stringResource(Res.string.dev_message_title), stringResource(Res.string.dev_message_waqf), gold = true, onClick = onOpenDevMessage)
            MoreRow(Res.drawable.ic_info, stringResource(Res.string.privacy_policy), null, onClick = { onOpenLegal(false) })
            MoreRow(Res.drawable.ic_info, stringResource(Res.string.terms_of_use), null, onClick = { onOpenLegal(true) })
        }
        if (platform.appVersion.isNotBlank()) {
            Text(
                stringResource(Res.string.about_version, platform.appVersion),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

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
