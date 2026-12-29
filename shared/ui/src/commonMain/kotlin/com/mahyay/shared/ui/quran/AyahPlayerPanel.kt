package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.content.AyahMode
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.Teaching
import com.mahyay.core.content.TimedReciters
import com.mahyay.shared.ui.res.*
import org.jetbrains.compose.resources.painterResource

/** آيات صفحة [ref] من عندها إلى آخر الصفحة. */
internal fun toPageEnd(ref: AyahRef): List<AyahRef> {
    val last = QuranIndex.pageRange(QuranIndex.page(ref)).last
    return generateSequence(ref) { r ->
        when {
            r >= last -> null
            r.ayah < QuranIndex.ayahCount(r.surah) -> AyahRef(r.surah, r.ayah + 1)
            else -> AyahRef(r.surah + 1, 1)
        }
    }.toList()
}

/** يبدأ من [ref] بالطريقة التي اختارها المستخدم آخر مرة. */
internal fun startAyah(platform: MahyayPlatform, ref: AyahRef, names: List<String>) =
    if (AyahPlayer.teaches(platform)) AyahPlayer.teach(platform, toPageEnd(ref), names) else AyahPlayer.recite(platform, ref, names)

/** شريط التلاوة: الآية والقارئ، والتحكم، والخيارات. [fixedRange]: مقطع الحفظ، فلا يتغير إلى تلاوة متصلة. */
@Composable
internal fun AyahPlayerPanel(platform: MahyayPlatform, names: List<String>, fixedRange: Boolean = false, onLocate: () -> Unit = {}) {
    val now by AyahPlayer.now.collectAsState()
    val n = now ?: return
    val audio by platform.quranAudio.state.collectAsState()
    var options by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    if (n.mode == AyahMode.TEACH && !n.finished && !n.paused) platform.KeepScreenOn()
    Surface(color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable(role = Role.Button, onClick = onLocate)) {
                    Text(stringResource(Res.string.ayah_bar_ref, names.getOrElse(n.ref.surah - 1) { "" }, arabicDigits(n.ref.ayah)), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(
                        when {
                            n.problem == AyahProblem.NETWORK -> stringResource(Res.string.ayah_err_net)
                            n.problem == AyahProblem.TIMING -> stringResource(Res.string.ayah_err_timing)
                            n.problem == AyahProblem.AUDIO -> stringResource(Res.string.listen_audio_error)
                            n.finished -> stringResource(Res.string.ayah_finished)
                            n.silence -> stringResource(Res.string.ayah_your_turn)
                            n.mode == AyahMode.TEACH -> stringResource(Res.string.ayah_round, n.round, n.of)
                            else -> n.reciter.name
                        },
                        style = MaterialTheme.typography.bodySmall, color = if (n.problem != null) scheme.error else if (n.silence) scheme.tertiary else scheme.onPrimaryContainer, maxLines = 2,
                    )
                }
                IconButton(onClick = { options = true }) { Icon(painterResource(Res.drawable.ic_settings), stringResource(Res.string.ayah_options)) }
                IconButton(onClick = { AyahPlayer.stop(platform) }) { Icon(painterResource(Res.drawable.ic_cross), stringResource(Res.string.ayah_stop)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { AyahPlayer.skip(platform, -1) }) { Icon(painterResource(Res.drawable.ic_skip_prev), stringResource(Res.string.ayah_prev), modifier = Modifier.size(28.dp)) }
                val running = if (n.silence) !n.paused else audio.playing
                Surface(onClick = { AyahPlayer.toggle(platform) }, shape = RoundedCornerShape(50), color = scheme.primary, contentColor = scheme.onPrimary) {
                    if (n.loading || (audio.buffering && !n.silence && !n.paused && n.problem == null && !n.finished)) CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), color = scheme.onPrimary, strokeWidth = 2.5.dp)
                    else Icon(painterResource(if (running) Res.drawable.ic_pause else Res.drawable.ic_play), stringResource(if (running) Res.string.listen_pause else Res.string.listen_play), modifier = Modifier.padding(10.dp).size(28.dp))
                }
                IconButton(onClick = { AyahPlayer.skip(platform, 1) }) { Icon(painterResource(Res.drawable.ic_skip_next), stringResource(Res.string.ayah_next), modifier = Modifier.size(28.dp)) }
            }
        }
    }
    if (options) AyahOptions(platform, n, names, fixedRange) { options = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahOptions(platform: MahyayPlatform, now: AyahNow, names: List<String>, fixedRange: Boolean, onClose: () -> Unit) {
    var teach by remember { mutableStateOf(now.mode == AyahMode.TEACH) }
    var single by remember { mutableStateOf(now.refs.size == 1) }
    var repeats by remember { mutableStateOf(AyahPlayer.repeats(platform)) }
    var pauses by remember { mutableStateOf(AyahPlayer.pauses(platform)) }
    var reciter by remember { mutableStateOf(now.reciter) }
    val type = MaterialTheme.typography
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.ayah_options)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!fixedRange) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !teach, onClick = { teach = false }, label = { Text(stringResource(Res.string.ayah_mode_recite)) })
                    FilterChip(selected = teach, onClick = { teach = true }, label = { Text(stringResource(Res.string.ayah_mode_teach)) })
                }
                Text(stringResource(if (teach) Res.string.ayah_teach_body else Res.string.ayah_recite_body), style = type.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (teach) {
                    if (!fixedRange) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = single, onClick = { single = true }, label = { Text(stringResource(Res.string.ayah_range_one)) })
                        FilterChip(selected = !single, onClick = { single = false }, label = { Text(stringResource(Res.string.ayah_range_page)) })
                    }
                    Text(stringResource(Res.string.ayah_repeat), style = type.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Teaching.REPEATS.forEach { k -> FilterChip(selected = repeats == k, onClick = { repeats = k }, label = { Text(ar(k)) }) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val label = stringResource(Res.string.ayah_pause)
                        Text(label, style = type.titleSmall, modifier = Modifier.weight(1f))
                        Switch(checked = pauses, onCheckedChange = { pauses = it }, modifier = Modifier.semantics { contentDescription = label })
                    }
                }
                Text(stringResource(Res.string.ayah_reciter), style = type.titleSmall)
                TimedReciters.ALL.forEach { r ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.RadioButton) { reciter = r }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = r.read == reciter.read, onClick = { reciter = r })
                        Text(r.name, style = type.bodyLarge)
                    }
                }
                Text(stringResource(Res.string.listen_source), style = type.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                AyahPlayer.setReciter(platform, reciter); AyahPlayer.setRepeats(platform, repeats); AyahPlayer.setPauses(platform, pauses)
                if (fixedRange) AyahPlayer.restart(platform, now.ref)
                else {
                    AyahPlayer.setTeaches(platform, teach)
                    if (teach) AyahPlayer.teach(platform, if (single) listOf(now.ref) else toPageEnd(now.ref), names) else AyahPlayer.recite(platform, now.ref, names)
                }
                onClose()
            }) { Text(stringResource(Res.string.ayah_apply)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.goals_cancel)) } },
    )
}
