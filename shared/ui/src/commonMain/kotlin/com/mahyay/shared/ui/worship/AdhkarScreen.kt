package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.AdhkarCatalog
import com.mahyay.core.content.AdhkarEntry
import com.mahyay.core.domain.AdhkarCounter
import com.mahyay.core.domain.AdhkarDay
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.ic_star
import com.mahyay.shared.ui.res.ic_search
import com.mahyay.shared.ui.res.adhkar_unfavorite
import com.mahyay.shared.ui.res.adhkar_favorite
import com.mahyay.shared.ui.res.adhkar_search
import com.mahyay.shared.ui.res.adhkar_search_empty
import com.mahyay.shared.ui.res.adhkar_favorites_empty
import com.mahyay.shared.ui.res.adhkar_search_results
import com.mahyay.shared.ui.res.adhkar_favorites
import com.mahyay.shared.ui.res.adhkar_chapter_short
import com.mahyay.shared.ui.res.adhkar_all_chapters
import com.mahyay.shared.ui.res.adhkar_now_label
import com.mahyay.shared.ui.res.ic_beads
import com.mahyay.shared.ui.res.ic_mosque
import com.mahyay.shared.ui.res.ic_sun
import com.mahyay.shared.ui.res.adhkar_mark_done
import com.mahyay.shared.ui.res.adhkar_say_times
import com.mahyay.shared.ui.res.ic_moon
import com.mahyay.shared.ui.res.adhkar_card_body
import com.mahyay.shared.ui.res.adhkar_chapter_done
import com.mahyay.shared.ui.res.adhkar_count
import com.mahyay.shared.ui.res.adhkar_done
import com.mahyay.shared.ui.res.adhkar_loading
import com.mahyay.shared.ui.res.adhkar_note_hide
import com.mahyay.shared.ui.res.adhkar_note_show
import com.mahyay.shared.ui.res.adhkar_remind_toggle
import com.mahyay.shared.ui.res.adhkar_restart
import com.mahyay.shared.ui.res.adhkar_source_app
import com.mahyay.shared.ui.res.adhkar_takhrij
import com.mahyay.shared.ui.res.adhkar_narrator
import com.mahyay.shared.ui.res.adhkar_source_quran
import com.mahyay.shared.ui.res.adhkar_tap_hint
import com.mahyay.shared.ui.res.adhkar_title
import com.mahyay.shared.ui.res.amiri_quran
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font
import kotlin.time.Clock
import kotlin.time.Instant

private const val PREF_ADHKAR_DAY = "adhkar.day"
private const val PREF_ADHKAR_CHAPTER = "adhkar.chapter"

/** الفهرس محمَّل مرة واحدة في الجلسة: ما نشره المدير من لوحة الويب إن كان صالحاً، وإلا المضمّن. */
internal object AdhkarData {
    var catalog: AdhkarCatalog? = null

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(platform: MahyayPlatform): AdhkarCatalog = catalog
        ?: (AdhkarCatalog.forDisplayOrNull(platform.readPref(PREF_REMOTE_ADHKAR))
            ?: AdhkarCatalog.forDisplay(Res.readBytes("files/adhkar/adhkar.json").decodeToString())).also { catalog = it }
}

/** «تاريخ|معرّف=عدد,…»: المعرّفات حروف وأرقام فقط، فلا حاجة إلى JSON. */
internal object AdhkarDayCodec {
    fun encode(day: AdhkarDay): String =
        day.date.toString() + "|" + day.counts.entries.joinToString(",") { "${it.key}=${it.value}" }

    fun decode(raw: String?): AdhkarDay? = runCatching {
        val (date, counts) = raw!!.split("|", limit = 2)
        AdhkarDay(
            LocalDate.parse(date),
            counts.split(",").filter { it.isNotBlank() }.associate { kv ->
                val (k, v) = kv.split("=", limit = 2)
                k to v.toInt()
            },
        )
    }.getOrNull()
}

private fun isQuran(entry: AdhkarEntry) = entry.text.sourceId == "tanzil"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarScreen(
    platform: MahyayPlatform,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** باب يفتحه إشعار؛ [onSectionOpened] بعد فتحه حتى لا يعود إليه بعد الرجوع منه. */
    openSection: com.mahyay.core.content.AdhkarSection? = null,
    onSectionOpened: () -> Unit = {},
) {
    var catalog by remember { mutableStateOf(AdhkarData.catalog) }
    LaunchedEffect(Unit) { if (catalog == null) catalog = AdhkarData.load(platform) }
    val zone = platform.displayZone()
    var day by remember { mutableStateOf(AdhkarDayCodec.decode(platform.readPref(PREF_ADHKAR_DAY))) }
    // null = شبكة الأبواب. يُفتح الباب المختار، والرجوع منه يعيد إلى الشبكة.
    var chapter by rememberSaveable { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(openSection, catalog) {
        val loaded = catalog
        if (openSection != null && loaded != null) {
            val id = loaded.sections[openSection]?.firstOrNull()
            loaded.chapters.firstOrNull { it.id == id }?.let { chapter = it.number; listState.scrollToItem(0) }
            onSectionOpened()
        }
    }
    val scope = rememberCoroutineScope()
    val font = FontFamily(Font(Res.font.amiri_quran))
    var favs by remember { mutableStateOf(platform.readPref(PREF_ADHKAR_FAVS).orEmpty().split(',').filter { it.isNotBlank() }.toSet()) }
    fun toggleFav(id: String) {
        favs = if (id in favs) favs - id else favs + id
        platform.writePref(PREF_ADHKAR_FAVS, favs.joinToString(","))
    }
    var query by rememberSaveable { mutableStateOf("") }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when (chapter) {
                            CHAPTER_FAVS -> stringResource(Res.string.adhkar_favorites)
                            CHAPTER_SEARCH -> stringResource(Res.string.adhkar_search_results, query.trim())
                            else -> catalog?.chapters?.firstOrNull { it.number == chapter }?.title ?: stringResource(Res.string.adhkar_title)
                        },
                    )
                },
                navigationIcon = {
                    when {
                        chapter != null -> BackPill(onClick = { chapter = null })
                        onBack != null -> BackPill(onClick = onBack)
                    }
                },
            )
        },
    ) { padding ->
        val loaded = catalog
        if (loaded == null) {
            Text(stringResource(Res.string.adhkar_loading), modifier = Modifier.padding(padding).padding(16.dp))
            return@Scaffold
        }
        val counter = remember(loaded) { AdhkarCounter(loaded.entries) }
        val entries = when (chapter) {
            CHAPTER_FAVS -> loaded.entries.filter { it.id in favs }
            CHAPTER_SEARCH -> {
                val q = com.mahyay.core.content.QuranSearch.normalize(query).trim()
                if (q.isEmpty()) emptyList() else loaded.entries.filter { e ->
                    com.mahyay.core.content.QuranSearch.normalize(listOfNotNull(e.title, e.text.text, e.note, e.takhrij).joinToString(" ")).contains(q)
                }
            }
            else -> loaded.entries.filter { it.chapterNumber == chapter }
        }

        fun now(): Instant = Clock.System.now()
        fun save(next: AdhkarDay) {
            day = next
            platform.writePref(PREF_ADHKAR_DAY, AdhkarDayCodec.encode(next))
        }

        Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
            val current = chapter
            if (current == null) {
                ChapterGrid(
                    platform, loaded, counter, day, zone,
                    favCount = loaded.entries.count { it.id in favs },
                    query = query,
                    onQuery = { query = it },
                    onSearch = { if (query.isNotBlank()) { chapter = CHAPTER_SEARCH; scope.launch { listState.scrollToItem(0) } } },
                    onOpenFavs = { chapter = CHAPTER_FAVS; scope.launch { listState.scrollToItem(0) } },
                ) { n ->
                    chapter = n
                    platform.writePref(PREF_ADHKAR_CHAPTER, n.toString())
                    scope.launch { listState.scrollToItem(0) }
                }
                return@Column
            }
            val done = entries.count { counter.count(day, it.id, now(), zone) >= it.repetitions }
            Row(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.adhkar_chapter_done, done, entries.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    var next = counter.current(day, now(), zone)
                    entries.forEach { next = counter.reset(next, it.id, now(), zone) }
                    save(next)
                }) { Text(stringResource(Res.string.adhkar_restart)) }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            ) {
                if (entries.isEmpty()) item {
                    Text(
                        stringResource(if (current == CHAPTER_FAVS) Res.string.adhkar_favorites_empty else Res.string.adhkar_search_empty),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                item {
                    Text(
                        stringResource(Res.string.adhkar_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(entries, key = { it.id }) { entry ->
                    val count = counter.count(day, entry.id, now(), zone)
                    AdhkarCard(entry, count, font, favorite = entry.id in favs, onFavorite = { toggleFav(entry.id) }) {
                        // ما يُكرَّر أكثر من ٣ مرات لا يُعدّ لمسة لمسة: يقوله المستخدم ثم يعلن إتمامه بلمسة واحدة.
                        var next = counter.increment(day, entry.id, now(), zone)
                        if (entry.repetitions > LARGE_REPEAT) repeat(entry.repetitions - count - 1) { next = counter.increment(next, entry.id, now(), zone) }
                        save(next)
                        // مثل 1.3.1: أول لمسة تسجّل الذكر في الحساب وتمنح نقاطه مرة في اليوم.
                        if (count == 0 && platform.account.user.value != null) {
                            val chapterId = loaded.chapters.firstOrNull { it.number == entry.chapterNumber }?.id ?: "general"
                            val completionId = legacyAdhkarCompletionId(platform, chapterId, entry.id)
                            val date = khatmaDate(platform)
                            scope.launch { platform.account.recordAdhkar(date, completionId, platform.hijriKeyOf(date)) }
                        }
                    }
                }
                item {
                    Text(
                        stringResource(Res.string.adhkar_source_app) + " — " + stringResource(Res.string.adhkar_source_quran),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

/** فوق هذا العدد يُعلن الإتمام بلمسة واحدة بدل العدّ. */
private const val LARGE_REPEAT = 3
private const val CHAPTER_FAVS = -1
private const val CHAPTER_SEARCH = -2
internal const val PREF_ADHKAR_FAVS = "adhkar.favorites"

/** أبواب الأذكار صناديق في عمودين: الأيقونة، والعنوان، وما أُنجز اليوم. */
@Composable
private fun ChapterGrid(
    platform: MahyayPlatform,
    catalog: AdhkarCatalog,
    counter: AdhkarCounter,
    day: AdhkarDay?,
    zone: kotlinx.datetime.TimeZone,
    favCount: Int,
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenFavs: () -> Unit,
    onOpen: (Int) -> Unit,
) {
    val now = Clock.System.now()
    val suggested = defaultChapter(platform)
    Column(
        Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        fun progress(n: Int): Pair<Int, Int> {
            val entries = catalog.entries.filter { it.chapterNumber == n }
            return entries.count { counter.count(day, it.id, now, zone) >= it.repetitions } to entries.size
        }
        androidx.compose.material3.OutlinedTextField(
            query, onQuery, singleLine = true,
            label = { Text(stringResource(Res.string.adhkar_search)) },
            trailingIcon = {
                androidx.compose.material3.IconButton(onClick = onSearch, enabled = query.isNotBlank()) {
                    Icon(painterResource(Res.drawable.ic_search), stringResource(Res.string.adhkar_search))
                }
            },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onSearch() }),
            modifier = Modifier.fillMaxWidth(),
        )
        if (favCount > 0) {
            Card(onClick = onOpenFavs, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(Res.drawable.ic_star), null, tint = MahyayGoldLight, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.size(12.dp))
                    Text(stringResource(Res.string.adhkar_favorites), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(ar(favCount), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        // «الوقت المناسب الآن»: الباب المقترح بحسب الوقت، بحلقة تقدّم.
        catalog.chapters.firstOrNull { it.number == suggested }?.let { c ->
            val (done, total) = progress(c.number)
            androidx.compose.material3.Surface(
                onClick = { onOpen(c.number) },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(TileTone.NIGHT.top, TileTone.GREEN.bottom)))
                        .starPattern(androidx.compose.ui.graphics.Color.White, cell = 36.dp, alpha = 0.08f).padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(Res.string.adhkar_now_label), color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelLarge)
                        Text(c.title, color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text(stringResource(Res.string.adhkar_chapter_done, done, total), color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                    }
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
                        androidx.compose.material3.CircularProgressIndicator(
                            progress = { if (total == 0) 0f else done.toFloat() / total },
                            modifier = Modifier.fillMaxSize(),
                            color = MahyayGoldLight,
                            trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f),
                            strokeWidth = 7.dp,
                        )
                        Text(
                            ar(if (total == 0) 0 else done * 100 / total) + "٪",
                            color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Text(stringResource(Res.string.adhkar_all_chapters), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
        catalog.chapters.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { c ->
                    val (done, total) = progress(c.number)
                    val complete = total > 0 && done == total
                    Card(
                        onClick = { onOpen(c.number) },
                        modifier = Modifier.weight(1f).heightIn(min = 128.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val tone = chapterTone(c.id)
                            androidx.compose.foundation.layout.Box(
                                Modifier.size(48.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(15.dp))
                                    .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(calm(tone.top), calm(tone.bottom)))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(painterResource(chapterIcon(c.id)), null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(24.dp))
                            }
                            Text(shortTitle(c.title), style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            Text(
                                if (complete) stringResource(Res.string.adhkar_done) else stringResource(Res.string.adhkar_chapter_short, done, total),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
            if (!platform.isWeb) {
                var remind by remember { mutableStateOf(platform.readPref(PREF_ADHKAR_REMIND) == "1") }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.adhkar_remind_toggle), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = remind, onCheckedChange = {
                        remind = it
                        platform.writePref(PREF_ADHKAR_REMIND, if (it) "1" else "0")
                        platform.settingsChanged("adhkar-reminders")
                    })
                }
            }
        Text(
            stringResource(Res.string.adhkar_source_app) + " — " + stringResource(Res.string.adhkar_source_quran),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** «أذكار الصباح» ← «الصباح» في الصناديق الصغيرة؛ العنوان الكامل يبقى في رأس الباب. */
private fun shortTitle(title: String): String = title.removePrefix("أذكار ").removePrefix("الأذكار ").trim()

private fun chapterTone(id: String) = when (id) {
    "morning" -> TileTone.GOLD
    "evening", "sleep" -> TileTone.NIGHT
    "afterPrayer" -> TileTone.GREEN
    else -> TileTone.TEAL
}

private fun chapterIcon(id: String) = when (id) {
    "morning", "wakeUp" -> Res.drawable.ic_sun
    "evening", "sleep" -> Res.drawable.ic_moon
    "afterPrayer" -> Res.drawable.ic_mosque
    else -> Res.drawable.ic_beads
}

private fun defaultChapter(platform: MahyayPlatform): Int {
    val hour = Clock.System.now().toLocalDateTime(platform.displayZone()).hour
    return if (hour in 3..11) 1 else 2
}

@Composable
private fun AdhkarCard(entry: AdhkarEntry, count: Int, quranFont: FontFamily, favorite: Boolean, onFavorite: () -> Unit, onTap: () -> Unit) {
    val complete = count >= entry.repetitions
    var showNote by remember(entry.id) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(enabled = !complete && entry.repetitions <= LARGE_REPEAT, role = Role.Button, onClick = onTap),
        colors = if (complete) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entry.title?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
            Text(
                entry.text.text,
                style = if (isQuran(entry)) {
                    TextStyle(fontFamily = quranFont, fontSize = 22.sp, lineHeight = 42.sp)
                } else {
                    MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 34.sp)
                },
            )
            // التخريج ظاهر دائماً: الكتاب والرقم، ثم الراوي والحكم.
            entry.takhrij?.let { t ->
                Text(
                    buildString {
                        append(stringResource(Res.string.adhkar_takhrij, t))
                        entry.narrator?.let { append(" — "); append(stringResource(Res.string.adhkar_narrator, it)) }
                        entry.grade?.let { append(" — "); append(it) }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        complete -> stringResource(Res.string.adhkar_done)
                        entry.repetitions > LARGE_REPEAT -> stringResource(Res.string.adhkar_say_times, ar(entry.repetitions))
                        else -> stringResource(Res.string.adhkar_count, count, entry.repetitions)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (!complete && entry.repetitions > LARGE_REPEAT) {
                    androidx.compose.material3.FilledTonalButton(onClick = onTap) { Text(stringResource(Res.string.adhkar_mark_done)) }
                }
                androidx.compose.material3.IconButton(onClick = onFavorite) {
                    Icon(
                        painterResource(Res.drawable.ic_star),
                        stringResource(if (favorite) Res.string.adhkar_unfavorite else Res.string.adhkar_favorite),
                        tint = if (favorite) MahyayGoldLight else MaterialTheme.colorScheme.outline,
                    )
                }
                if (entry.note != null) {
                    TextButton(onClick = { showNote = !showNote }) {
                        Text(stringResource(if (showNote) Res.string.adhkar_note_hide else Res.string.adhkar_note_show))
                    }
                }
            }
            if (showNote && entry.note != null) {
                Text(entry.note!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** بطاقة الرئيسية: الصباح قبل الظهر والمساء بعده، مع التقدّم. */
@Composable
internal fun AdhkarTodayCard(platform: MahyayPlatform, now: Instant, onOpen: () -> Unit) {
    var catalog by remember { mutableStateOf(AdhkarData.catalog) }
    LaunchedEffect(Unit) { if (catalog == null) catalog = runCatching { AdhkarData.load(platform) }.getOrNull() }
    SectionCard(onClick = onOpen) {
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconTile(Res.drawable.ic_moon, gold = true)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.adhkar_title), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val loaded = catalog
                if (loaded != null) {
                    val chapterNumber = defaultChapter(platform)
                    val chapter = loaded.chapters.firstOrNull { it.number == chapterNumber } ?: loaded.chapters.first()
                    val entries = loaded.entries.filter { it.chapterNumber == chapterNumber }
                    val counter = remember(loaded) { AdhkarCounter(loaded.entries) }
                    val day = AdhkarDayCodec.decode(platform.readPref(PREF_ADHKAR_DAY))
                    val zone = platform.displayZone()
                    val done = entries.count { counter.count(day, it.id, now, zone) >= it.repetitions }
                    Text(
                        stringResource(Res.string.adhkar_card_body, chapter.title, done, entries.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** يقرؤه مجدول التذكير في أندرويد (AdhkarReminders.PREF_ENABLED). */
internal const val PREF_ADHKAR_REMIND = "adhkar.remind"

/**
 * معرّف الإتمام في dailyAzkar كما في 1.3.1: «الفئة_المعرّف»، وأذكار ما بعد الصلاة «afterPrayer_الصلاة_المعرّف»
 * بآخر صلاة دخل وقتها اليوم (الفجر إن لم يدخل شيء).
 */
internal fun legacyAdhkarCompletionId(platform: MahyayPlatform, chapterId: String, entryId: String): String {
    if (chapterId != "afterPrayer") return "${chapterId}_$entryId"
    val now = Clock.System.now()
    val times = platform.dayTimes(khatmaDate(platform))
    val prayer = times?.let { t -> com.mahyay.core.model.Prayer.adhanPrayers.lastOrNull { t[it] <= now } } ?: com.mahyay.core.model.Prayer.FAJR
    return "afterPrayer_${prayer.name.lowercase()}_$entryId"
}
