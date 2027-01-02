package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.QuranIndex
import com.mahyay.shared.ui.res.surah_info_title
import com.mahyay.shared.ui.res.surah_info_hint
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.index_page_short
import com.mahyay.shared.ui.res.marks_empty
import com.mahyay.shared.ui.res.marks_saved_here
import com.mahyay.shared.ui.res.marks_tab
import com.mahyay.shared.ui.res.mushaf_ajza
import com.mahyay.shared.ui.res.mushaf_font_size
import com.mahyay.shared.ui.res.mushaf_go
import com.mahyay.shared.ui.res.mushaf_go_page
import com.mahyay.shared.ui.res.mushaf_juz
import com.mahyay.shared.ui.res.mushaf_resume
import com.mahyay.shared.ui.res.mushaf_bookmark_go
import com.mahyay.shared.ui.res.index_bookmark_at
import com.mahyay.shared.ui.res.mushaf_source
import com.mahyay.shared.ui.res.mushaf_source_link
import com.mahyay.shared.ui.res.mushaf_surahs
import com.mahyay.shared.ui.res.mushaf_tap_hint
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MushafIndex(
    names: List<String>,
    resumePage: Int,
    bookmark: Int?,
    /** كل أرقام الصفحات هنا بصفحات الطبعة، والمعروض [MushafBook.label]. */
    book: MushafBook,
    sizeIndex: Int,
    onSize: (Int) -> Unit,
    onOpen: (Int) -> Unit,
    onNotice: () -> Unit,
    marks: Map<AyahRef, String>,
    onInfo: (Int) -> Unit,
) {
    // علامة الوقوف تظهر في الفهرسين معاً: على السور التي في صفحتها، وعلى جزئها.
    val bookmarkSurahs = remember(bookmark, book) {
        bookmark?.let { b -> (book.first(b).surah..book.last(b).surah).toSet() } ?: emptySet()
    }
    val bookmarkJuz = remember(bookmark, book) { bookmark?.let { b -> (1..30).last { book.juzPage(it) <= b } } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pageInput by rememberSaveable { mutableStateOf("") }
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Button(onClick = { onOpen(resumePage) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(stringResource(Res.string.mushaf_resume, book.label(resumePage)))
        }
        if (bookmark != null) {
            OutlinedButton(onClick = { onOpen(bookmark) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.mushaf_bookmark_go, book.label(bookmark)))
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
            TextButton(onClick = { pageInput.toIntOrNull()?.let(book::pageOfLabel)?.let(onOpen) }) {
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
                    val page = book.pageOf(AyahRef(s, 1))
                    IndexRow(names.getOrElse(s - 1) { "" }, book.label(page), number = s, marked = bookmark != null && s in bookmarkSurahs, markPage = bookmark?.let(book::label), onInfo = { onInfo(s) }) { onOpen(page) }
                }
            } else if (tab == 2) {
                if (marks.isEmpty()) item {
                    Text(stringResource(Res.string.marks_empty), modifier = Modifier.padding(vertical = 16.dp))
                }
                items(marks.entries.sortedBy { it.key }.toList(), key = { "${it.key.surah}:${it.key.ayah}" }) { (ref, note) ->
                    val page = book.pageOf(ref)
                    val label = names.getOrElse(ref.surah - 1) { "" } + " " + ref.ayah + if (note.isNotBlank()) " — " + note.lineSequence().first().take(60) else ""
                    IndexRow(label, book.label(page)) { onOpen(page) }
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
                    val page = book.juzPage(j)
                    IndexRow(stringResource(Res.string.mushaf_juz, j), book.label(page), number = j, marked = bookmarkJuz == j, markPage = bookmark?.let(book::label)) { onOpen(page) }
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

/** زر صغير ظاهر الشكل (حدّ ولون) يدل على أن هناك معلومات خلفه. */
@Composable
internal fun InfoPill(label: String, onClick: () -> Unit) {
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
