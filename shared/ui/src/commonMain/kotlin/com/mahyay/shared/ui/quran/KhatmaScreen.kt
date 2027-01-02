package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Hijri
import com.mahyay.core.domain.khatma.Khatma
import com.mahyay.core.domain.khatma.KhatmaState
import com.mahyay.core.domain.khatma.KhatmaStore
import com.mahyay.core.domain.khatma.MushafPages
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.hijri_date
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.calendar_legend_today
import com.mahyay.shared.ui.res.close
import com.mahyay.shared.ui.res.gregorian_months
import com.mahyay.shared.ui.res.ic_calendar
import com.mahyay.shared.ui.res.weekdays
import com.mahyay.shared.ui.res.khatma_per_day
import com.mahyay.shared.ui.res.khatma_ends_on
import com.mahyay.shared.ui.res.khatma_first_ramadan
import com.mahyay.shared.ui.res.stepper_more
import com.mahyay.shared.ui.res.stepper_less
import com.mahyay.shared.ui.res.khatma_cancel
import com.mahyay.shared.ui.res.khatma_count
import com.mahyay.shared.ui.res.khatma_day_of
import com.mahyay.shared.ui.res.khatma_days_label
import com.mahyay.shared.ui.res.khatma_delete
import com.mahyay.shared.ui.res.khatma_delete_confirm
import com.mahyay.shared.ui.res.khatma_edit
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
import com.mahyay.shared.ui.res.khatma_title
import com.mahyay.shared.ui.res.khatma_today_range
import com.mahyay.shared.ui.res.khatma_up_to
import com.mahyay.shared.ui.res.khatma_up_to_save
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.time.Clock

internal const val PREF_KHATMA = "khatma.state"

internal fun loadKhatma(platform: MahyayPlatform): KhatmaState? = KhatmaStore.decode(platform.readPref(PREF_KHATMA))

private fun saveKhatma(platform: MahyayPlatform, state: KhatmaState?) =
    platform.writePref(PREF_KHATMA, state?.let(KhatmaStore::encode) ?: "")

private val aligning = Mutex()

/**
 * الخطة بصفحات المصحف المختار: إن كانت بالمصحف الآخر نُقلت إليه عند الموضع نفسه وحُفظت.
 * لا تُستدعى إلا بفعل من القارئ (اختيار المصحف، فتح الورد، قراءة صفحة): جهازان بمصحفين مختلفين لا يتنازعان الخطة في المزامنة.
 */
internal suspend fun alignKhatma(platform: MahyayPlatform): KhatmaState? = withContext(NonCancellable) {
    aligning.withLock {
        val from = loadKhatma(platform)?.mushaf
        if (from == null || from == mushafPages(platform)) return@withLock loadKhatma(platform)
        val text = QuranData.text.load()
        val madani = QuranData.madani.load()
        val shamarly = QuranData.shamarly.load()
        // من جديد بعد التحميل: قد تكون الخطة أو الاختيار تغيّرا أثناءه.
        val state = loadKhatma(platform) ?: return@withLock null
        val want = mushafPages(platform)
        if (state.mushaf == want) return@withLock state
        val (a, b) = if (want == MushafPages.SHAMARLY) madani to shamarly else shamarly to madani
        Khatma.moveTo(state, want, a.convertRead(Khatma.readTotal(state), b, text)).also { saveKhatma(platform, it) }
    }
}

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
    val book = readerBook(platform)
    val mushaf = remember { mushafPages(platform) }
    val ready = (mushaf == MushafPages.SHAMARLY) == (book is MushafBook.Shamarly) && state.let { it == null || it.mushaf == mushaf }
    LaunchedEffect(Unit) { if (state != null) state = alignKhatma(platform) }
    fun update(next: KhatmaState?) {
        // صفحات جديدة اليوم تُسجَّل في الحساب أيضاً (dailyQuran بطريقة 1.3.1) إن سُجّل الدخول.
        val added = next?.log?.get(today).orEmpty() - state?.log?.get(today).orEmpty().toSet()
        state = next; saveKhatma(platform, next)
        if (added.isNotEmpty()) scope.launch { logQuranPages(platform, today, added) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.khatma_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val current = state
                if (!ready) {
                    CircularProgressIndicator()
                } else if (editing || current == null) {
                    KhatmaEditor(platform, mushaf, today, current, onCancel = if (current != null) ({ editing = false }) else null) {
                        // تغيير الخطة يحتفظ بسجل القراءة.
                        update(it.copy(log = current?.log ?: emptyMap(), offset = current?.offset ?: 0, moved = current?.moved))
                        editing = false
                    }
                } else {
                    KhatmaProgress(platform, current, today, onChange = ::update, onEdit = { editing = true }, onDelete = {
                        update(null); editing = true
                    }) { page ->
                        openMushafPage(platform, book, page)
                        onOpenMushaf()
                    }
                }
            }
        }
    }
}

@Composable
private fun KhatmaEditor(
    platform: MahyayPlatform,
    mushaf: Int,
    today: LocalDate,
    existing: KhatmaState?,
    onCancel: (() -> Unit)?,
    onSave: (KhatmaState) -> Unit,
) {
    var khatmas by remember { mutableStateOf(existing?.khatmas ?: 1) }
    var days by remember { mutableStateOf(existing?.days ?: 30) }
    var start by remember { mutableStateOf(existing?.start ?: today) }
    var picking by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    SectionCard {
        CardTitle(stringResource(if (existing == null) Res.string.khatma_new else Res.string.khatma_edit))
        StepperRow(stringResource(Res.string.khatma_count), khatmas, 1, 999) { khatmas = it }
        Rule()
        StepperRow(stringResource(Res.string.khatma_days_label), days, 1, 9999) { days = it }
        Rule()
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(role = Role.Button) { picking = true }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.khatma_start), style = MaterialTheme.typography.titleSmall)
                Text(hijriText(platform, start), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.primary)
                Text(gregorianText(start), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            IconTile(Res.drawable.ic_calendar)
        }
    }

    val draft = KhatmaState(start, days, khatmas, mushaf = mushaf)
    SectionCard(container = scheme.primaryContainer) {
        val perDay = (draft.totalPages + days - 1) / days
        Text(stringResource(Res.string.khatma_per_day, ar(perDay)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onPrimaryContainer)
        Text(stringResource(Res.string.khatma_ends_on, hijriText(platform, draft.end), gregorianText(draft.end)), style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer)
    }
    Button(onClick = { onSave(draft) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(Res.string.khatma_save)) }
    if (onCancel != null) OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.khatma_cancel)) }

    if (picking) StartPicker(platform, today, start, canPick = { it >= today || it == existing?.start }, onDismiss = { picking = false }) { start = it; picking = false }
}

/** اختيار البداية من التقويم الهجري نفسه، ومعه الميلادي تحت كل يوم. */
@Composable
private fun StartPicker(platform: MahyayPlatform, today: LocalDate, start: LocalDate, canPick: (LocalDate) -> Boolean, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    var anchor by remember { mutableStateOf(start) }
    val ramadan = remember(today) { nextRamadanStart(platform, today) }
    val occasions = remember { OccasionsCache.load(platform) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        SectionCard {
            CardTitle(stringResource(Res.string.khatma_start))
            HijriMonth(platform, today, anchor, { anchor = it }, occasions, selected = start, canPick = canPick, onPick = onPick)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row {
                    TextButton(onClick = { onPick(today) }) { Text(stringResource(Res.string.calendar_legend_today)) }
                    if (ramadan != null && ramadan != today) TextButton(onClick = { onPick(ramadan) }) { Text(stringResource(Res.string.khatma_first_ramadan)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
            }
        }
    }
}

@Composable
private fun Rule() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

/** عدد يُزاد ويُنقص بزر، أو يُكتب مباشرة (عربي أو إنجليزي) ويظهر بأرقام عربية. */
@Composable
private fun StepperRow(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    fun digitsOf(t: String) = t.mapNotNull { it.digitToIntOrNull() }.take(max.toString().length)
    fun shown(n: Int) = ar(n).let { TextFieldValue(it, TextRange(it.length)) }
    var field by remember { mutableStateOf(shown(value)) }
    var focused by remember { mutableStateOf(false) }
    // الزر أو ترك الخانة فارغة يعيدان الرقم الفعلي، والكتابة لا تُقاطع.
    LaunchedEffect(value) { if (digitsOf(field.text).fold(0) { a, d -> a * 10 + d } != value) field = shown(value) }
    LaunchedEffect(focused) {
        // اللمس يحدد الرقم كله (بعد أن يضع النظام مؤشره)، فتحل الكتابة محله.
        if (focused) { delay(80); field = field.copy(selection = TextRange(0, field.text.length)) } else field = shown(value)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        val more = stringResource(Res.string.stepper_more, label)
        val less = stringResource(Res.string.stepper_less, label)
        FilledTonalIconButton(onClick = { onChange(value + 1) }, enabled = value < max, modifier = Modifier.semantics { contentDescription = more }) { Text("+", style = MaterialTheme.typography.titleLarge) }
        BasicTextField(
            value = field,
            onValueChange = { v ->
                val digits = digitsOf(v.text)
                field = if (digits.size == v.text.length) v.copy(text = arabicNumerals(digits.joinToString(""))) else arabicNumerals(digits.joinToString("")).let { TextFieldValue(it, TextRange(it.length)) }
                digits.fold(0) { a, d -> a * 10 + d }.takeIf { digits.isNotEmpty() && it in min..max }?.let(onChange)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(color = scheme.onSurface, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(scheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(76.dp).onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        )
        FilledTonalIconButton(onClick = { onChange(value - 1) }, enabled = value > min, modifier = Modifier.semantics { contentDescription = less }) { Text("−", style = MaterialTheme.typography.titleLarge) }
    }
}

@Composable
private fun gregorianText(date: LocalDate): String {
    val months = stringArrayResource(Res.array.gregorian_months)
    val weekdays = stringArrayResource(Res.array.weekdays)
    return "${weekdays.getOrElse(date.dayOfWeek.ordinal) { "" }} ${ar(date.day)} ${months.getOrElse(date.month.ordinal) { "" }} ${ar(date.year)}"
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
                Text(stringResource(Res.string.khatma_today_range, state.label(t.pages.first()), state.label(t.pages.last()), t.targetToday), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.khatma_split_title), style = MaterialTheme.typography.labelLarge)
                val parts = remember(t) { Khatma.splitByPrayers(t.pages) }
                Prayer.adhanPrayers.zip(parts).filter { it.second.isNotEmpty() }.forEach { (p, pages) ->
                    Text(stringResource(Res.string.khatma_split_row, prayerName(p), state.label(pages.first()), state.label(pages.last())), style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val next = Khatma.nextPage(state)
                    Button(onClick = { onRead(next) }) { Text(stringResource(Res.string.khatma_read_now, state.label(next))) }
                    if (t.leftToday > 0) {
                        OutlinedButton(onClick = { onChange(Khatma.recordToday(state, today)) }) { Text(stringResource(Res.string.khatma_mark_today)) }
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
        val page = upTo.toIntOrNull()?.let { MushafPages.ofLabel(state.mushaf, it) }
        Button(enabled = page != null, onClick = {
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
