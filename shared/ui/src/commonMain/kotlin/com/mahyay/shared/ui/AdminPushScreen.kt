package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.admin_failed
import com.mahyay.shared.ui.res.admin_not_admin
import com.mahyay.shared.ui.res.admin_saved
import com.mahyay.shared.ui.res.push_active
import com.mahyay.shared.ui.res.push_add
import com.mahyay.shared.ui.res.push_body
import com.mahyay.shared.ui.res.push_date
import com.mahyay.shared.ui.res.push_delete
import com.mahyay.shared.ui.res.push_delete_confirm
import com.mahyay.shared.ui.res.push_edit
import com.mahyay.shared.ui.res.push_empty
import com.mahyay.shared.ui.res.push_intro
import com.mahyay.shared.ui.res.push_last_sent
import com.mahyay.shared.ui.res.push_next
import com.mahyay.shared.ui.res.push_paused
import com.mahyay.shared.ui.res.push_repeat_daily
import com.mahyay.shared.ui.res.push_repeat_none
import com.mahyay.shared.ui.res.push_repeat_weekly
import com.mahyay.shared.ui.res.push_save
import com.mahyay.shared.ui.res.push_time
import com.mahyay.shared.ui.res.push_title
import com.mahyay.shared.ui.res.push_title_field
import com.mahyay.shared.ui.res.account_delete_cancel
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * لوحة الإشعارات المجدولة (للمسؤول): عنوان ونص وموعد بتوقيت الجهاز، وتكرار (مرة، يومياً، أسبوعياً).
 * يرسلها سير عمل «Scheduled push» في GitHub كل ربع ساعة إلى كل مستخدمي 2.0.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPushScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val account = platform.account
    val user by account.user.collectAsState()
    val scope = rememberCoroutineScope()
    val zone = platform.displayZone()
    var isAdmin by remember { mutableStateOf<Boolean?>(null) }
    var list by remember { mutableStateOf<List<ScheduledNotice>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<ScheduledNotice?>(null) }
    var deleting by remember { mutableStateOf<ScheduledNotice?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val savedText = stringResource(Res.string.admin_saved)
    val failedText = stringResource(Res.string.admin_failed)
    LaunchedEffect(user?.uid, reload) {
        isAdmin = user != null && account.loadProfile()?.isAdmin == true
        if (isAdmin == true) list = account.loadScheduled()?.sortedWith(compareByDescending<ScheduledNotice> { it.active }.thenBy { it.sendAtMs })
    }
    fun done(r: AccountResult) {
        message = if (r is AccountResult.Ok) savedText else failedText
        if (r is AccountResult.Ok) { editing = null; deleting = null; reload++ }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(Res.string.push_title)) }, navigationIcon = { BackPill(onClick = onBack) }) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            PageColumnNoInsets {
                when (isAdmin) {
                    null -> CircularProgressIndicator()
                    false -> Text(stringResource(Res.string.admin_not_admin))
                    true -> {
                        Text(stringResource(Res.string.push_intro), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                        Button(onClick = {
                            val start = Clock.System.now().toEpochMilliseconds() + 60 * 60 * 1000
                            editing = ScheduledNotice("", "", "", start)
                        }) { Text(stringResource(Res.string.push_add)) }
                        val l = list
                        if (l == null) CircularProgressIndicator()
                        else if (l.isEmpty()) Text(stringResource(Res.string.push_empty), style = MaterialTheme.typography.bodyMedium)
                        l?.forEach { n ->
                            SectionCard {
                                Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(n.body, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    (if (n.active) stringResource(Res.string.push_next, formatAt(n.sendAtMs, zone)) else stringResource(Res.string.push_paused)) +
                                        " — " + repeatLabel(n.repeat),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (n.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                n.lastSentAtMs?.let {
                                    Text(stringResource(Res.string.push_last_sent, formatAt(it, zone)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editing = n }) { Text(stringResource(Res.string.push_edit)) }
                                    TextButton(onClick = { deleting = n }) { Text(stringResource(Res.string.push_delete), color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { n ->
        NoticeEditor(n, zone, onDismiss = { editing = null }) { edited ->
            scope.launch { done(account.saveScheduled(edited, isNew = edited.id.isEmpty())) }
        }
    }
    deleting?.let { n ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.push_delete)) },
            text = { Text(stringResource(Res.string.push_delete_confirm, n.title)) },
            confirmButton = { TextButton(onClick = { scope.launch { done(account.deleteScheduled(n.id)) } }) { Text(stringResource(Res.string.push_delete), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.account_delete_cancel)) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NoticeEditor(initial: ScheduledNotice, zone: TimeZone, onDismiss: () -> Unit, onSave: (ScheduledNotice) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var body by remember { mutableStateOf(initial.body) }
    var repeat by remember { mutableStateOf(initial.repeat) }
    var active by remember { mutableStateOf(initial.active) }
    var at by remember { mutableStateOf(Instant.fromEpochMilliseconds(initial.sendAtMs).toLocalDateTime(zone)) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val valid = title.isNotBlank() && title.length <= 80 && body.isNotBlank() && body.length <= 400
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial.id.isEmpty()) Res.string.push_add else Res.string.push_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { if (it.length <= 80) title = it }, label = { Text(stringResource(Res.string.push_title_field)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(body, { if (it.length <= 400) body = it }, label = { Text(stringResource(Res.string.push_body)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickDate = true }) { Text(stringResource(Res.string.push_date) + ": " + ar(at.day) + "/" + ar(at.month.ordinal + 1) + "/" + ar(at.year)) }
                    OutlinedButton(onClick = { pickTime = true }) { Text(stringResource(Res.string.push_time) + ": " + clock(at.hour, at.minute)) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("none", "daily", "weekly").forEach { r ->
                        FilterChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(repeatLabel(r)) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.push_active), modifier = Modifier.weight(1f))
                    Switch(active, { active = it })
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(initial.copy(title = title.trim(), body = body.trim(), repeat = repeat, active = active, sendAtMs = at.toInstant(zone).toEpochMilliseconds()))
            }) { Text(stringResource(Res.string.push_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.account_delete_cancel)) } },
    )
    if (pickDate) {
        val utcMidnight = LocalDateTime(at.date, LocalTime(0, 0)).toInstant(TimeZone.UTC).toEpochMilliseconds()
        val state = rememberDatePickerState(initialSelectedDateMillis = utcMidnight)
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val d = Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.UTC).date
                        at = LocalDateTime(d, at.time)
                    }
                    pickDate = false
                }) { Text(stringResource(Res.string.push_save)) }
            },
        ) { DatePicker(state) }
    }
    if (pickTime) {
        val state = rememberTimePickerState(initialHour = at.hour, initialMinute = at.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            text = { TimePicker(state) },
            confirmButton = { TextButton(onClick = { at = LocalDateTime(at.date, LocalTime(state.hour, state.minute)); pickTime = false }) { Text(stringResource(Res.string.push_save)) } },
        )
    }
}

@Composable
private fun repeatLabel(r: String) = stringResource(
    when (r) {
        "daily" -> Res.string.push_repeat_daily
        "weekly" -> Res.string.push_repeat_weekly
        else -> Res.string.push_repeat_none
    },
)

private fun clock(h: Int, m: Int): String {
    val h12 = if (h % 12 == 0) 12 else h % 12
    return ar(h12) + ":" + ar(m).padStart(2, '٠') + (if (h < 12) " ص" else " م")
}

private fun formatAt(ms: Long, zone: TimeZone): String {
    val t = Instant.fromEpochMilliseconds(ms).toLocalDateTime(zone)
    return ar(t.day) + "/" + ar(t.month.ordinal + 1) + "/" + ar(t.year) + " " + clock(t.hour, t.minute)
}
