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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.QuranText
import com.mahyay.core.domain.hifz.AyahRef
import com.mahyay.core.domain.hifz.AyahSpans
import com.mahyay.core.domain.hifz.CatchUp
import com.mahyay.core.domain.hifz.Completion
import com.mahyay.core.domain.hifz.DoseUnit
import com.mahyay.core.domain.hifz.HifzEngine
import com.mahyay.core.domain.hifz.HifzEvent
import com.mahyay.core.domain.hifz.HifzPlan
import com.mahyay.core.domain.hifz.HifzScope
import com.mahyay.core.domain.hifz.HifzState
import com.mahyay.core.domain.hifz.HifzStore
import com.mahyay.core.domain.hifz.MadinahIndex
import com.mahyay.core.domain.hifz.Part
import com.mahyay.core.domain.hifz.Rating
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.hifz_surah_pick
import com.mahyay.shared.ui.res.hifz_juz_pick
import com.mahyay.shared.ui.res.hifz_scope_surah
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.close
import com.mahyay.shared.ui.res.gregorian_months
import com.mahyay.shared.ui.res.hijri_months
import com.mahyay.shared.ui.res.hijri_date
import com.mahyay.shared.ui.res.hifz_cancel
import com.mahyay.shared.ui.res.hifz_catchup
import com.mahyay.shared.ui.res.hifz_catchup_extend
import com.mahyay.shared.ui.res.hifz_catchup_rest
import com.mahyay.shared.ui.res.hifz_catchup_spread
import com.mahyay.shared.ui.res.hifz_change_note
import com.mahyay.shared.ui.res.hifz_complete
import com.mahyay.shared.ui.res.hifz_days
import com.mahyay.shared.ui.res.hifz_debt
import com.mahyay.shared.ui.res.hifz_distant
import com.mahyay.shared.ui.res.hifz_distant_hint
import com.mahyay.shared.ui.res.hifz_done
import com.mahyay.shared.ui.res.hifz_dose
import com.mahyay.shared.ui.res.hifz_edit_plan
import com.mahyay.shared.ui.res.hifz_finish
import com.mahyay.shared.ui.res.hifz_fresh
import com.mahyay.shared.ui.res.hifz_fresh_hint
import com.mahyay.shared.ui.res.hifz_hidden_ayah
import com.mahyay.shared.ui.res.hifz_hide_text
import com.mahyay.shared.ui.res.hifz_teach_me
import androidx.compose.foundation.background
import androidx.compose.runtime.collectAsState
import com.mahyay.shared.ui.res.hifz_juz_word
import com.mahyay.shared.ui.res.hifz_mastered
import com.mahyay.shared.ui.res.hifz_memorized
import com.mahyay.shared.ui.res.hifz_nothing
import com.mahyay.shared.ui.res.hifz_open
import com.mahyay.shared.ui.res.hifz_pending_note
import com.mahyay.shared.ui.res.hifz_rate_hint
import com.mahyay.shared.ui.res.muta_portion
import com.mahyay.shared.ui.res.hifz_recent
import com.mahyay.shared.ui.res.hifz_recent_hint
import com.mahyay.shared.ui.res.hifz_reinforce
import com.mahyay.shared.ui.res.hifz_rest_day
import com.mahyay.shared.ui.res.hifz_save
import com.mahyay.shared.ui.res.hifz_scope
import com.mahyay.shared.ui.res.hifz_scope_amma
import com.mahyay.shared.ui.res.hifz_scope_juz
import com.mahyay.shared.ui.res.hifz_scope_tabarak
import com.mahyay.shared.ui.res.hifz_scope_whole
import com.mahyay.shared.ui.res.hifz_show_text
import com.mahyay.shared.ui.res.hifz_start
import com.mahyay.shared.ui.res.hifz_title
import com.mahyay.shared.ui.res.hifz_today
import com.mahyay.shared.ui.res.hifz_unit
import com.mahyay.shared.ui.res.hifz_unit_ayah
import com.mahyay.shared.ui.res.hifz_unit_page
import com.mahyay.shared.ui.res.hifz_weekdays_sat_first
import com.mahyay.shared.ui.res.mushaf_loading
import com.mahyay.shared.ui.res.mushaf_page_word
import com.mahyay.shared.ui.res.surah_names
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.time.Clock

internal const val PREF_HIFZ = "hifz.state"

/** ترتيب عرض الأيام من السبت إلى الجمعة، بأرقام ISO (الإثنين 1 … الأحد 7). */
private val SAT_FIRST_ISO = listOf(6, 7, 1, 2, 3, 4, 5)

/** الخطة المقترحة لأول مرة: جزء عمّ، خمس آيات، كل الأيام عدا الجمعة. */
private val DEFAULT_PLAN = HifzPlan(HifzScope.Amma, DoseUnit.AYAH, 5, setOf(1, 2, 3, 4, 6, 7), CatchUp.EXTEND)

internal fun hifzToday(platform: MahyayPlatform): LocalDate =
    Clock.System.now().toLocalDateTime(platform.displayZone()).date

/** الحالة المحفوظة بعد تقديمها إلى اليوم (دون كتابة)، أو null إن لم تكن هناك خطة. */
internal fun loadHifz(platform: MahyayPlatform, engine: HifzEngine, today: LocalDate): HifzState? {
    val saved = HifzStore.decode(platform.readPref(PREF_HIFZ)) ?: return null
    return if (saved.date < today) engine.reduce(saved, HifzEvent.Advance(today)) else saved
}

/** عدد أقسام ورد اليوم التي بقي فيها شيء (0..3)، أو null بلا خطة. لبطاقة الرئيسية. */
internal fun hifzLeftToday(platform: MahyayPlatform): Int? {
    val engine = HifzEngine(MadinahIndex, platform.hijriCalendar)
    val state = loadHifz(platform, engine, hifzToday(platform)) ?: return null
    val w = engine.today(state)
    return listOf(w.fresh, w.recent, w.distant).count { it.isNotEmpty() }
}

/** النطاق من اختيار المحرر: عمّ، تبارك، أجزاء (واحد أو أكثر، متتالية أو متفرقة)، المصحف، سور. */
private fun scopeOf(kind: Int, juzs: Set<Int>, surahs: Set<Int>): HifzScope = when (kind) {
    0 -> HifzScope.Amma
    1 -> HifzScope.Tabarak
    2 -> if (juzs.size == 1) HifzScope(juzs.first()) else HifzScope(juzs = juzs)
    4 -> HifzScope(surahs = surahs)
    else -> HifzScope.Whole
}

private fun kindOf(scope: HifzScope): Int = when {
    scope.surahs.isNotEmpty() -> 4
    scope.juzs.isNotEmpty() -> 2
    scope.juz == 30 -> 0
    scope.juz == 29 -> 1
    scope.juz == null -> 3
    else -> 2
}

private fun inScope(scope: HifzScope, ref: AyahRef): Boolean = scope.contains(ref, MadinahIndex::juz)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HifzScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val engine = remember { HifzEngine(MadinahIndex, platform.hijriCalendar) }
    val today = remember { hifzToday(platform) }
    var state by remember { mutableStateOf(loadHifz(platform, engine, today)) }
    var editing by rememberSaveable { mutableStateOf(state == null) }
    var open by remember { mutableStateOf<Part?>(null) }

    fun commit(next: HifzState) {
        state = next
        platform.writePref(PREF_HIFZ, HifzStore.encode(next))
    }

    // كل حدث بتاريخ لا يسبق تاريخ الحالة (قد يُرجَع الجهاز للخلف).
    fun eventDate(s: HifzState) = maxOf(today, s.date)

    fun preview(plan: HifzPlan): Completion? = runCatching {
        val current = state
        val base = if (current == null) HifzState(plan, today) else engine.reduce(current, HifzEvent.Change(eventDate(current), plan))
        engine.completion(base, platform.hijriOffset)
    }.getOrNull()

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(if (editing) Res.string.hifz_title else Res.string.hifz_today)) },
                navigationIcon = {
                    TextButton(onClick = { if (editing && state != null) editing = false else onBack() }) {
                        Text(stringResource(if (editing && state != null) Res.string.hifz_cancel else Res.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val current = state
                if (editing || current == null) {
                    PlanEditor(
                        initial = current?.plan ?: DEFAULT_PLAN,
                        isNew = current == null,
                        preview = ::preview,
                        onSave = { plan ->
                            commit(if (current == null) HifzState(plan, today) else engine.reduce(current, HifzEvent.Change(eventDate(current), plan)))
                            editing = false
                        },
                    )
                } else {
                    WirdView(current, engine, today, platform.hijriOffset, onOpen = { open = it }, onEdit = { editing = true })
                }
            }
        }
    }

    val current = state
    val part = open
    if (current != null && part != null) {
        val wird = remember(current) { engine.today(current) }
        val refs = when (part) {
            Part.FRESH -> wird.fresh
            Part.RECENT -> wird.recent
            Part.DISTANT -> wird.distant
        }
        if (refs.isEmpty()) {
            LaunchedEffect(part) { open = null }
        } else {
            ReciteDialog(
            platform,
                part = part,
                refs = refs,
                onRate = { rating ->
                    commit(engine.reduce(current, engine.today(current).assessment(part, rating)))
                    open = null
                },
                onClose = { open = null },
            )
        }
    }
}

@Composable
private fun CompletionText(c: Completion?) {
    if (c == null) return
    val hMonths = stringArrayResource(Res.array.hijri_months)
    val gMonths = stringArrayResource(Res.array.gregorian_months)
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(Res.string.hifz_finish), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(
                stringResource(Res.string.hijri_date, c.hijriDay, hMonths.getOrElse(c.hijriMonth - 1) { "" }, c.hijriYear),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                arabicNumerals("${c.date.day} ${gMonths.getOrElse(c.date.month.number - 1) { "" }} ${c.date.year}"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanEditor(
    initial: HifzPlan,
    isNew: Boolean,
    preview: (HifzPlan) -> Completion?,
    onSave: (HifzPlan) -> Unit,
) {
    var kind by rememberSaveable { mutableIntStateOf(kindOf(initial.scope)) }
    var juzs by remember { mutableStateOf(initial.scope.juzs.ifEmpty { setOfNotNull(initial.scope.juz?.takeIf { it !in setOf(29, 30) } ?: 1) }) }
    var surahs by remember { mutableStateOf(initial.scope.surahs.ifEmpty { setOf(18) }) }
    var unit by rememberSaveable { mutableStateOf(initial.unit) }
    var dose by rememberSaveable { mutableIntStateOf(initial.dose) }
    var days by remember { mutableStateOf(initial.isoWeekdays) }
    var catchUp by rememberSaveable { mutableStateOf(initial.catchUp) }
    val maxDose = if (unit == DoseUnit.AYAH) 50 else 10
    val plan = HifzPlan(scopeOf(kind, juzs, surahs), unit, dose.coerceIn(1, maxDose), days, catchUp)
    val completion = remember(plan) { preview(plan) }

    Text(stringResource(Res.string.hifz_scope), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Res.string.hifz_scope_amma, Res.string.hifz_scope_tabarak, Res.string.hifz_scope_juz, Res.string.hifz_scope_whole, Res.string.hifz_scope_surah)
            .forEachIndexed { i, label -> FilterChip(selected = kind == i, onClick = { kind = i }, label = { Text(stringResource(label)) }) }
    }
    if (kind == 2) {
        Text(stringResource(Res.string.hifz_juz_pick), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..30).forEach { j ->
                FilterChip(selected = j in juzs, onClick = {
                    juzs = if (j in juzs) (juzs - j).ifEmpty { juzs } else juzs + j
                }, label = { Text(arabicDigits(j)) })
            }
        }
    }
    if (kind == 4) {
        val names = stringArrayResource(Res.array.surah_names)
        Text(stringResource(Res.string.hifz_surah_pick), style = MaterialTheme.typography.labelLarge)
        Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..114).forEach { n ->
                    FilterChip(selected = n in surahs, onClick = {
                        surahs = if (n in surahs) (surahs - n).ifEmpty { surahs } else surahs + n
                    }, label = { Text(names.getOrElse(n - 1) { arabicDigits(n) }) })
                }
            }
        }
    }

    Text(stringResource(Res.string.hifz_unit), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = unit == DoseUnit.AYAH, onClick = { unit = DoseUnit.AYAH; dose = dose.coerceAtMost(50) }, label = { Text(stringResource(Res.string.hifz_unit_ayah)) })
        FilterChip(selected = unit == DoseUnit.PAGE, onClick = { unit = DoseUnit.PAGE; dose = dose.coerceAtMost(10) }, label = { Text(stringResource(Res.string.hifz_unit_page)) })
    }

    Text(stringResource(Res.string.hifz_dose), style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { dose = (dose - 1).coerceAtLeast(1) }, enabled = dose > 1) { Text("−") }
        Text(
            arabicDigits(plan.dose) + " " + stringResource(if (unit == DoseUnit.AYAH) Res.string.hifz_unit_ayah else Res.string.hifz_unit_page),
            style = MaterialTheme.typography.titleLarge,
        )
        OutlinedButton(onClick = { dose = (dose + 1).coerceAtMost(maxDose) }, enabled = dose < maxDose) { Text("+") }
    }

    Text(stringResource(Res.string.hifz_days), style = MaterialTheme.typography.titleMedium)
    val dayNames = stringArrayResource(Res.array.hifz_weekdays_sat_first)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SAT_FIRST_ISO.forEachIndexed { i, iso ->
            val on = iso in days
            FilterChip(
                selected = on,
                // يوم واحد على الأقل يبقى مختاراً.
                onClick = { days = if (on) (days - iso).ifEmpty { days } else days + iso },
                label = { Text(dayNames.getOrElse(i) { "" }) },
            )
        }
    }

    Text(stringResource(Res.string.hifz_catchup), style = MaterialTheme.typography.titleMedium)
    listOf(
        CatchUp.EXTEND to Res.string.hifz_catchup_extend,
        CatchUp.SPREAD to Res.string.hifz_catchup_spread,
        CatchUp.REST_DAYS to Res.string.hifz_catchup_rest,
    ).forEach { (option, label) ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = catchUp == option, onClick = { catchUp = option }, role = Role.RadioButton),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = catchUp == option, onClick = null)
            Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
        }
    }

    CompletionText(completion)
    if (!isNew) {
        Text(stringResource(Res.string.hifz_change_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Button(onClick = { onSave(plan) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(if (isNew) Res.string.hifz_start else Res.string.hifz_save))
    }
}

@Composable
private fun WirdView(
    state: HifzState,
    engine: HifzEngine,
    today: LocalDate,
    hijriOffset: Int,
    onOpen: (Part) -> Unit,
    onEdit: () -> Unit,
) {
    val wird = remember(state) { engine.today(state) }
    val completion = remember(state) { runCatching { engine.completion(state, hijriOffset) }.getOrNull() }
    val total = remember(state.plan.scope) {
        (1..QuranIndex.surahCount).sumOf { s -> (1..QuranIndex.ayahCount(s)).count { a -> inScope(state.plan.scope, AyahRef(s, a)) } }
    }
    val memorized = remember(state) { state.memories.count { inScope(state.plan.scope, it.ref) } }

    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(
                stringResource(Res.string.hifz_memorized) + ": " + arabicDigits(memorized) + " / " + arabicDigits(total),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (state.debt > 0) {
                Text(
                    stringResource(Res.string.hifz_debt) + ": " + arabicDigits(state.debt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
    val finished = memorized == total && state.pending.isEmpty()
    if (finished) {
        Text(stringResource(Res.string.hifz_complete), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    } else {
        CompletionText(completion)
    }

    val restDay = today.dayOfWeek.isoDayNumber !in state.plan.isoWeekdays
    PartCard(
        title = Res.string.hifz_fresh,
        hint = Res.string.hifz_fresh_hint,
        refs = wird.fresh,
        done = Part.FRESH in state.done,
        note = when {
            state.pending.isNotEmpty() -> Res.string.hifz_pending_note
            wird.fresh.isEmpty() && restDay && !finished -> Res.string.hifz_rest_day
            else -> null
        },
        onOpen = { onOpen(Part.FRESH) },
    )
    PartCard(Res.string.hifz_recent, Res.string.hifz_recent_hint, wird.recent, Part.RECENT in state.done, null) { onOpen(Part.RECENT) }
    PartCard(Res.string.hifz_distant, Res.string.hifz_distant_hint, wird.distant, Part.DISTANT in state.done, null) { onOpen(Part.DISTANT) }

    TextButton(onClick = onEdit) { Text(stringResource(Res.string.hifz_edit_plan)) }
}

@Composable
private fun PartCard(
    title: org.jetbrains.compose.resources.StringResource,
    hint: org.jetbrains.compose.resources.StringResource,
    refs: List<AyahRef>,
    done: Boolean,
    note: org.jetbrains.compose.resources.StringResource?,
    onOpen: () -> Unit,
) {
    val names = stringArrayResource(Res.array.surah_names)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (note != null) {
                Text(stringResource(note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
            }
            when {
                refs.isNotEmpty() -> {
                    val pageWord = stringResource(Res.string.mushaf_page_word)
                    AyahSpans.of(refs).forEach { span ->
                        val page = MadinahIndex.page(AyahRef(span.surah, span.from))
                        val range = if (span.from == span.to) arabicDigits(span.from) else arabicDigits(span.from) + "–" + arabicDigits(span.to)
                        Text(
                            names.getOrElse(span.surah - 1) { "" } + " " + range + "  —  " + pageWord + " " + arabicDigits(page),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Button(onClick = onOpen) { Text(stringResource(Res.string.hifz_open)) }
                }
                done -> Text(stringResource(Res.string.hifz_done), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                else -> Text(stringResource(Res.string.hifz_nothing), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** قراءة المقطع ثم تسميعه: النص يُخفى كله، وتُكشف الآية بلمسها، ثم التقييم الذاتي. */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun ReciteDialog(
    platform: MahyayPlatform,
    part: Part,
    refs: List<AyahRef>,
    onRate: (Rating) -> Unit,
    onClose: () -> Unit,
) {
    var text by remember { mutableStateOf(MushafText.text) }
    LaunchedEffect(Unit) {
        if (text == null) {
            val loaded = QuranText.parse(Res.readBytes("files/quran/quran-uthmani.txt").decodeToString())
            MushafText.text = loaded
            text = loaded
        }
    }
    var hidden by remember(refs) { mutableStateOf(false) }
    var revealed by remember(refs) { mutableStateOf(emptySet<AyahRef>()) }
    val names = stringArrayResource(Res.array.surah_names)
    val font = FontFamily(Font(Res.font.amiri_quran))
    val title = when (part) {
        Part.FRESH -> Res.string.hifz_fresh
        Part.RECENT -> Res.string.hifz_recent
        Part.DISTANT -> Res.string.hifz_distant
    }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.close)) } },
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { hidden = !hidden; revealed = emptySet() }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (hidden) Res.string.hifz_show_text else Res.string.hifz_hide_text))
                }
                val playing by AyahPlayer.now.collectAsState()
                androidx.compose.runtime.DisposableEffect(refs) { onDispose { AyahPlayer.stop(platform) } }
                if (playing == null) OutlinedButton(onClick = { AyahPlayer.teach(platform, refs.map { com.mahyay.core.content.AyahRef(it.surah, it.ayah) }, names) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.hifz_teach_me))
                } else AyahPlayerPanel(platform, names, fixedRange = true)
                val loaded = text
                if (loaded == null) {
                    Text(stringResource(Res.string.mushaf_loading))
                } else {
                    var lastSurah = 0
                    refs.forEach { ref ->
                        if (ref.surah != lastSurah) {
                            lastSurah = ref.surah
                            Text(names.getOrElse(ref.surah - 1) { "" }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        val show = !hidden || ref in revealed
                        val ayah = loaded.ayah(com.mahyay.core.content.AyahRef(ref.surah, ref.ayah)).text
                        Text(
                            if (show) ayah + ayahMarker(ref.ayah) else stringResource(Res.string.hifz_hidden_ayah) + ayahMarker(ref.ayah),
                            style = if (show) TextStyle(fontFamily = font, fontSize = 24.sp, lineHeight = 44.sp) else MaterialTheme.typography.bodyMedium,
                            color = if (show) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().then(if (playing?.ref?.surah == ref.surah && playing?.ref?.ayah == ref.ayah) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp)) else Modifier).clickable(enabled = hidden, role = Role.Button) { revealed = revealed + ref },
                        )
                    }
                }
                // المتشابهات تُعرض بعد إظهار النص فقط، كي لا تكشف المحفوظ أثناء التسميع.
                if (loaded != null && !hidden) {
                    var showMuta by remember(refs) { mutableStateOf(false) }
                    TextButton(onClick = { showMuta = !showMuta }) { Text(stringResource(Res.string.muta_portion)) }
                    if (showMuta) {
                        refs.forEach { r ->
                            val ref = com.mahyay.core.content.AyahRef(r.surah, r.ayah)
                            MutashabihatSection(loaded, ref, names, font, compact = true)
                        }
                    }
                }
                Text(stringResource(Res.string.hifz_rate_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { onRate(Rating.MASTERED) }, modifier = Modifier.weight(1f)) { Text(stringResource(Res.string.hifz_mastered)) }
                    OutlinedButton(onClick = { onRate(Rating.REINFORCE) }, modifier = Modifier.weight(1f)) { Text(stringResource(Res.string.hifz_reinforce)) }
                }
            }
        },
    )
}
