package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.occasions.Occasion
import com.mahyay.core.domain.occasions.Occasions
import com.mahyay.core.domain.occasions.SeedCandidate
import androidx.compose.material3.Checkbox
import com.mahyay.shared.ui.res.admin_seed_add
import com.mahyay.shared.ui.res.admin_seed_body
import com.mahyay.shared.ui.res.admin_seed_done
import com.mahyay.shared.ui.res.admin_seed_dup
import com.mahyay.shared.ui.res.admin_seed_none
import com.mahyay.shared.ui.res.admin_seed_review
import com.mahyay.shared.ui.res.admin_seed_title
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.admin_add_occasion
import com.mahyay.shared.ui.res.admin_cancel
import com.mahyay.shared.ui.res.admin_delete
import com.mahyay.shared.ui.res.admin_delete_confirm
import com.mahyay.shared.ui.res.admin_edit
import com.mahyay.shared.ui.res.admin_evidence
import com.mahyay.shared.ui.res.admin_evidence_hint
import com.mahyay.shared.ui.res.admin_evidence_source
import com.mahyay.shared.ui.res.admin_failed
import com.mahyay.shared.ui.res.admin_field_day
import com.mahyay.shared.ui.res.admin_field_description
import com.mahyay.shared.ui.res.admin_field_month
import com.mahyay.shared.ui.res.admin_field_name
import com.mahyay.shared.ui.res.admin_occasions
import com.mahyay.shared.ui.res.admin_not_admin
import com.mahyay.shared.ui.res.admin_remind
import com.mahyay.shared.ui.res.admin_save
import com.mahyay.shared.ui.res.admin_saved
import com.mahyay.shared.ui.res.admin_shared_note
import com.mahyay.shared.ui.res.admin_title
import com.mahyay.shared.ui.res.admin_whole_month
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.hijri_months
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringArrayResource

/**
 * لوحة التحكم في 2.0 (للمدير فقط): إدارة المناسبات بحقول 1.3.1 نفسها مع حقول 2.0 الاختيارية.
 * الكتابة على مجموعة occasions نفسها، فما يُضاف هنا يظهر في التطبيقين. القواعد ترفض غير المدير.
 */
@OptIn(ExperimentalMaterial3Api::class, org.jetbrains.compose.resources.ExperimentalResourceApi::class)
@Composable
fun AdminScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val account = platform.account
    val user by account.user.collectAsState()
    val scope = rememberCoroutineScope()
    var isAdmin by remember { mutableStateOf<Boolean?>(null) }
    var list by remember { mutableStateOf<List<Occasion>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Occasion?>(null) }
    var deleting by remember { mutableStateOf<Occasion?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var seed by remember { mutableStateOf<List<Occasion>?>(null) }
    var reviewing by remember { mutableStateOf<List<SeedCandidate>?>(null) }
    var importing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { seed = Occasions.parse(Res.readBytes(APPROVED_OCCASIONS).decodeToString()) }
    val savedText = stringResource(Res.string.admin_saved)
    val failedText = stringResource(Res.string.admin_failed)
    LaunchedEffect(user?.uid, reload) {
        isAdmin = user != null && account.loadProfile()?.isAdmin == true
        if (isAdmin == true) {
            list = account.loadOccasions()?.sortedWith(compareBy({ it.hijriMonth }, { it.hijriDay ?: 0 }))
            refreshOccasions(platform, force = true)
        }
    }
    fun done(r: AccountResult) {
        message = if (r is AccountResult.Ok) savedText else failedText
        if (r is AccountResult.Ok) { editing = null; deleting = null; reload++ }
    }
    val hMonths = stringArrayResource(Res.array.hijri_months)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.admin_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            PageColumnNoInsets {
                when (isAdmin) {
                    null -> CircularProgressIndicator()
                    false -> Text(stringResource(Res.string.admin_not_admin))
                    true -> {
                        Text(stringResource(Res.string.admin_shared_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                        val candidates = list?.let { l -> seed?.let { Occasions.seedCandidates(it, l) } }
                        if (candidates != null) SectionCard {
                            CardTitle(stringResource(Res.string.admin_seed_title), ar(seed!!.size))
                            if (candidates.isEmpty()) {
                                Text(stringResource(Res.string.admin_seed_none), style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Text(stringResource(Res.string.admin_seed_body, candidates.size), style = MaterialTheme.typography.bodyMedium)
                                Button(enabled = !importing, onClick = { reviewing = candidates }) { Text(stringResource(Res.string.admin_seed_review)) }
                            }
                            if (importing) CircularProgressIndicator()
                        }
                        SectionCard {
                            CardTitle(stringResource(Res.string.admin_occasions), list?.size?.let { ar(it) })
                            Button(onClick = { editing = Occasion("", "", "", null, 1) }) { Text(stringResource(Res.string.admin_add_occasion)) }
                            val l = list
                            if (l == null) CircularProgressIndicator()
                            l?.forEach { o ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                                        Text(o.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            (o.hijriDay?.let { ar(it) + " " } ?: stringResource(Res.string.admin_whole_month) + " ") + hMonths.getOrElse(o.hijriMonth - 1) { "" } +
                                                if (o.evidence != null) " — " + stringResource(Res.string.admin_evidence) else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = { editing = o }) { Text(stringResource(Res.string.admin_edit)) }
                                    TextButton(onClick = { deleting = o }) { Text(stringResource(Res.string.admin_delete), color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val doneText = stringResource(Res.string.admin_seed_done)
    reviewing?.let { c ->
        SeedReview(c, hMonths, onCancel = { reviewing = null }) { chosen ->
            reviewing = null
            importing = true
            scope.launch {
                // كل مناسبة مستند جديد بمعرّف تلقائي كما تفعل «إضافة مناسبة»؛ المعرّف المحلي في الملف للمطابقة فقط.
                val ok = chosen.count { account.saveOccasion(it.copy(id = ""), isNew = true) is AccountResult.Ok }
                importing = false
                message = if (ok == chosen.size) doneText.replace("%1\$s", ar(ok)) else failedText
                reload++
            }
        }
    }
    editing?.let { o -> OccasionEditor(o, hMonths, onCancel = { editing = null }) { edited -> scope.launch { done(account.saveOccasion(edited, isNew = o.id.isEmpty())) } } }
    deleting?.let { o ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(o.name) },
            text = { Text(stringResource(Res.string.admin_delete_confirm)) },
            confirmButton = { TextButton(onClick = { scope.launch { done(account.deleteOccasion(o.id)) } }) { Text(stringResource(Res.string.admin_delete), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.admin_cancel)) } },
        )
    }
}

/** القائمة المعتمدة بعد المراجعة الشرعية (docs: mahyay-2.0/13-occasions-enrichment.md). */
internal const val APPROVED_OCCASIONS = "files/occasions/occasions-approved.json"

@Composable
private fun SeedReview(candidates: List<SeedCandidate>, hMonths: List<String>, onCancel: () -> Unit, onAdd: (List<Occasion>) -> Unit) {
    var picked by remember { mutableStateOf(candidates.filterNot { it.likelyDuplicate }.map { it.occasion.id }.toSet()) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.admin_seed_title)) },
        text = {
            androidx.compose.foundation.layout.Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                candidates.forEach { c ->
                    val o = c.occasion
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(o.id in picked, { on -> picked = if (on) picked + o.id else picked - o.id })
                        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                            Text(o.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                (o.hijriDay?.let { ar(it) + " " } ?: stringResource(Res.string.admin_whole_month) + " ") + hMonths.getOrElse(o.hijriMonth - 1) { "" } +
                                    if (c.likelyDuplicate) " — " + stringResource(Res.string.admin_seed_dup) else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (c.likelyDuplicate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = picked.isNotEmpty(), onClick = { onAdd(candidates.map { it.occasion }.filter { it.id in picked }) }) {
                Text(stringResource(Res.string.admin_seed_add, picked.size))
            }
        },
        dismissButton = { OutlinedButton(onClick = onCancel) { Text(stringResource(Res.string.admin_cancel)) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OccasionEditor(initial: Occasion, hMonths: List<String>, onCancel: () -> Unit, onSave: (Occasion) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var month by remember { mutableIntStateOf(initial.hijriMonth) }
    var day by remember { mutableStateOf(initial.hijriDay?.toString().orEmpty()) }
    var evidence by remember { mutableStateOf(initial.evidence.orEmpty()) }
    var source by remember { mutableStateOf(initial.evidenceSource.orEmpty()) }
    var remind by remember { mutableStateOf(initial.remindDaysBefore?.toString().orEmpty()) }
    val dayValue = day.trim().toIntOrNull()
    val valid = name.isNotBlank() && (day.isBlank() || dayValue in 1..30) && (remind.isBlank() || remind.trim().toIntOrNull() in 0..30)
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(if (initial.id.isEmpty()) stringResource(Res.string.admin_add_occasion) else initial.name) },
        text = {
            androidx.compose.foundation.layout.Column(
                Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(Res.string.admin_field_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(Res.string.admin_field_month), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..12).forEach { m -> FilterChip(selected = month == m, onClick = { month = m }, label = { Text(hMonths.getOrElse(m - 1) { m.toString() }) }) }
                }
                OutlinedTextField(day, { day = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(Res.string.admin_field_day)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text(stringResource(Res.string.admin_field_description)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Text(stringResource(Res.string.admin_evidence_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(evidence, { evidence = it }, label = { Text(stringResource(Res.string.admin_evidence)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(source, { source = it }, label = { Text(stringResource(Res.string.admin_evidence_source)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(remind, { remind = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(Res.string.admin_remind)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = valid, onClick = {
                onSave(
                    initial.copy(
                        name = name.trim(),
                        description = description.trim(),
                        hijriMonth = month,
                        hijriDay = dayValue,
                        evidence = evidence.trim().ifEmpty { null },
                        evidenceSource = source.trim().ifEmpty { null },
                        remindDaysBefore = remind.trim().toIntOrNull(),
                    ),
                )
            }) { Text(stringResource(Res.string.admin_save)) }
        },
        dismissButton = { OutlinedButton(onClick = onCancel) { Text(stringResource(Res.string.admin_cancel)) } },
    )
}

