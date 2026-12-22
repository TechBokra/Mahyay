package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.core.domain.tracking.NewGoal
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.goals_add
import com.mahyay.shared.ui.res.goals_amount
import com.mahyay.shared.ui.res.goals_cancel
import com.mahyay.shared.ui.res.goals_days_done
import com.mahyay.shared.ui.res.goals_done_today
import com.mahyay.shared.ui.res.goals_failed
import com.mahyay.shared.ui.res.goals_hide
import com.mahyay.shared.ui.res.goals_minus
import com.mahyay.shared.ui.res.goals_new_title
import com.mahyay.shared.ui.res.goals_plus
import com.mahyay.shared.ui.res.goals_progress
import com.mahyay.shared.ui.res.goals_save
import com.mahyay.shared.ui.res.goals_sign_in
import com.mahyay.shared.ui.res.goals_target_line
import com.mahyay.shared.ui.res.goals_title
import com.mahyay.shared.ui.res.goals_type_daily
import com.mahyay.shared.ui.res.goals_type_target
import com.mahyay.shared.ui.res.goals_unit
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** أهداف 1.3.1 (في الحساب فقط، كما في 1.3.1). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val account = platform.account
    val user by account.user.collectAsState()
    val scope = rememberCoroutineScope()
    val today = remember { khatmaDate(platform) }
    var goals by remember { mutableStateOf<List<Goal>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    LaunchedEffect(user?.uid, reload) {
        if (user == null) return@LaunchedEffect
        failed = false
        goals = account.loadGoals()
        failed = goals == null
    }
    fun act(block: suspend () -> Unit) = scope.launch { block(); reload++ }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.goals_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    user == null -> Text(stringResource(Res.string.goals_sign_in))
                    failed -> Text(stringResource(Res.string.goals_failed))
                    goals == null -> CircularProgressIndicator()
                    else -> {
                        Button(onClick = { adding = true }) { Text(stringResource(Res.string.goals_add)) }
                        goals!!.filter { !it.isHidden && it.status == "active" }.forEach { g ->
                            GoalCard(
                                g, today.let { g.doneOn(it) },
                                onDone = { done ->
                                    goals = goals!!.map { if (it.id == g.id) it.copy(completedDays = if (done) it.completedDays + today else it.completedDays - today) else it }
                                    act { account.setGoalDone(g.id, today, done) }
                                },
                                onProgress = { p ->
                                    goals = goals!!.map { if (it.id == g.id) it.copy(currentProgress = p) else it }
                                    act { account.setGoalProgress(g.id, p) }
                                },
                                onHide = { act { account.hideGoal(g.id) } },
                            )
                        }
                    }
                }
            }
        }
    }
    if (adding) NewGoalDialog(onDismiss = { adding = false }) { g -> adding = false; act { account.createGoal(g) } }
}

@Composable
private fun GoalCard(g: Goal, doneToday: Boolean, onDone: (Boolean) -> Unit, onProgress: (Int) -> Unit, onHide: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${g.icon} ${g.title}", style = MaterialTheme.typography.titleMedium)
            if (g.isDaily) {
                Text(stringResource(Res.string.goals_target_line, g.targetAmount, g.unit), style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = doneToday, onCheckedChange = onDone)
                    Text(stringResource(Res.string.goals_done_today), modifier = Modifier.weight(1f))
                    Text(stringResource(Res.string.goals_days_done, g.completedDays.size), style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Text(stringResource(Res.string.goals_progress, g.currentProgress, g.targetAmount, g.unit))
                LinearProgressIndicator(progress = { (g.currentProgress.toFloat() / g.targetAmount).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = g.currentProgress > 0, onClick = { onProgress(g.currentProgress - 1) }) { Text(stringResource(Res.string.goals_minus)) }
                    OutlinedButton(onClick = { onProgress(g.currentProgress + 1) }) { Text(stringResource(Res.string.goals_plus)) }
                }
            }
            if (!g.isSystem) TextButton(onClick = onHide) { Text(stringResource(Res.string.goals_hide)) }
        }
    }
}

@Composable
private fun NewGoalDialog(onDismiss: () -> Unit, onSave: (NewGoal) -> Unit) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(Goal.TYPE_DAILY) }
    var amount by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }
    val n = amount.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.goals_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text(stringResource(Res.string.goals_new_title)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == Goal.TYPE_DAILY, onClick = { type = Goal.TYPE_DAILY }, label = { Text(stringResource(Res.string.goals_type_daily)) })
                    FilterChip(selected = type == Goal.TYPE_TARGET, onClick = { type = Goal.TYPE_TARGET }, label = { Text(stringResource(Res.string.goals_type_target)) })
                }
                OutlinedTextField(amount, { v -> amount = v.filter { it.isDigit() }.take(6) }, label = { Text(stringResource(Res.string.goals_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(unit, { unit = it }, label = { Text(stringResource(Res.string.goals_unit)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && n != null && n >= 1, onClick = {
                onSave(NewGoal(title.trim(), "🎯", type, n!!, unit.trim()))
            }) { Text(stringResource(Res.string.goals_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.goals_cancel)) } },
    )
}
