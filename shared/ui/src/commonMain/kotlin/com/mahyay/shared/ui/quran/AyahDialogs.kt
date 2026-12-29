package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.TafsirMarkup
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
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.close
import com.mahyay.shared.ui.res.marks_add
import com.mahyay.shared.ui.res.marks_note
import com.mahyay.shared.ui.res.marks_remove
import com.mahyay.shared.ui.res.marks_save
import com.mahyay.shared.ui.res.tafsir_loading
import com.mahyay.shared.ui.res.tafsir_source
import com.mahyay.shared.ui.res.tafsir_mukhtasar
import com.mahyay.shared.ui.res.tafsir_wajiz
import com.mahyay.shared.ui.res.tafsir_wajiz_none
import com.mahyay.shared.ui.res.tafsir_wajiz_source
import com.mahyay.shared.ui.res.tafsir_title
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.delay
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import org.jetbrains.compose.resources.ExperimentalResourceApi

@OptIn(ExperimentalResourceApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun TafsirDialog(
    ref: AyahRef,
    names: List<String>,
    font: FontFamily,
    note: String?,
    onMark: (String?) -> Unit,
    onClose: () -> Unit,
) {
    var draft by remember(ref) { mutableStateOf(note.orEmpty()) }
    val useWajiz = QuranData.useWajiz
    val tafsir = (if (useWajiz) QuranData.wajiz else QuranData.mukhtasar).loaded()
    val ayah = QuranData.text.value?.ayah(ref)?.text.orEmpty()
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
                    androidx.compose.material3.FilterChip(selected = !useWajiz, onClick = { QuranData.useWajiz = false }, label = { Text(stringResource(Res.string.tafsir_mukhtasar)) })
                    androidx.compose.material3.FilterChip(selected = useWajiz, onClick = { QuranData.useWajiz = true }, label = { Text(stringResource(Res.string.tafsir_wajiz)) })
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
                QuranData.text.value?.let { MutashabihatSection(it, ref, names, font) }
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

/** بطاقة «عن السورة»: الأرقام والحقول ومقصد السورة كما في مصدرها، والسابقة واللاحقة للتنقل. */
@OptIn(ExperimentalResourceApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun SurahInfoDialog(
    surah: Int,
    names: List<String>,
    onSurah: (Int) -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
) {
    val info = QuranData.surahInfo.loaded()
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
