package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalUriHandler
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
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.QuranTafsir
import com.mahyay.core.content.TafsirMarkup
import com.mahyay.core.content.MadaniLayout
import com.mahyay.core.content.QuranText
import com.mahyay.core.content.SurahInfo
import com.mahyay.shared.ui.res.surah_info_title
import com.mahyay.shared.ui.res.surah_info_order
import com.mahyay.shared.ui.res.surah_info_of
import com.mahyay.shared.ui.res.surah_info_nuzul
import com.mahyay.shared.ui.res.surah_info_type
import com.mahyay.shared.ui.res.surah_info_section
import com.mahyay.shared.ui.res.surah_info_ayahs
import com.mahyay.shared.ui.res.surah_info_sujud
import com.mahyay.shared.ui.res.surah_info_opening
import com.mahyay.shared.ui.res.surah_info_words
import com.mahyay.shared.ui.res.surah_info_prev
import com.mahyay.shared.ui.res.surah_info_next
import com.mahyay.shared.ui.res.surah_info_goal
import com.mahyay.shared.ui.res.surah_info_open
import com.mahyay.shared.ui.res.surah_info_source
import com.mahyay.shared.ui.res.surah_info_hint
import com.mahyay.shared.ui.res.mushaf_reader_hint
import com.mahyay.shared.ui.res.Res
import org.jetbrains.compose.resources.painterResource
import com.mahyay.shared.ui.res.ic_cross
import com.mahyay.shared.ui.res.ayah_bar_close
import com.mahyay.shared.ui.res.ayah_bar_unmark
import com.mahyay.shared.ui.res.ayah_bar_mark
import com.mahyay.shared.ui.res.ayah_bar_tafsir
import com.mahyay.shared.ui.res.ayah_bar_ref
import com.mahyay.shared.ui.res.index_page_short
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.digital_khatt_v1
import com.mahyay.shared.ui.res.mushaf_mode_flow
import com.mahyay.shared.ui.res.mushaf_mode_madani
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.ayah_listen
import com.mahyay.shared.ui.res.ic_play
import com.mahyay.shared.ui.res.ayah_listen_short
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.mahyay.shared.ui.res.close
import com.mahyay.shared.ui.res.marks_add
import com.mahyay.shared.ui.res.marks_empty
import com.mahyay.shared.ui.res.marks_note
import com.mahyay.shared.ui.res.marks_remove
import com.mahyay.shared.ui.res.marks_save
import com.mahyay.shared.ui.res.marks_saved_here
import com.mahyay.shared.ui.res.marks_tab
import com.mahyay.shared.ui.res.mushaf_licenses
import com.mahyay.shared.ui.res.mushaf_ajza
import com.mahyay.shared.ui.res.mushaf_font_size
import com.mahyay.shared.ui.res.mushaf_go
import com.mahyay.shared.ui.res.mushaf_go_page
import com.mahyay.shared.ui.res.mushaf_index
import com.mahyay.shared.ui.res.mushaf_juz
import com.mahyay.shared.ui.res.mushaf_loading
import com.mahyay.shared.ui.res.mushaf_notice_title
import com.mahyay.shared.ui.res.mushaf_page_word
import com.mahyay.shared.ui.res.mushaf_juz_word
import com.mahyay.shared.ui.res.mushaf_resume
import com.mahyay.shared.ui.res.mushaf_bookmark_set
import com.mahyay.shared.ui.res.mushaf_bookmark_remove
import com.mahyay.shared.ui.res.mushaf_bookmark_go
import com.mahyay.shared.ui.res.mushaf_bookmark_here
import com.mahyay.shared.ui.res.mushaf_read_today
import com.mahyay.shared.ui.res.index_bookmark_at
import com.mahyay.shared.ui.res.mushaf_prev_page
import com.mahyay.shared.ui.res.mushaf_next_page
import com.mahyay.shared.ui.res.mushaf_source
import com.mahyay.shared.ui.res.mushaf_source_link
import com.mahyay.shared.ui.res.mushaf_surahs
import com.mahyay.shared.ui.res.mushaf_tap_hint
import com.mahyay.shared.ui.res.mushaf_title
import com.mahyay.shared.ui.res.tafsir_loading
import com.mahyay.shared.ui.res.tafsir_source
import com.mahyay.shared.ui.res.tafsir_mukhtasar
import com.mahyay.shared.ui.res.tafsir_wajiz
import com.mahyay.shared.ui.res.tafsir_wajiz_none
import com.mahyay.shared.ui.res.tafsir_wajiz_source
import com.mahyay.shared.ui.res.tafsir_title
import com.mahyay.shared.ui.res.surah_names
import com.mahyay.shared.ui.res.surah_number_name
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringArrayResource

/** التفسير المختار في الجلسة. */
internal object TafsirChoice { var wajiz = false }

/** نص المصحف يُقرأ مرة واحدة من الموارد ويبقى في الذاكرة. */
internal object MushafText {
    var text: QuranText? = null
    var tafsir: QuranTafsir? = null
    var wajiz: QuranTafsir? = null
    var surahInfo: SurahInfo? = null
    var madani: MadaniLayout? = null
}

/** عرض المصحف: صفحات المصحف المدني بأسطرها (افتراضي) أو النص المتصل. */
private const val PREF_MADANI = "mushaf.madani"

private const val PREF_PAGE = "mushaf.page"
internal const val PREF_MUSHAF_DIRECT = "mushaf.direct"
/** علامة الوقوف: صفحة يضعها القارئ بنفسه، مستقلة عن آخر صفحة فُتحت. */
internal const val PREF_BOOKMARK = "mushaf.bookmark"
private const val PREF_SIZE = "mushaf.size"
internal const val PREF_MARKS = "mushaf.marks"
private const val PREF_TAFSIR_OPENS = "mushaf.tafsirOpens"
/** يبقى التلميح ظاهراً حتى يفتح المستخدم التفسير هذا العدد من المرات. */
private const val HINT_UNTIL = 3
private val SIZES = listOf(20, 24, 28, 34)

/** رقم الآية بالأرقام العربية بين قوسين مزخرفين (للعرض فقط، خارج نص الآية). */
internal fun ayahMarker(n: Int): String {
    val digits = n.toString().map { '٠' + (it - '0') }.joinToString("")
    return " \uFD3F$digits\uFD3E "
}

@OptIn(ExperimentalResourceApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MushafScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(MushafText.text) }
    LaunchedEffect(Unit) {
        if (text == null) {
            val loaded = QuranText.parse(Res.readBytes("files/quran/quran-uthmani.txt").decodeToString())
            MushafText.text = loaded
            text = loaded
        }
    }
    var madani by remember { mutableStateOf(MushafText.madani) }
    LaunchedEffect(Unit) {
        if (madani == null) {
            val loaded = MadaniLayout.parse(Res.readBytes("files/quran/madani-lines.tsv").decodeToString())
            MushafText.madani = loaded
            madani = loaded
        }
    }
    var madaniMode by rememberSaveable { mutableStateOf(platform.readPref(PREF_MADANI) != "0") }
    val dkFont = FontFamily(Font(Res.font.digital_khatt_v1))
    val saved = remember { platform.readPref(PREF_PAGE)?.toIntOrNull()?.coerceIn(1, 604) ?: 1 }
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
    val pager = rememberPagerState(initialPage = saved - 1) { QuranIndex.pageCount }
    LaunchedEffect(pager) {
        pager.interactionSource.interactions.collect { if (it is androidx.compose.foundation.interaction.DragInteraction.Start) follow = false }
    }
    LaunchedEffect(playing?.ref, follow) {
        val target = playing?.ref?.let { QuranIndex.page(it) - 1 } ?: return@LaunchedEffect
        if (follow && !showIndex && target != pager.currentPage) pager.animateScrollToPage(target)
    }
    var bookmark by remember { mutableStateOf(platform.readPref(PREF_BOOKMARK)?.toIntOrNull()?.takeIf { it in 1..604 }) }
    fun setBookmark(page: Int?) {
        bookmark = page
        platform.writePref(PREF_BOOKMARK, page?.toString() ?: "")
    }
    val scope = rememberCoroutineScope()
    val names = stringArrayResource(Res.array.surah_names)
    val quranFont = FontFamily(Font(Res.font.amiri_quran))

    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { platform.writePref(PREF_PAGE, (it + 1).toString()) }
    }

    // الصفحة التي تبقى مفتوحة نصف دقيقة تُحسب مقروءة: في سجل اليوم وورد الخطة وهدف القراءة والحساب.
    var readToday by remember { mutableIntStateOf(quranPagesToday(platform, khatmaDate(platform)).size) }
    val reading = !showIndex && text != null
    LaunchedEffect(pager.settledPage, reading) {
        if (!reading) return@LaunchedEffect
        val page = pager.settledPage + 1
        delay(READ_PAGE_MS)
        // التسجيل لا يُقطع إن قلّب القارئ الصفحة أثناءه.
        scope.launch { readToday = recordMushafPage(platform, khatmaDate(platform), page) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (showIndex) stringResource(Res.string.mushaf_title)
                        else stringResource(Res.string.mushaf_page_word) + " " + arabicDigits(pager.currentPage + 1),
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
                        TextButton(onClick = { setBookmark(if (bookmark == here) null else here) }) {
                            Text(stringResource(if (bookmark == here) Res.string.mushaf_bookmark_remove else Res.string.mushaf_bookmark_set))
                        }
                        TextButton(onClick = {
                            madaniMode = !madaniMode
                            platform.writePref(PREF_MADANI, if (madaniMode) "1" else "0")
                        }) { Text(stringResource(if (madaniMode) Res.string.mushaf_mode_flow else Res.string.mushaf_mode_madani)) }
                    }
                },
            )
        },
    ) { padding ->
        val loaded = text
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                loaded == null -> Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.padding(end = 12.dp))
                    Text(stringResource(Res.string.mushaf_loading))
                }
                showIndex -> MushafIndex(
                    names = names,
                    resumePage = pager.currentPage + 1,
                    bookmark = bookmark,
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
                  fun go(delta: Int) = scope.launch { pager.animateScrollToPage((pager.currentPage + delta).coerceIn(0, QuranIndex.pageCount - 1)) }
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
                  HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { index ->
                    val layout = madani
                    if (madaniMode && layout != null) {
                        MadaniPage(
                            layout, loaded, index + 1, names, dkFont, quranFont, marks.keys, onSurah = { infoSurah = it },
                            selected = playing?.ref ?: selected,
                            bookmarked = bookmark == index + 1,
                            onToggleBookmark = { setBookmark(if (bookmark == index + 1) null else index + 1) },
                        ) { selected = if (selected == it) null else it }
                    } else {
                        MushafPage(loaded, index + 1, names, quranFont, SIZES[sizeIndex], marks.keys, showHint = tafsirOpens < HINT_UNTIL, onSurah = { infoSurah = it }, selected = playing?.ref ?: selected) { selected = if (selected == it) null else it }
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
                      bookmarked = bookmark == pager.currentPage + 1,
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
                scope.launch { pager.scrollToPage(QuranIndex.page(AyahRef(s, 1)) - 1) }
                showIndex = false
            },
            onClose = { infoSurah = null },
        )
    }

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
            val annotated: AnnotatedString = remember(group, markerColor, marked, pressedBg, selected) {
                buildAnnotatedString {
                    group.forEach { (ref, ayah) ->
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MushafIndex(
    names: List<String>,
    resumePage: Int,
    bookmark: Int?,
    sizeIndex: Int,
    onSize: (Int) -> Unit,
    onOpen: (Int) -> Unit,
    onNotice: () -> Unit,
    marks: Map<AyahRef, String>,
    onInfo: (Int) -> Unit,
) {
    // علامة الوقوف تظهر في الفهرسين معاً: على السور التي في صفحتها، وعلى جزئها.
    val bookmarkSurahs = remember(bookmark) {
        bookmark?.let { b -> QuranIndex.pageRange(b).let { r -> (r.first.surah..r.last.surah).toSet() } } ?: emptySet()
    }
    val bookmarkJuz = remember(bookmark) { bookmark?.let { b -> (1..30).last { juzStartPage(it) <= b } } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pageInput by rememberSaveable { mutableStateOf("") }
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Button(onClick = { onOpen(resumePage) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(stringResource(Res.string.mushaf_resume, resumePage))
        }
        if (bookmark != null) {
            OutlinedButton(onClick = { onOpen(bookmark) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.mushaf_bookmark_go, bookmark))
            }
        }
        Text(
            stringResource(Res.string.mushaf_tap_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(Res.string.surah_info_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = pageInput,
                onValueChange = { v -> pageInput = v.filter { it.isDigit() }.take(3) },
                label = { Text(stringResource(Res.string.mushaf_go_page)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { pageInput.toIntOrNull()?.takeIf { it in 1..604 }?.let(onOpen) }) {
                Text(stringResource(Res.string.mushaf_go))
            }
        }
        Text(stringResource(Res.string.mushaf_font_size), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SIZES.forEachIndexed { i, s ->
                FilterChip(selected = i == sizeIndex, onClick = { onSize(i) }, label = { Text(arabicDigits(s)) })
            }
        }
        TabRow(selectedTabIndex = tab, modifier = Modifier.padding(top = 8.dp)) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(Res.string.mushaf_surahs)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(Res.string.mushaf_ajza)) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(Res.string.marks_tab)) })
        }
        LazyColumn(Modifier.weight(1f)) {
            if (tab == 0) {
                items((1..QuranIndex.surahCount).toList(), key = { it }) { s ->
                    val page = QuranIndex.page(AyahRef(s, 1))
                    IndexRow(names.getOrElse(s - 1) { "" }, page, number = s, marked = bookmark != null && s in bookmarkSurahs, markPage = bookmark, onInfo = { onInfo(s) }) { onOpen(page) }
                }
            } else if (tab == 2) {
                if (marks.isEmpty()) item {
                    Text(stringResource(Res.string.marks_empty), modifier = Modifier.padding(vertical = 16.dp))
                }
                items(marks.entries.sortedBy { it.key }.toList(), key = { "${it.key.surah}:${it.key.ayah}" }) { (ref, note) ->
                    val page = QuranIndex.page(ref)
                    val label = names.getOrElse(ref.surah - 1) { "" } + " " + ref.ayah + if (note.isNotBlank()) " — " + note.lineSequence().first().take(60) else ""
                    IndexRow(label, page) { onOpen(page) }
                }
                item {
                    Text(
                        stringResource(Res.string.marks_saved_here),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                items((1..30).toList(), key = { it }) { j ->
                    val page = juzStartPage(j)
                    IndexRow(stringResource(Res.string.mushaf_juz, j), page, number = j, marked = bookmarkJuz == j, markPage = bookmark) { onOpen(page) }
                }
            }
            item {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(
                        stringResource(Res.string.mushaf_source),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onNotice),
                    )
                    TextButton(onClick = { uri.openUri("https://tanzil.net/") }) { Text(stringResource(Res.string.mushaf_source_link)) }
                }
            }
        }
    }
}

/** الصفحة التي يبدأ فيها الجزء: أول صفحة تنتهي بآية من هذا الجزء أو ما بعده. */
internal fun juzStartPage(juz: Int): Int =
    (1..QuranIndex.pageCount).first { QuranIndex.juz(QuranIndex.pageRange(it).last) >= juz }

@Composable
private fun IndexRow(label: String, page: Int, number: Int? = null, marked: Boolean = false, markPage: Int? = null, onInfo: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number != null) {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.padding(end = 12.dp)) {
                Text(
                    arabicDigits(number),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (marked && markPage != null) Text(stringResource(Res.string.index_bookmark_at, markPage), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
        }
        if (onInfo != null) TextButton(onClick = onInfo) { Text(stringResource(Res.string.surah_info_title)) }
        Text(stringResource(Res.string.index_page_short, page), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
}

@OptIn(ExperimentalResourceApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TafsirDialog(
    ref: AyahRef,
    names: List<String>,
    font: FontFamily,
    note: String?,
    onMark: (String?) -> Unit,
    onClose: () -> Unit,
) {
    var draft by remember(ref) { mutableStateOf(note.orEmpty()) }
    // اختيار التفسير يبقى للجلسة: المختصر (الافتراضي) أو الوجيز.
    var useWajiz by remember { mutableStateOf(TafsirChoice.wajiz) }
    var tafsir by remember(useWajiz) { mutableStateOf(if (useWajiz) MushafText.wajiz else MushafText.tafsir) }
    LaunchedEffect(useWajiz) {
        if (tafsir == null) {
            val loaded = if (useWajiz) {
                QuranTafsir.parse(Res.readBytes("files/tafsir/wajiz-ar.jsonl").decodeToString(), QuranTafsir.WAJIZ_SOURCE_ID).also { MushafText.wajiz = it }
            } else {
                QuranTafsir.parse(Res.readBytes("files/tafsir/mukhtasar-ar.jsonl").decodeToString()).also { MushafText.tafsir = it }
            }
            tafsir = loaded
        }
    }
    val ayah = MushafText.text?.ayah(ref)?.text.orEmpty()
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.close)) } },
        title = {
            Text(stringResource(Res.string.tafsir_title) + " — " + names.getOrElse(ref.surah - 1) { "" } + " " + ref.ayah)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(ayah, style = TextStyle(fontFamily = font, fontSize = 22.sp, lineHeight = 40.sp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(selected = !useWajiz, onClick = { useWajiz = false; TafsirChoice.wajiz = false }, label = { Text(stringResource(Res.string.tafsir_mukhtasar)) })
                    androidx.compose.material3.FilterChip(selected = useWajiz, onClick = { useWajiz = true; TafsirChoice.wajiz = true }, label = { Text(stringResource(Res.string.tafsir_wajiz)) })
                }
                val t = tafsir
                if (t == null) {
                    Text(stringResource(Res.string.tafsir_loading), style = MaterialTheme.typography.bodyMedium)
                } else if (t.ofOrNull(ref) == null) {
                    Text(stringResource(Res.string.tafsir_wajiz_none), style = MaterialTheme.typography.bodyMedium)
                } else {
                    val quoted = MaterialTheme.colorScheme.primary
                    val body = remember(ref, quoted, t) {
                        buildAnnotatedString {
                            TafsirMarkup.segments(t.of(ref).text).forEach { seg ->
                                if (seg.quoted) withStyle(SpanStyle(color = quoted)) { append(seg.text) } else append(seg.text)
                            }
                        }
                    }
                    Text(body, style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    stringResource(if (useWajiz) Res.string.tafsir_wajiz_source else Res.string.tafsir_source),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MushafText.text?.let { MutashabihatSection(it, ref, names, font) }
                HorizontalDivider()
                if (note == null) {
                    TextButton(onClick = { onMark("") }) { Text(stringResource(Res.string.marks_add)) }
                } else {
                    val requester = remember { BringIntoViewRequester() }
                    val scope = rememberCoroutineScope()
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(1000) },
                        label = { Text(stringResource(Res.string.marks_note)) },
                        // عند ظهور لوحة المفاتيح يُمرَّر الحقل ليبقى ظاهراً فوقها.
                        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester).onFocusEvent {
                            if (it.isFocused) scope.launch { delay(350); requester.bringIntoView() }
                        },
                        minLines = 2,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onMark(draft) }, enabled = draft.trim() != note.trim()) {
                            Text(stringResource(Res.string.marks_save))
                        }
                        TextButton(onClick = { onMark(null) }) { Text(stringResource(Res.string.marks_remove)) }
                    }
                }
            }
        },
    )
}

internal fun arabicDigits(n: Int): String = n.toString().map { '٠' + (it - '0') }.joinToString("")

/** بطاقة «عن السورة»: الأرقام والحقول ومقصد السورة كما في مصدرها، والسابقة واللاحقة للتنقل. */
@OptIn(ExperimentalResourceApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SurahInfoDialog(
    surah: Int,
    names: List<String>,
    onSurah: (Int) -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
) {
    var info by remember { mutableStateOf(MushafText.surahInfo) }
    LaunchedEffect(Unit) {
        if (info == null) {
            val loaded = SurahInfo.parse(Res.readBytes("files/quran/surah-info.jsonl").decodeToString())
            MushafText.surahInfo = loaded
            info = loaded
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onOpen) { Text(stringResource(Res.string.surah_info_open)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.close)) } },
        title = { Text(stringResource(Res.string.surah_info_title) + " — " + names.getOrElse(surah - 1) { "" }) },
        text = {
            val f = info?.of(surah)
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (f == null) {
                    Text(stringResource(Res.string.tafsir_loading))
                } else {
                    @Composable
                    fun row(label: String, value: String) = Row(Modifier.fillMaxWidth()) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(value, style = MaterialTheme.typography.bodyMedium)
                    }
                    row(stringResource(Res.string.surah_info_order), arabicDigits(surah) + " " + stringResource(Res.string.surah_info_of))
                    row(stringResource(Res.string.surah_info_nuzul), arabicDigits(f.revelationOrder))
                    row(stringResource(Res.string.surah_info_type), f.type)
                    row(stringResource(Res.string.surah_info_section), f.section)
                    row(stringResource(Res.string.surah_info_ayahs), arabicDigits(f.ayahCount))
                    row(stringResource(Res.string.surah_info_sujud), f.sujud)
                    row(stringResource(Res.string.surah_info_opening), f.opening)
                    row(stringResource(Res.string.surah_info_words), arabicDigits(f.wordCount) + " / " + arabicDigits(f.letterCount))
                    Text(stringResource(Res.string.surah_info_goal), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    Text(f.goal.text, style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        if (surah > 1) AssistChip(onClick = { onSurah(surah - 1) }, label = {
                            Text(stringResource(Res.string.surah_info_prev) + ": " + names.getOrElse(surah - 2) { "" })
                        })
                        if (surah < 114) AssistChip(onClick = { onSurah(surah + 1) }, label = {
                            Text(stringResource(Res.string.surah_info_next) + ": " + names.getOrElse(surah) { "" })
                        })
                    }
                    Text(
                        stringResource(Res.string.surah_info_source),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

/** زر صغير ظاهر الشكل (حدّ ولون) يدل على أن هناك معلومات خلفه. */
@Composable
private fun InfoPill(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.padding(top = 4.dp).heightIn(min = 32.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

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
private fun PageNav(page: Int, bookmarked: Boolean, readToday: Int, onPrev: () -> Unit, onNext: () -> Unit) {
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
        TextButton(onClick = onNext, enabled = page < QuranIndex.pageCount) { Text(stringResource(Res.string.mushaf_next_page)) }
    }
}
