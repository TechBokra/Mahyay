package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.mahyay.shared.ui.res.adhkar_favorite
import com.mahyay.shared.ui.res.adhkar_favorites
import com.mahyay.shared.ui.res.adhkar_unfavorite
import com.mahyay.shared.ui.res.ic_star
import com.mahyay.shared.ui.res.ic_play
import com.mahyay.shared.ui.res.ic_pause
import com.mahyay.shared.ui.res.ic_skip_next
import com.mahyay.shared.ui.res.ic_skip_prev
import com.mahyay.shared.ui.res.listen_all_reciters
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mahyay.core.content.Moshaf
import com.mahyay.core.content.Mp3Quran
import com.mahyay.core.content.Reciter
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.listen_delete
import com.mahyay.shared.ui.res.listen_saved
import com.mahyay.shared.ui.res.listen_downloading
import com.mahyay.shared.ui.res.listen_download
import com.mahyay.shared.ui.res.listen_offline_hint
import com.mahyay.shared.ui.res.ic_headphones
import com.mahyay.shared.ui.res.listen_after_end
import com.mahyay.shared.ui.res.listen_after_next
import com.mahyay.shared.ui.res.listen_after_repeat
import com.mahyay.shared.ui.res.listen_after_stop
import com.mahyay.shared.ui.res.listen_audio_error
import com.mahyay.shared.ui.res.listen_change_reciter
import com.mahyay.shared.ui.res.listen_error
import com.mahyay.shared.ui.res.listen_loading
import com.mahyay.shared.ui.res.listen_moshaf
import com.mahyay.shared.ui.res.listen_next
import com.mahyay.shared.ui.res.listen_pause
import com.mahyay.shared.ui.res.listen_play
import com.mahyay.shared.ui.res.listen_prev
import com.mahyay.shared.ui.res.listen_retry
import com.mahyay.shared.ui.res.listen_search
import com.mahyay.shared.ui.res.listen_sleep
import com.mahyay.shared.ui.res.listen_sleep_minutes
import com.mahyay.shared.ui.res.listen_sleep_off
import com.mahyay.shared.ui.res.listen_source
import com.mahyay.shared.ui.res.listen_title
import com.mahyay.shared.ui.res.surah_names
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringArrayResource

private const val PREF_RECITERS = "listen.reciters"

/** أرقام القرّاء المفضّلين، على الجهاز وحده (لا تدخل المزامنة: نص سياسة الخصوصية لا يذكرها). */
private const val PREF_FAV_RECITERS = "listen.favourites"

private fun decodeReciters(raw: String?): Set<Int> = raw.orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()

enum class AfterEnd { STOP, NEXT, REPEAT }

/** قائمة القرّاء تبقى في الذاكرة طوال الجلسة، فلا تُطلب مع كل فتح للشاشة. */
private object ReciterCache {
    var reciters: List<Reciter>? = null
}

/** يحسب السورة التالية أو السابقة ضمن ما يتيحه المصحف الصوتي. */
internal fun neighbour(moshaf: Moshaf, surah: Int, step: Int): Int? {
    val i = moshaf.surahs.indexOf(surah)
    if (i < 0) return null
    return moshaf.surahs.getOrNull(i + step)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListenScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var reciters by remember { mutableStateOf(ReciterCache.reciters) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var reciterId by rememberSaveable { mutableStateOf<Int?>(null) }
    var moshafId by rememberSaveable { mutableStateOf<Int?>(null) }
    var current by rememberSaveable { mutableStateOf<Int?>(null) }
    var afterEnd by rememberSaveable { mutableStateOf(AfterEnd.NEXT) }
    var sleepMinutes by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var favourites by remember { mutableStateOf(decodeReciters(platform.readPref(PREF_FAV_RECITERS))) }
    fun toggleFavourite(id: Int) {
        favourites = if (id in favourites) favourites - id else favourites + id
        platform.writePref(PREF_FAV_RECITERS, favourites.joinToString(","))
    }
    val names = stringArrayResource(Res.array.surah_names)
    val audio = platform.quranAudio
    val state by audio.state.collectAsState()

    LaunchedEffect(attempt) {
        if (reciters != null) return@LaunchedEffect
        failed = false
        try {
            val raw = platform.fetchText(Mp3Quran.RECITERS_URL)
            val list = Mp3Quran.parseReciters(raw)
            // القائمة تُحفظ ليُفتح القارئ والسور المنزّلة بلا إنترنت.
            if (audio.offline != null && list.isNotEmpty()) platform.writePref(PREF_RECITERS, raw)
            ReciterCache.reciters = list
            reciters = list
        } catch (e: Exception) {
            reciters = platform.readPref(PREF_RECITERS)?.takeIf { it.isNotBlank() }?.let { runCatching { Mp3Quran.parseReciters(it) }.getOrNull() }
            failed = reciters == null
        }
    }

    val reciter = reciters?.firstOrNull { it.id == reciterId }
    val moshaf = reciter?.moshafs?.firstOrNull { it.id == moshafId } ?: reciter?.moshafs?.firstOrNull()

    fun surahName(n: Int) = names.getOrElse(n - 1) { n.toString() }
    fun playSurah(n: Int) {
        val m = moshaf ?: return
        val r = reciter ?: return
        current = n
        audio.play(m.audioUrl(n), surahName(n), r.name)
    }

    // ما بعد انتهاء السورة.
    LaunchedEffect(state.endedCount) {
        if (state.endedCount == 0) return@LaunchedEffect
        val m = moshaf ?: return@LaunchedEffect
        val n = current ?: return@LaunchedEffect
        when (afterEnd) {
            AfterEnd.STOP -> Unit
            AfterEnd.REPEAT -> playSurah(n)
            AfterEnd.NEXT -> neighbour(m, n, 1)?.let { playSurah(it) }
        }
    }

    // مؤقت النوم: يوقف التشغيل بعد المدة المختارة.
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes <= 0) return@LaunchedEffect
        delay(sleepMinutes * 60_000L)
        audio.pause()
        sleepMinutes = 0
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.listen_title)) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
        bottomBar = {
            if (current != null && reciter != null) {
                PlayerBar(
                    title = surahName(current!!),
                    artist = reciter.name,
                    state = state,
                    afterEnd = afterEnd,
                    onAfterEnd = { afterEnd = it },
                    sleepMinutes = sleepMinutes,
                    onSleep = { sleepMinutes = it },
                    onToggle = { if (state.playing) audio.pause() else if (state.url != null) audio.resume() else playSurah(current!!) },
                    onPrev = { moshaf?.let { m -> neighbour(m, current!!, -1)?.let { playSurah(it) } } },
                    onNext = { moshaf?.let { m -> neighbour(m, current!!, 1)?.let { playSurah(it) } } },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            val list = reciters
            when {
                list == null && failed -> Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.listen_error), color = MaterialTheme.colorScheme.error)
                    Button(onClick = { attempt++ }) { Text(stringResource(Res.string.listen_retry)) }
                }
                list == null -> Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.padding(end = 12.dp))
                    Text(stringResource(Res.string.listen_loading))
                }
                reciter == null -> {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(Res.string.listen_search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                    val q = query.trim()
                    val shown = if (q.isEmpty()) list else list.filter { it.name.contains(q) }
                    val (liked, rest) = shown.partition { it.id in favourites }
                    LazyColumn(Modifier.fillMaxSize()) {
                        fun section(title: org.jetbrains.compose.resources.StringResource, group: List<Reciter>) {
                            item(key = title.key) {
                                Text(
                                    stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() },
                                )
                            }
                            items(group, key = { it.id }) { r ->
                                ReciterRow(r, r.id in favourites, onLike = { toggleFavourite(r.id) }) { reciterId = r.id; moshafId = r.moshafs.first().id }
                            }
                        }
                        if (liked.isNotEmpty()) section(Res.string.adhkar_favorites, liked)
                        if (rest.isNotEmpty()) section(Res.string.listen_all_reciters, rest)
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(reciter.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        FavouriteStar(reciter.name, reciter.id in favourites) { toggleFavourite(reciter.id) }
                        TextButton(onClick = { audio.stop(); current = null; reciterId = null }) {
                            Text(stringResource(Res.string.listen_change_reciter))
                        }
                    }
                    if (reciter.moshafs.size > 1) {
                        Text(stringResource(Res.string.listen_moshaf), style = MaterialTheme.typography.labelLarge)
                        MoshafChips(reciter.moshafs, moshaf?.id) { moshafId = it }
                    }
                    Text(
                        stringResource(Res.string.listen_source),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    val surahs = moshaf?.surahs.orEmpty()
                    val offline = audio.offline
                    val saved by (offline?.saved ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyMap()) }).collectAsState()
                    LaunchedEffect(moshaf?.id) { moshaf?.let { m -> offline?.check(m.surahs.map { m.audioUrl(it) }) } }
                    if (offline != null) Text(
                        stringResource(Res.string.listen_offline_hint),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(surahs, key = { it }) { n ->
                            val selected = n == current
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                    .clickable(role = Role.Button) { scope.launch { playSurah(n) } }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                androidx.compose.material3.Surface(
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.padding(end = 12.dp),
                                ) {
                                    Text(
                                        arabicDigits(n),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                                Text(
                                    surahName(n),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (offline != null && moshaf != null) SaveButton(offline, moshaf.audioUrl(n), saved[moshaf.audioUrl(n)])
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReciterRow(r: Reciter, liked: Boolean, onLike: () -> Unit, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onOpen).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Res.drawable.ic_headphones, size = 36.dp)
        Text(r.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 12.dp))
        FavouriteStar(r.name, liked, onLike)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
}

/** نجمة ذهبية للمفضّل، ورمادية لغيره. */
@Composable
private fun FavouriteStar(name: String, liked: Boolean, onClick: () -> Unit) {
    val label = stringResource(if (liked) Res.string.adhkar_unfavorite else Res.string.adhkar_favorite)
    IconToggleButton(checked = liked, onCheckedChange = { onClick() }, modifier = Modifier.semantics { contentDescription = "$label: $name" }) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(if (liked) MaterialTheme.colorScheme.tertiary else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(Res.drawable.ic_star), null, tint = if (liked) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

/** تنزيل ← نسبة التقدّم ← محفوظة (واللمس بعدها يسأل عن الحذف بلمسة ثانية). */
@Composable
private fun SaveButton(offline: OfflineAudio, url: String, progress: Float?) {
    var confirm by remember(url, progress) { mutableStateOf(false) }
    TextButton(
        enabled = progress == null || progress >= 1f,
        onClick = { if (progress == null) offline.download(url) else if (confirm) offline.delete(url) else confirm = true },
    ) {
        Text(
            when {
                progress == null -> stringResource(Res.string.listen_download)
                progress < 1f -> stringResource(Res.string.listen_downloading, ar((progress * 100).toInt()))
                confirm -> stringResource(Res.string.listen_delete)
                else -> stringResource(Res.string.listen_saved)
            },
            color = if (confirm) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoshafChips(moshafs: List<Moshaf>, selected: Int?, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        moshafs.forEach { m ->
            FilterChip(selected = m.id == selected, onClick = { onSelect(m.id) }, label = { Text(m.name) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerBar(
    title: String,
    artist: String,
    state: AudioState,
    afterEnd: AfterEnd,
    onAfterEnd: (AfterEnd) -> Unit,
    sleepMinutes: Int,
    onSleep: (Int) -> Unit,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Card(Modifier.fillMaxWidth().padding(8.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (state.error) {
                Text(stringResource(Res.string.listen_audio_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            // بعض خوادم البث لا تعلن المدة، فتُعرض المدة والشريط المحدَّد فقط حين تكون معقولة.
            val knownDuration = state.durationMs >= 1000 && state.durationMs >= state.positionMs
            if (state.buffering) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else if (knownDuration) {
                LinearProgressIndicator(
                    progress = { (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.positionMs > 0 || knownDuration) {
                Text(
                    formatDuration(state.positionMs) + if (knownDuration) " / " + formatDuration(state.durationMs) else "",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                OutlinedIconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) { Icon(painterResource(Res.drawable.ic_skip_prev), stringResource(Res.string.listen_prev)) }
                FilledIconButton(onClick = onToggle, modifier = Modifier.size(56.dp)) {
                    Icon(painterResource(if (state.playing) Res.drawable.ic_pause else Res.drawable.ic_play), stringResource(if (state.playing) Res.string.listen_pause else Res.string.listen_play))
                }
                OutlinedIconButton(onClick = onNext, modifier = Modifier.size(48.dp)) { Icon(painterResource(Res.drawable.ic_skip_next), stringResource(Res.string.listen_next)) }
            }
            Text(stringResource(Res.string.listen_after_end), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AfterEnd.STOP to Res.string.listen_after_stop,
                    AfterEnd.NEXT to Res.string.listen_after_next,
                    AfterEnd.REPEAT to Res.string.listen_after_repeat,
                ).forEach { (mode, label) ->
                    FilterChip(selected = afterEnd == mode, onClick = { onAfterEnd(mode) }, label = { Text(stringResource(label)) })
                }
            }
            Text(stringResource(Res.string.listen_sleep), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 15, 30, 60).forEach { m ->
                    FilterChip(
                        selected = sleepMinutes == m,
                        onClick = { onSleep(m) },
                        label = {
                            Text(if (m == 0) stringResource(Res.string.listen_sleep_off) else stringResource(Res.string.listen_sleep_minutes, m))
                        },
                    )
                }
            }
        }
    }
}

internal fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    fun two(n: Long) = n.toString().padStart(2, '0')
    return if (h > 0) "$h:${two(m)}:${two(s)}" else "$m:${two(s)}"
}
