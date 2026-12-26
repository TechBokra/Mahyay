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
import com.mahyay.shared.ui.res.goals_link_khatma_option
import com.mahyay.shared.ui.res.goals_custom_days
import com.mahyay.shared.ui.res.goals_times_month
import com.mahyay.shared.ui.res.goals_times_week
import com.mahyay.shared.ui.res.goals_period_custom
import com.mahyay.shared.ui.res.goals_period_month
import com.mahyay.shared.ui.res.goals_period_week
import com.mahyay.shared.ui.res.goals_period_day
import com.mahyay.shared.ui.res.goals_type_repeat
import com.mahyay.shared.ui.res.goals_until
import com.mahyay.shared.ui.res.goals_expired
import com.mahyay.shared.ui.res.goals_month_line
import com.mahyay.shared.ui.res.goals_week_line
import com.mahyay.shared.ui.res.goals_linked_nawafil
import com.mahyay.shared.ui.res.goals_linked_khatma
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
import com.mahyay.shared.ui.res.goals_type_target
import com.mahyay.shared.ui.res.goals_unit
import kotlinx.coroutines.launch
import kotlinx.datetime.plus

/** أهداف 1.3.1 (في الحساب فقط، كما في 1.3.1). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier, embedded: Boolean = false) {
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
        goals = account.loadGoals()?.let { syncLinkedGoals(platform, it, today) }
        failed = goals == null
    }
    fun act(block: suspend () -> Unit) = scope.launch { block(); reload++ }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = if (embedded) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!embedded) CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.goals_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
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
                        goals!!.filter { !it.isHidden && it.status == "active" }.sortedBy { it.expired(today) }.forEach { g ->
                            GoalCard(
                                g, today,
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
    if (adding) NewGoalDialog(today, onDismiss = { adding = false }) { g -> adding = false; act { account.createGoal(g) } }
}

/**
 * الأهداف المربوطة تُنجز وحدها: «ورد القراءة» حين تبلغ صفحات اليوم مقدار الهدف، والنافلة حين تُسجَّل اليوم.
 * يكتب الإنجاز في الحساب مرة واحدة ويعيد القائمة محدّثة.
 */
internal suspend fun syncLinkedGoals(platform: MahyayPlatform, goals: List<Goal>, today: kotlinx.datetime.LocalDate): List<Goal> {
    val khatma = khatmaToday(platform)
    val nawafilDone = com.mahyay.core.domain.tracking.LocalNawafilLog.decode(platform.readPref(PREF_NAWAFIL_LOG)).done(today)
    return goals.map { g ->
        val link = g.effectiveLink ?: return@map g
        if (g.isHidden || g.status != "active" || g.doneOn(today) || g.expired(today)) return@map g
        val reached = when {
            link == Goal.LINK_KHATMA -> khatma != null && khatma.readToday > 0 && khatma.readToday >= minOf(g.targetAmount, khatma.targetToday.coerceAtLeast(1))
            link.startsWith(Goal.LINK_NAWAFIL_PREFIX) -> "nawafil_" + link.removePrefix(Goal.LINK_NAWAFIL_PREFIX) in nawafilDone
            else -> false
        }
        if (reached && platform.account.setGoalDone(g.id, today, true) is com.mahyay.core.domain.account.AccountResult.Ok) g.copy(completedDays = g.completedDays + today) else g
    }
}

@Composable
private fun linkLabel(link: String?): String? = when {
    link == null -> null
    link == Goal.LINK_KHATMA -> stringResource(Res.string.goals_linked_khatma)
    link.startsWith(Goal.LINK_NAWAFIL_PREFIX) -> stringResource(Res.string.goals_linked_nawafil)
    else -> null
}

@Composable
private fun periodLine(g: Goal, today: kotlinx.datetime.LocalDate): String = when (g.period) {
    Goal.PERIOD_WEEK -> stringResource(Res.string.goals_week_line, g.doneInPeriod(today), g.timesPerPeriod)
    Goal.PERIOD_MONTH -> stringResource(Res.string.goals_month_line, g.doneInPeriod(today), g.timesPerPeriod)
    else -> stringResource(Res.string.goals_days_done, g.completedDays.size)
}

@Composable
private fun GoalCard(g: Goal, today: kotlinx.datetime.LocalDate, onDone: (Boolean) -> Unit, onProgress: (Int) -> Unit, onHide: () -> Unit) {
    val doneToday = g.doneOn(today)
    val link = g.effectiveLink
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${g.icon} ${g.title}", style = MaterialTheme.typography.titleMedium)
            linkLabel(link)?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary) }
            g.endDate?.let {
                Text(
                    if (g.expired(today)) stringResource(Res.string.goals_expired) else stringResource(Res.string.goals_until, ar(it.day) + "/" + ar(it.month.ordinal + 1)),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (g.isDaily) {
                if (g.unit.isNotBlank() || g.targetAmount > 1) Text(stringResource(Res.string.goals_target_line, g.targetAmount, g.unit), style = MaterialTheme.typography.bodySmall)
                if (g.period != Goal.PERIOD_DAY) {
                    LinearProgressIndicator(progress = { (g.doneInPeriod(today).toFloat() / g.timesPerPeriod).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // المربوط يُنجز تلقائياً، ويبقى للمستخدم أن يعلّمه يدوياً إن عمله خارج التطبيق.
                    Checkbox(checked = doneToday, enabled = !g.expired(today), onCheckedChange = onDone)
                    Text(stringResource(Res.string.goals_done_today), modifier = Modifier.weight(1f))
                    Text(periodLine(g, today), style = MaterialTheme.typography.labelMedium)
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun NewGoalDialog(
    today: kotlinx.datetime.LocalDate,
    initialTitle: String = "",
    link: String? = null,
    onDismiss: () -> Unit,
    onSave: (NewGoal) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var type by remember { mutableStateOf(Goal.TYPE_DAILY) }
    var amount by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }
    // الدورة: يومي، أسبوعي، شهري، أو لمدة محددة (يومي حتى تاريخ).
    var period by remember { mutableStateOf("day") }
    var times by remember { mutableStateOf("3") }
    var days by remember { mutableStateOf("30") }
    var linkKhatma by remember { mutableStateOf(false) }
    val n = amount.toIntOrNull()
    val t = times.toIntOrNull()
    val d = days.toIntOrNull()
    val valid = title.isNotBlank() && n != null && n >= 1 &&
        (period !in setOf(Goal.PERIOD_WEEK, Goal.PERIOD_MONTH) || (t != null && t >= 1)) &&
        (period != "custom" || (d != null && d in 1..3650))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.goals_add)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text(stringResource(Res.string.goals_new_title)) }, singleLine = true)
                if (link == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == Goal.TYPE_DAILY, onClick = { type = Goal.TYPE_DAILY }, label = { Text(stringResource(Res.string.goals_type_repeat)) })
                        FilterChip(selected = type == Goal.TYPE_TARGET, onClick = { type = Goal.TYPE_TARGET }, label = { Text(stringResource(Res.string.goals_type_target)) })
                    }
                }
                if (type == Goal.TYPE_DAILY) {
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "day" to Res.string.goals_period_day, "week" to Res.string.goals_period_week,
                            "month" to Res.string.goals_period_month, "custom" to Res.string.goals_period_custom,
                        ).forEach { (p, label) -> FilterChip(selected = period == p, onClick = { period = p }, label = { Text(stringResource(label)) }) }
                    }
                    if (period == "week" || period == "month") {
                        OutlinedTextField(times, { v -> times = v.filter { it.isDigit() }.take(2) },
                            label = { Text(stringResource(if (period == "week") Res.string.goals_times_week else Res.string.goals_times_month)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    }
                    if (period == "custom") {
                        OutlinedTextField(days, { v -> days = v.filter { it.isDigit() }.take(4) }, label = { Text(stringResource(Res.string.goals_custom_days)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    }
                    if (link == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = linkKhatma, onCheckedChange = { linkKhatma = it })
                            Text(stringResource(Res.string.goals_link_khatma_option), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                OutlinedTextField(amount, { v -> amount = v.filter { it.isDigit() }.take(6) }, label = { Text(stringResource(Res.string.goals_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(unit, { unit = it }, label = { Text(stringResource(Res.string.goals_unit)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val p = if (type == Goal.TYPE_TARGET || period == "custom") Goal.PERIOD_DAY else period
                onSave(
                    NewGoal(
                        title.trim(), if (link != null) "🌙" else "🎯", type, n!!, unit.trim(),
                        period = p,
                        timesPerPeriod = if (p == Goal.PERIOD_DAY) 1 else t!!,
                        link = link ?: if (linkKhatma && type == Goal.TYPE_DAILY) Goal.LINK_KHATMA else null,
                        endDate = if (period == "custom" && type == Goal.TYPE_DAILY) today.plus(d!! - 1, kotlinx.datetime.DateTimeUnit.DAY) else null,
                    ),
                )
            }) { Text(stringResource(Res.string.goals_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.goals_cancel)) } },
    )
}
