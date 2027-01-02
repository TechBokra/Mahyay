package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.digital_khatt_v1
import com.mahyay.shared.ui.res.edition_flow_body
import com.mahyay.shared.ui.res.edition_madani
import com.mahyay.shared.ui.res.edition_madani_body
import com.mahyay.shared.ui.res.edition_shamarly
import com.mahyay.shared.ui.res.edition_shamarly_body
import com.mahyay.shared.ui.res.mushaf_edition
import com.mahyay.shared.ui.res.mushaf_edition_note
import com.mahyay.shared.ui.res.mushaf_edition_title
import com.mahyay.shared.ui.res.mushaf_mode_flow
import com.mahyay.shared.ui.res.waqf_jaiz
import com.mahyay.shared.ui.res.waqf_la
import com.mahyay.shared.ui.res.waqf_lazim
import com.mahyay.shared.ui.res.waqf_legend_source
import com.mahyay.shared.ui.res.waqf_legend_title
import com.mahyay.shared.ui.res.waqf_muanaqa
import com.mahyay.shared.ui.res.waqf_qila
import com.mahyay.shared.ui.res.waqf_sila
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.Font

/** إعدادات المصحف: المصحف الذي تقرأ فيه دائماً، ومعاني علامات الوقف. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafSettingsScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var edition by remember { mutableStateOf(loadEdition(platform)) }
    val scope = rememberCoroutineScope()
    val font = FontFamily(Font(Res.font.digital_khatt_v1))
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(Res.string.mushaf_edition)) }, navigationIcon = { BackPill(onClick = onBack) }) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            PageColumnNoInsets {
                MoreSection(stringResource(Res.string.mushaf_edition_title)) {
                    listOf(
                        Triple(MushafEdition.MADANI, Res.string.edition_madani, Res.string.edition_madani_body),
                        Triple(MushafEdition.SHAMARLY, Res.string.edition_shamarly, Res.string.edition_shamarly_body),
                        Triple(MushafEdition.FLOW, Res.string.mushaf_mode_flow, Res.string.edition_flow_body),
                    ).forEach { (e, title, body) ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(e == edition, role = Role.RadioButton) { edition = e; saveEdition(platform, e); scope.launch { alignKhatma(platform) } }.padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = e == edition, onClick = null, modifier = Modifier.padding(end = 12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Text(stringResource(Res.string.mushaf_edition_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp))
                }
                MoreSection(stringResource(Res.string.waqf_legend_title)) {
                    listOf(
                        "\u06D8" to Res.string.waqf_lazim,
                        "\u06D9" to Res.string.waqf_la,
                        "\u06DA" to Res.string.waqf_jaiz,
                        "\u06D6" to Res.string.waqf_sila,
                        "\u06D7" to Res.string.waqf_qila,
                        "\u06DB" to Res.string.waqf_muanaqa,
                    ).forEach { (sign, meaning) ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("\u0640$sign", style = TextStyle(fontFamily = font, fontSize = 38.sp, lineHeight = 44.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary), modifier = Modifier.width(48.dp).height(36.dp).wrapContentHeight(unbounded = true))
                            Text(stringResource(meaning), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                    Text(stringResource(Res.string.waqf_legend_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp))
                }
            }
        }
    }
}
