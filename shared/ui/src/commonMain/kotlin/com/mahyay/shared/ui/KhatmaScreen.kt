package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.khatma.Khatma
import com.mahyay.core.domain.khatma.KhatmaState
import com.mahyay.core.domain.khatma.KhatmaStore
import com.mahyay.core.domain.khatma.MUSHAF_PAGES
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.hijri_date
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.khatma_cancel
import com.mahyay.shared.ui.res.khatma_count
import com.mahyay.shared.ui.res.khatma_day_of
import com.mahyay.shared.ui.res.khatma_days
import com.mahyay.shared.ui.res.khatma_days_label
import com.mahyay.shared.ui.res.khatma_delete
import com.mahyay.shared.ui.res.khatma_delete_confirm
import com.mahyay.shared.ui.res.khatma_edit
import com.mahyay.shared.ui.res.khatma_ends
import com.mahyay.shared.ui.res.khatma_mark_today
import com.mahyay.shared.ui.res.khatma_card_finished
import com.mahyay.shared.ui.res.khatma_new
import com.mahyay.shared.ui.res.khatma_not_started
import com.mahyay.shared.ui.res.khatma_progress
import com.mahyay.shared.ui.res.khatma_read_now
import com.mahyay.shared.ui.res.khatma_save
import com.mahyay.shared.ui.res.khatma_split_row
import com.mahyay.shared.ui.res.khatma_split_title
import com.mahyay.shared.ui.res.khatma_start
import com.mahyay.shared.ui.res.khatma_start_ramadan
import com.mahyay.shared.ui.res.khatma_start_today
import com.mahyay.shared.ui.res.khatma_title
import com.mahyay.shared.ui.res.khatma_today_range
import com.mahyay.shared.ui.res.khatma_up_to
import com.mahyay.shared.ui.res.khatma_up_to_save
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

internal const val PREF_KHATMA = "khatma.state"
private const val PREF_MUSHAF_PAGE = "mushaf.page"

internal fun loadKhatma(platform: MahyayPlatform): KhatmaState? = KhatmaStore.decode(platform.readPref(PREF_KHATMA))

private fun saveKhatma(platform: MahyayPlatform, state: KhatmaState?) =
    platform.writePref(PREF_KHATMA, state?.let(KhatmaStore::encode) ?: "")

internal fun khatmaDate(platform: MahyayPlatform): LocalDate =
    Clock.System.now().toLocalDateTime(platform.displayZone()).date

/** أول رمضان القادم خلال 60 يوماً بالتقويم المحسوب (مع تعديل المستخدم)، أو null. */
private fun nextRamadanStart(platform: MahyayPlatform, from: LocalDate): LocalDate? =
    (0..60).map { from.plus(it, DateTimeUnit.DAY) }.firstOrNull {
        val h = Hijri.forDate(platform.hijriCalendar, it, platform.hijriOffset)
        h.isRamadan && h.day == 1
    }

@Composable
private fun hijriText(platform: MahyayPlatform, date: LocalDate): String {
    val h = remember(date) { Hijri.forDate(platform.hijriCalendar, date, platform.hijriOffset) }
    val months = stringArrayResource(Res.array.hijri_months)
    return stringResource(Res.string.hijri_date, h.day, months.getOrElse(h.month - 1) { "" }, h.year)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhatmaScreen(platform: MahyayPlatform, onBack: () -> Unit, onOpenMushaf: () -> Unit, modifier: Modifier = Modifier) {
    var state by remember { mutableStateOf(loadKhatma(platform)) }
    var editing by remember { mutableStateOf(state == null) }
    val today = remember { khatmaDate(platform) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun update(next: KhatmaState?) {
        // صفحات جديدة اليوم تُسجَّل في الحساب أيضاً (dailyQuran بطريقة 1.3.1) إن سُجّل الدخول.
        val added = next?.log?.get(today).orEmpty() - state?.log?.get(today).orEmpty().toSet()
        state = next; saveKhatma(platform, next)
        if (added.isNotEmpty() && platform.account.user.value != null) {
            scope.launch { platform.account.recordQuranPages(today, added, platform.hijriKeyOf(today)) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.khatma_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val current = state
                if (editing || current == null) {
                    KhatmaEditor(platform, today, current, onCancel = if (current != null) ({ editing = false }) else null) {
                        // تغيير الخطة يحتفظ بسجل القراءة.
                        update(it.copy(log = current?.log ?: emptyMap()))
                        editing = false
                    }
                } else {
                    KhatmaProgress(platform, current, today, onChange = ::update, onEdit = { editing = true }, onDelete = {
                        update(null); editing = true
                    }) { page ->
                        platform.writePref(PREF_MUSHAF_PAGE, page.toString())
                        onOpenMushaf()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KhatmaEditor(
    platform: MahyayPlatform,
    today: LocalDate,
    existing: KhatmaState?,
    onCancel: (() -> Unit)?,
    onSave: (KhatmaState) -> Unit,
) {
    val ramadan = remember(today) { nextRamadanStart(platform, today) }
    var khatmas by remember { mutableStateOf(existing?.khatmas ?: 1) }
    var days by remember { mutableStateOf(existing?.days ?: 30) }
    var start by remember { mutableStateOf(existing?.start ?: ramadan ?: today) }

    Text(stringResource(Res.string.khatma_new), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(Res.string.khatma_count), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..5).forEach { k -> FilterChip(selected = khatmas == k, onClick = { khatmas = k }, label = { Text(k.toString()) }) }
    }
    NumberField(stringResource(Res.string.khatma_count), khatmas, 1, 999) { khatmas = it }
    Text(stringResource(Res.string.khatma_days, days), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(7, 10, 15, 29, 30, 60).forEach { d -> FilterChip(selected = days == d, onClick = { days = d }, label = { Text(d.toString()) }) }
    }
    NumberField(stringResource(Res.string.khatma_days_label), days, 1, 9999) { days = it }
    Text(stringResource(Res.string.khatma_start), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = start == today, onClick = { start = today }, label = { Text(stringResource(Res.string.khatma_start_today)) })
        if (ramadan != null && ramadan != today) {
            FilterChip(
                selected = start == ramadan,
                onClick = { start = ramadan },
                label = { Text(stringResource(Res.string.khatma_start_ramadan, hijriText(platform, ramadan))) },
            )
        }
        if (existing != null && existing.start != today && existing.start != ramadan) {
            FilterChip(selected = start == existing.start, onClick = { start = existing.start }, label = { Text(hijriText(platform, existing.start)) })
        }
    }
    val draft = KhatmaState(start, days, khatmas)
    val perDay = (draft.totalPages + days - 1) / days
    Text(stringResource(Res.string.khatma_ends, hijriText(platform, draft.end), perDay), style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onSave(draft) }) { Text(stringResource(Res.string.khatma_save)) }
        if (onCancel != null) OutlinedButton(onClick = onCancel) { Text(stringResource(Res.string.khatma_cancel)) }
    }
}

@Composable
private fun KhatmaProgress(
    platform: MahyayPlatform,
    state: KhatmaState,
    today: LocalDate,
    onChange: (KhatmaState) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRead: (Int) -> Unit,
) {
    val t = remember(state, today) { Khatma.today(state, today) }
    var confirmDelete by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.khatma_progress, t.readTotal.coerceAtMost(state.totalPages), state.totalPages), style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { (t.readTotal.toFloat() / state.totalPages).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            Text(
                if (today < state.start) stringResource(Res.string.khatma_not_started, hijriText(platform, state.start))
                else stringResource(Res.string.khatma_day_of, t.dayIndex + 1, state.days),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    if (t.finished) {
        Text(stringResource(Res.string.khatma_card_finished), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    } else if (t.pages.isNotEmpty()) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(Res.string.khatma_today_range, t.pages.first(), t.pages.last(), t.targetToday), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.khatma_split_title), style = MaterialTheme.typography.labelLarge)
                val parts = remember(t) { Khatma.splitByPrayers(t.pages) }
                Prayer.adhanPrayers.zip(parts).filter { it.second.isNotEmpty() }.forEach { (p, pages) ->
                    Text(stringResource(Res.string.khatma_split_row, prayerName(p), pages.first(), pages.last()), style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val next = Khatma.nextPage(state)
                    Button(onClick = { onRead(next) }) { Text(stringResource(Res.string.khatma_read_now, next)) }
                    if (t.leftToday > 0) {
                        OutlinedButton(onClick = { onChange(Khatma.record(state, today, t.pages)) }) { Text(stringResource(Res.string.khatma_mark_today)) }
                    }
                }
            }
        }
    }
    var upTo by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = upTo,
            onValueChange = { v -> upTo = v.filter { it.isDigit() }.take(3) },
            label = { Text(stringResource(Res.string.khatma_up_to)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        val page = upTo.toIntOrNull()
        Button(enabled = page != null && page in 1..MUSHAF_PAGES, onClick = {
            onChange(Khatma.recordUpTo(state, today, page!!)); upTo = ""
        }) { Text(stringResource(Res.string.khatma_up_to_save)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onEdit) { Text(stringResource(Res.string.khatma_edit)) }
        TextButton(onClick = { confirmDelete = true }) { Text(stringResource(Res.string.khatma_delete)) }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            text = { Text(stringResource(Res.string.khatma_delete_confirm)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(Res.string.khatma_delete)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.khatma_cancel)) } },
        )
    }
}

/** لبطاقة «اليوم»: null = لا خطة. */
internal fun khatmaToday(platform: MahyayPlatform) = loadKhatma(platform)?.let { Khatma.today(it, khatmaDate(platform)) }
