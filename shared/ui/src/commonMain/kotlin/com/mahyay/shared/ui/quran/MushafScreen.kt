package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.AyahMarks
import com.mahyay.core.content.MushafMarks
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.QuranText
import com.mahyay.shared.ui.res.surah_info_title
import com.mahyay.shared.ui.res.mushaf_reader_hint
import com.mahyay.shared.ui.res.Res
import org.jetbrains.compose.resources.painterResource
import com.mahyay.shared.ui.res.ic_cross
import com.mahyay.shared.ui.res.ayah_bar_close
import com.mahyay.shared.ui.res.ayah_bar_unmark
import com.mahyay.shared.ui.res.ayah_bar_mark
import com.mahyay.shared.ui.res.ayah_bar_tafsir
import com.mahyay.shared.ui.res.ayah_bar_ref
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.digital_khatt_v1
import com.mahyay.shared.ui.res.mushaf_edition
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.ayah_listen
import com.mahyay.shared.ui.res.ic_play
import com.mahyay.shared.ui.res.ayah_listen_short
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.mahyay.shared.ui.res.close
import com.mahyay.shared.ui.res.mushaf_licenses
import com.mahyay.shared.ui.res.mushaf_index
import com.mahyay.shared.ui.res.mushaf_loading
import com.mahyay.shared.ui.res.mushaf_notice_title
import com.mahyay.shared.ui.res.mushaf_page_word
import com.mahyay.shared.ui.res.mushaf_juz_word
import com.mahyay.shared.ui.res.mushaf_bookmark_set
import com.mahyay.shared.ui.res.mushaf_bookmark_remove
import com.mahyay.shared.ui.res.mushaf_bookmark_here
import com.mahyay.shared.ui.res.mushaf_read_today
import com.mahyay.shared.ui.res.mushaf_prev_page
import com.mahyay.shared.ui.res.mushaf_next_page
import com.mahyay.shared.ui.res.mushaf_source
import com.mahyay.shared.ui.res.mushaf_title
import com.mahyay.shared.ui.res.surah_names
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringArrayResource

internal const val PREF_MUSHAF_DIRECT = "mushaf.direct"

private const val PREF_SIZE = "mushaf.size"

internal const val PREF_MARKS = "mushaf.marks"

private const val PREF_TAFSIR_OPENS = "mushaf.tafsirOpens"

/** يبقى التلميح ظاهراً حتى يفتح المستخدم التفسير هذا العدد من المرات. */
private const val HINT_UNTIL = 3

internal val SIZES = listOf(20, 24, 28, 34)

/** رقم الآية بالأرقام العربية بين قوسين مزخرفين (للعرض فقط، خارج نص الآية). */
internal fun ayahMarker(n: Int): String {
    val digits = n.toString().map { '٠' + (it - '0') }.joinToString("")
    return " \uFD3F$digits\uFD3E "
}

@OptIn(ExperimentalResourceApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MushafScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val text = QuranData.text.loaded()
    val madani = QuranData.madani.loaded()
    val allMarks = QuranData.marks.loaded()
    var edition by remember { mutableStateOf(loadEdition(platform)) }
    val shamarly = if (edition == MushafEdition.SHAMARLY) QuranData.shamarly.loaded() else null
    // null حتى تُحمَّل أسطر الشمرلي.
    val book: MushafBook? = remember(edition, shamarly) { if (edition == MushafEdition.SHAMARLY) shamarly?.let { MushafBook.Shamarly(it) } else MushafBook.Madani }
    val signs = remember(edition, allMarks) { if (edition == MushafEdition.SHAMARLY) allMarks?.shamarly() else allMarks }
    var showEditions by remember { mutableStateOf(false) }
    val dkFont = FontFamily(Font(Res.font.digital_khatt_v1))
    val saved = remember { platform.readPref(PREF_LAST_PAGE)?.toIntOrNull()?.coerceIn(1, 604) ?: 1 }
    // فتح مباشر من فهرس تبويب القرآن: يذهب إلى الصفحة المطلوبة بلا عرض الفهرس.
    val direct = remember { (platform.readPref(PREF_MUSHAF_DIRECT) == "1").also { if (it) platform.writePref(PREF_MUSHAF_DIRECT, "") } }
    var showIndex by rememberSaveable { mutableStateOf(saved == 1 && !direct) }
    var sizeIndex by rememberSaveable { mutableIntStateOf(platform.readPref(PREF_SIZE)?.toIntOrNull()?.coerceIn(0, 3) ?: 1) }
    var showNotice by remember { mutableStateOf(false) }
    var tapped by remember { mutableStateOf<AyahRef?>(null) }
    // لمسة الآية تظللها وتُظهر شريط أفعالها (التفسير، العلامة)، ولا تفتح شيئاً مباشرة.
    var selected by remember { mutableStateOf<AyahRef?>(null) }
    val playing by AyahPlayer.now.collectAsState()
    // المصحف يتبع التلاوة حتى يقلّب القارئ بيده، ويعود إليها بلمس اسم الآية في الشريط.
    var follow by remember { mutableStateOf(true) }
    var infoSurah by remember { mutableStateOf<Int?>(null) }
    var tafsirOpens by remember { mutableIntStateOf(platform.readPref(PREF_TAFSIR_OPENS)?.toIntOrNull() ?: 0) }
    fun openTafsir(ref: AyahRef) {
        tapped = ref
        if (tafsirOpens < HINT_UNTIL) {
            tafsirOpens += 1
            platform.writePref(PREF_TAFSIR_OPENS, tafsirOpens.toString())
        }
    }
    var marks by remember { mutableStateOf(AyahMarks.decode(platform.readPref(PREF_MARKS))) }
    fun saveMarks(next: Map<AyahRef, String>) {
        marks = next
        platform.writePref(PREF_MARKS, AyahMarks.encode(next))
    }
    val pager = rememberPagerState(initialPage = saved - 1) { book?.count ?: QuranIndex.pageCount }
    val exactPage = remember { ExactPage(platform, PREF_SHAMARLY_PAGE) }
    val exactBookmark = remember { ExactPage(platform, PREF_SHAMARLY_BOOKMARK) }
    // صفحة المدينة التي ننتقل إليها حين تجهز الطبعة؛ وحتى ذلك لا يُحفظ موضع.
    var target by remember {
        mutableStateOf(platform.readPref(PREF_TARGET)?.takeIf { it.isNotEmpty() }?.also { platform.writePref(PREF_TARGET, "") }
            ?.split(':')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 2 }?.let { AyahRef(it[0], it[1]) }.takeIf { edition == MushafEdition.SHAMARLY })
    }
    var pending by remember { mutableStateOf(if (edition == MushafEdition.SHAMARLY) saved else null) }
    // أين وصلنا بعد تبديل الطبعة، ومن أي صفحة مدينة: التبديل ذهاباً وإياباً بلا تقليب يعيد الصفحة نفسها.
    var landed by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(book, pending) {
        val b = book ?: return@LaunchedEffect
        val to = pending ?: return@LaunchedEffect
        val page = (target?.let(b::pageOf) ?: if (b is MushafBook.Shamarly) exactPage.read(to, b) else b.fromMadani(to)) - 1
        // لا scrollToPage: تنتظر رسم الصفحات، وهي لا تُرسم حتى نصل.
        pager.requestScrollToPage(page)
        landed = page to to
        target = null
        pending = null
    }
    val ready = book != null && pending == null
    LaunchedEffect(pager) {
        pager.interactionSource.interactions.collect { if (it is androidx.compose.foundation.interaction.DragInteraction.Start) follow = false }
    }
    LaunchedEffect(playing?.ref, follow, ready) {
        if (!ready) return@LaunchedEffect
        val target = playing?.ref?.let { book!!.pageOf(it) - 1 } ?: return@LaunchedEffect
        if (follow && !showIndex && target != pager.currentPage) pager.animateScrollToPage(target)
    }
    var bookmark by remember { mutableStateOf(platform.readPref(PREF_BOOKMARK_PAGE)?.toIntOrNull()?.takeIf { it in 1..604 }) }
    /** [page] بصفحات الطبعة المعروضة. */
    fun setBookmark(page: Int?) {
        val b = book ?: return
        bookmark = page?.let { b.toMadani(it) }
        platform.writePref(PREF_BOOKMARK_PAGE, bookmark?.toString() ?: "")
        exactBookmark.write(bookmark, page.takeIf { b is MushafBook.Shamarly })
    }
    val bookmarkHere = remember(bookmark, book) { bookmark?.let { m -> book?.let { b -> if (b is MushafBook.Shamarly) exactBookmark.read(m, b) else m } } }
    val scope = rememberCoroutineScope()
    val names = stringArrayResource(Res.array.surah_names)
    val quranFont = FontFamily(Font(Res.font.amiri_quran))

    LaunchedEffect(pager, book, ready) {
        val b = book
        if (!ready || b == null) return@LaunchedEffect
        snapshotFlow { pager.currentPage }.collect {
            val page = (it + 1).coerceAtMost(b.count)
            platform.writePref(PREF_LAST_PAGE, b.toMadani(page).toString())
            if (b is MushafBook.Shamarly) exactPage.write(b.toMadani(page), page)
        }
    }

    // الصفحة التي تبقى مفتوحة نصف دقيقة تُحسب مقروءة: في سجل اليوم وورد الخطة وهدف القراءة والحساب.
    var readToday by remember { mutableIntStateOf(quranPagesToday(platform, khatmaDate(platform)).size) }
    val reading = !showIndex && text != null && ready
    LaunchedEffect(pager.settledPage, reading, book) {
        if (!reading) return@LaunchedEffect
        val done = book!!.completes(pager.settledPage + 1)
        delay(READ_PAGE_MS)
        // التسجيل لا يُقطع إن قلّب القارئ الصفحة أثناءه.
        scope.launch { done.forEach { readToday = recordMushafPage(platform, khatmaDate(platform), it) } }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (showIndex) stringResource(Res.string.mushaf_title)
                        else stringResource(Res.string.mushaf_page_word) + " " + arabicDigits(book?.label(pager.currentPage + 1) ?: (pager.currentPage + 1)),
                        style = if (showIndex) androidx.compose.material3.LocalTextStyle.current else MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    TextButton(onClick = { if (showIndex) onBack() else showIndex = true }) {
                        Text(stringResource(if (showIndex) Res.string.back else Res.string.mushaf_index))
                    }
                },
                actions = {
                    if (!showIndex) {
                        val here = pager.currentPage + 1
                        TextButton(onClick = { setBookmark(if (bookmarkHere == here) null else here) }) {
                            Text(stringResource(if (bookmarkHere == here) Res.string.mushaf_bookmark_remove else Res.string.mushaf_bookmark_set))
                        }
                        TextButton(onClick = { showEditions = true }) { Text(stringResource(Res.string.mushaf_edition)) }
                    }
                },
            )
        },
    ) { padding ->
        val loaded = text
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                loaded == null || book == null || !ready -> Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.padding(end = 12.dp))
                    Text(stringResource(Res.string.mushaf_loading))
                }
                showIndex -> MushafIndex(
                    names = names,
                    resumePage = pager.currentPage + 1,
                    bookmark = bookmarkHere,
                    book = book,
                    sizeIndex = sizeIndex,
                    onSize = { sizeIndex = it; platform.writePref(PREF_SIZE, it.toString()) },
                    onOpen = { page -> scope.launch { pager.scrollToPage(page - 1) }; showIndex = false },
                    onNotice = { showNotice = true },
                    marks = marks,
                    onInfo = { infoSurah = it },
                )
                else -> Column(Modifier.fillMaxSize()) {
                  val focus = remember { androidx.compose.ui.focus.FocusRequester() }
                  LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                  fun go(delta: Int) = scope.launch { pager.animateScrollToPage((pager.currentPage + delta).coerceIn(0, book.count - 1)) }
                  // لوحة المفاتيح (الويب): السهم الأيسر للصفحة التالية والأيمن للسابقة، كاتجاه تقليب المصحف.
                  Box(
                      Modifier.weight(1f).fillMaxWidth().focusRequester(focus).focusable().onPreviewKeyEvent { e ->
                          if (e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@onPreviewKeyEvent false
                          when (e.key) {
                              androidx.compose.ui.input.key.Key.DirectionLeft, androidx.compose.ui.input.key.Key.PageDown -> { go(1); true }
                              androidx.compose.ui.input.key.Key.DirectionRight, androidx.compose.ui.input.key.Key.PageUp -> { go(-1); true }
                              else -> false
                          }
                      },
                  ) {
                  val paper = MaterialTheme.colorScheme.background
                  HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { index ->
                    Box(Modifier.fillMaxSize().pageTurn(pager, index, paper)) {
                    val layout = if (edition == MushafEdition.SHAMARLY) shamarly else madani
                    if (edition != MushafEdition.FLOW && layout != null) {
                        MadaniPage(
                            layout, loaded, signs ?: MushafMarks.NONE, index + 1, book.label(index + 1), names, dkFont, quranFont, marks.keys, onSurah = { infoSurah = it },
                            selected = playing?.ref ?: selected,
                            bookmarked = bookmarkHere == index + 1,
                            onToggleBookmark = { setBookmark(if (bookmarkHere == index + 1) null else index + 1) },
                        ) { selected = if (selected == it) null else it }
                    } else {
                        MushafPage(loaded, signs ?: MushafMarks.NONE, index + 1, names, quranFont, SIZES[sizeIndex], marks.keys, showHint = tafsirOpens < HINT_UNTIL, onSurah = { infoSurah = it }, selected = playing?.ref ?: selected) { selected = if (selected == it) null else it }
                    }
                    }
                }
                  }
                  LaunchedEffect(pager.currentPage) { selected = null }
                  val sel = selected
                  if (playing != null) AyahPlayerPanel(platform, names, onLocate = { follow = true })
                  if (sel != null) {
                      AyahBar(
                          label = stringResource(Res.string.ayah_bar_ref, names.getOrElse(sel.surah - 1) { "" }, arabicDigits(sel.ayah)),
                          marked = sel in marks,
                          onListen = { follow = true; selected = null; startAyah(platform, sel, names) },
                          onTafsir = { openTafsir(sel) },
                          onMark = { saveMarks(if (sel in marks) marks - sel else marks + (sel to "")) },
                          onClose = { selected = null },
                      )
                  } else if (playing == null) {
                  PageNav(
                      page = pager.currentPage + 1,
                      last = book.count,
                      bookmarked = bookmarkHere == pager.currentPage + 1,
                      readToday = readToday,
                      onPrev = { go(-1) },
                      onNext = { go(1) },
                  )
                  }
                }
            }
        }
    }

    tapped?.let { ref ->
        TafsirDialog(
            ref = ref,
            names = names,
            font = quranFont,
            note = marks[ref],
            onMark = { note -> saveMarks(if (note == null) marks - ref else marks + (ref to note)) },
            onClose = { tapped = null },
        )
    }

    infoSurah?.let { s ->
        SurahInfoDialog(
            surah = s,
            names = names,
            onSurah = { infoSurah = it },
            onOpen = {
                infoSurah = null
                book?.let { b -> scope.launch { pager.scrollToPage(b.pageOf(AyahRef(s, 1)) - 1) } }
                showIndex = false
            },
            onClose = { infoSurah = null },
        )
    }

    if (showEditions) EditionDialog(
        edition = edition,
        font = dkFont,
        onPick = { next ->
            if (next != edition) {
                pending = landed?.takeIf { it.first == pager.currentPage }?.second ?: book?.toMadani(pager.currentPage + 1) ?: saved
                if (next == MushafEdition.SHAMARLY && edition != next) exactPage.write(null, null)
                edition = next
                saveEdition(platform, next)
            }
        },
        onClose = { showEditions = false },
    )

    if (showNotice) {
        val notice = text?.notice.orEmpty()
        AlertDialog(
            onDismissRequest = { showNotice = false },
            confirmButton = { TextButton(onClick = { showNotice = false }) { Text(stringResource(Res.string.close)) } },
            title = { Text(stringResource(Res.string.mushaf_notice_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(Res.string.mushaf_source), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(Res.string.mushaf_licenses), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                    // إشعار Tanzil يُعرض كما هو، بالإنجليزية كما ورد.
                    Text(notice, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            },
        )
    }
}

@Composable
private fun MushafPage(
    text: QuranText,
    signs: MushafMarks,
    page: Int,
    names: List<String>,
    font: FontFamily,
    size: Int,
    marked: Set<AyahRef>,
    showHint: Boolean,
    onSurah: (Int) -> Unit,
    selected: AyahRef? = null,
    onAyah: (AyahRef) -> Unit,
) {
    val verses = remember(page) { text.page(page) }
    val first = verses.first().first
    val juz = QuranIndex.juz(first)
    val headerColor = MaterialTheme.colorScheme.primary
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                names.getOrElse(first.surah - 1) { "" } + "  —  " + stringResource(Res.string.mushaf_juz_word) + " " + juz,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            InfoPill(stringResource(Res.string.surah_info_title)) { onSurah(first.surah) }
        }
        if (showHint) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(Res.string.mushaf_reader_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        // تُجمع الآيات المتتالية من السورة نفسها في فقرة واحدة، ويبدأ عنوان كل سورة جديدة في الصفحة.
        val blocks = remember(page) { verses.groupContiguousBy { it.first.surah } }
        blocks.forEach { group ->
            val surah = group.first().first.surah
            if (group.first().first.ayah == 1) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clickable(role = Role.Button) { onSurah(surah) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        names.getOrElse(surah - 1) { surah.toString() },
                        style = MaterialTheme.typography.titleLarge,
                        color = headerColor,
                        textAlign = TextAlign.Center,
                    )
                    InfoPill(stringResource(Res.string.surah_info_title)) { onSurah(surah) }
                }
            }
            val markerColor = MaterialTheme.colorScheme.primary
            // لمس الآية يفتح تفسيرها؛ لا تغيير في مظهر النص.
            val pressedBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            val plain = TextLinkStyles(style = SpanStyle(), pressedStyle = SpanStyle(background = pressedBg))
            val markedColor = MaterialTheme.colorScheme.tertiary
            val selectedBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            val annotated: AnnotatedString = remember(group, markerColor, marked, pressedBg, selected, signs) {
                buildAnnotatedString {
                    group.forEach { (ref, plainAyah) ->
                        val ayah = signs.decorate(ref, plainAyah)
                        withLink(LinkAnnotation.Clickable("ayah:${ref.surah}:${ref.ayah}", plain) { onAyah(ref) }) {
                            if (ref == selected) withStyle(SpanStyle(background = selectedBg)) { append(ayah) } else append(ayah)
                            val c = if (ref in marked) markedColor else markerColor
                            withStyle(SpanStyle(color = c)) { append(ayahMarker(ref.ayah)) }
                        }
                    }
                }
            }
            Text(
                annotated,
                style = TextStyle(fontFamily = font, fontSize = size.sp, lineHeight = (size * 1.9).sp, textAlign = TextAlign.Justify),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            page.toString().map { '٠' + (it - '0') }.joinToString(""),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
    }
}

private fun <T, K> List<T>.groupContiguousBy(key: (T) -> K): List<List<T>> {
    val out = mutableListOf<MutableList<T>>()
    for (item in this) {
        if (out.isEmpty() || key(out.last().last()) != key(item)) out += mutableListOf(item) else out.last() += item
    }
    return out
}

internal fun arabicDigits(n: Int): String = n.toString().map { '٠' + (it - '0') }.joinToString("")

/** شريط تقليب الصفحات: في RTL يظهر «السابقة» يميناً و«التالية» يساراً كاتجاه المصحف. */
/** شريط أفعال الآية المظللة: اسمها ورقمها، ثم التفسير، والعلامة، والإغلاق. */
@Composable
private fun AyahBar(label: String, marked: Boolean, onListen: () -> Unit, onTafsir: () -> Unit, onMark: () -> Unit, onClose: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1)
                androidx.compose.material3.IconButton(onClick = onClose) {
                    androidx.compose.material3.Icon(painterResource(Res.drawable.ic_cross), stringResource(Res.string.ayah_bar_close))
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val hear = stringResource(Res.string.ayah_listen)
                androidx.compose.material3.FilledTonalButton(onClick = onListen, modifier = Modifier.semantics { contentDescription = hear }) {
                    androidx.compose.material3.Icon(painterResource(Res.drawable.ic_play), null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.ayah_listen_short), modifier = Modifier.padding(start = 6.dp))
                }
                androidx.compose.material3.FilledTonalButton(onClick = onTafsir) { Text(stringResource(Res.string.ayah_bar_tafsir)) }
                TextButton(onClick = onMark, colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)) {
                    Text(stringResource(if (marked) Res.string.ayah_bar_unmark else Res.string.ayah_bar_mark), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PageNav(page: Int, last: Int, bookmarked: Boolean, readToday: Int, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onPrev, enabled = page > 1) { Text(stringResource(Res.string.mushaf_prev_page)) }
        Text(
            listOfNotNull(
                if (bookmarked) stringResource(Res.string.mushaf_bookmark_here) else null,
                if (readToday > 0) stringResource(Res.string.mushaf_read_today, readToday) else null,
            ).joinToString("\n"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onNext, enabled = page < last) { Text(stringResource(Res.string.mushaf_next_page)) }
    }
}
