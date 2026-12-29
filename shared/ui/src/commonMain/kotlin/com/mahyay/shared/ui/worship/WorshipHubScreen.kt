package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.goals_title
import com.mahyay.shared.ui.res.nawafil_title
import com.mahyay.shared.ui.res.stats_title
import com.mahyay.shared.ui.res.worship_hub_title

/**
 * «عباداتي»: الأهداف والنوافل والإحصائيات في صفحة واحدة بثلاثة أقسام.
 * النافلة تُضاف هدفاً من قسمها، و«ورد القراءة» يُنجز هدف القراءة تلقائياً.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorshipHubScreen(platform: MahyayPlatform, onBack: (() -> Unit)?, initialTab: Int = 0, modifier: Modifier = Modifier, onOpenPalm: () -> Unit = {}) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = if (onBack == null) androidx.compose.foundation.layout.WindowInsets.statusBars else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(Res.string.worship_hub_title)) }, navigationIcon = { if (onBack != null) BackPill(onClick = onBack) }) },
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            val tabs = buildList {
                if (platform.account.available) add(0 to stringResource(Res.string.goals_title))
                add(1 to stringResource(Res.string.nawafil_title))
                add(2 to stringResource(Res.string.stats_title))
            }
            val selected = tabs.indexOfFirst { it.first == tab }.coerceAtLeast(0)
            SecondaryTabRow(selectedTabIndex = selected) {
                tabs.forEachIndexed { i, (id, label) -> Tab(selected = i == selected, onClick = { tab = id }, text = { Text(label) }) }
            }
            when (tabs[selected].first) {
                0 -> GoalsScreen(platform, onBack = {}, embedded = true)
                1 -> NawafilScreen(platform, onBack = {}, embedded = true)
                else -> StatisticsScreen(platform, onBack = {}, embedded = true, onOpenPalm = onOpenPalm)
            }
        }
    }
}
