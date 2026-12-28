package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.tracking.LocalNawafilLog
import com.mahyay.core.domain.tracking.NawafilContent
import com.mahyay.core.domain.tracking.NawafilItem
import com.mahyay.core.domain.tracking.NawafilType
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.nawafil_is_goal
import com.mahyay.shared.ui.res.nawafil_add_goal
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.nawafil_count_line
import com.mahyay.shared.ui.res.nawafil_done
import com.mahyay.shared.ui.res.nawafil_undo
import com.mahyay.shared.ui.res.nawafil_empty
import com.mahyay.shared.ui.res.nawafil_intro
import com.mahyay.shared.ui.res.nawafil_mark_done
import com.mahyay.shared.ui.res.nawafil_min_line
import com.mahyay.shared.ui.res.nawafil_points
import com.mahyay.shared.ui.res.nawafil_preferred_line
import com.mahyay.shared.ui.res.nawafil_rakaa_line
import com.mahyay.shared.ui.res.nawafil_save_failed
import com.mahyay.shared.ui.res.nawafil_tab_fasting
import com.mahyay.shared.ui.res.nawafil_tab_prayer
import com.mahyay.shared.ui.res.nawafil_tab_sadaqah
import com.mahyay.shared.ui.res.nawafil_tab_zikr
import com.mahyay.shared.ui.res.nawafil_time_line
import com.mahyay.shared.ui.res.nawafil_title
import com.mahyay.shared.ui.res.track_guest_note
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

internal const val PREF_NAWAFIL_LOG = "tracking.nawafil"

/** النوافل (تُقرأ مرة). أدلتها من الملف المضمّن المراجَع بالكتاب والرقم. */
internal object NawafilCache {
    var content: NawafilContent? = null

    @OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
    /** آخر نسخة جُلبت من لوحة الإدارة إن كانت صالحة، وإلا الملف المضمّن. */
    suspend fun load(platform: MahyayPlatform? = null): NawafilContent = content ?: run {
        val bundled = Res.readBytes("files/nawafil/nawafil.json").decodeToString()
        val remote = platform?.readPref(PREF_REMOTE_NAWAFIL)?.let { r ->
            runCatching { NawafilContent.parse(com.mahyay.core.domain.tracking.FirestoreRest.withReviewedEvidence(bundled, r)) }.getOrNull()?.takeIf { it.items.isNotEmpty() }
        }
        (remote ?: NawafilContent.parse(bundled)).also { content = it }
    }
}

private val TABS: List<Pair<NawafilType, StringResource>> = listOf(
    NawafilType.PRAYER to Res.string.nawafil_tab_prayer,
    NawafilType.FASTING to Res.string.nawafil_tab_fasting,
    NawafilType.SADAQAH to Res.string.nawafil_tab_sadaqah,
    NawafilType.ZIKR to Res.string.nawafil_tab_zikr,
)

/** النوافل كما في 1.3.1: أربعة أقسام، وكل عنصر يُنجز مرة في اليوم، ويمكن التراجع عنه في يومه. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NawafilScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier, embedded: Boolean = false) {
    val account = platform.account
    val user by account.user.collectAsState()
    val scope = rememberCoroutineScope()
    val date = remember { khatmaDate(platform) }
    var content by remember { mutableStateOf(NawafilCache.content) }
    LaunchedEffect(Unit) { if (content == null) content = NawafilCache.load(platform) }
    var tab by remember { mutableStateOf(NawafilType.PRAYER) }
    var done by remember { mutableStateOf(LocalNawafilLog.decode(platform.readPref(PREF_NAWAFIL_LOG)).done(date)) }
    var failed by remember { mutableStateOf(false) }
    // النوافل التي صارت أهدافاً (مربوطة بـ nawafil:<id>)، وما يُضاف الآن هدفاً.
    var goals by remember { mutableStateOf<List<com.mahyay.core.domain.tracking.Goal>>(emptyList()) }
    var asGoal by remember { mutableStateOf<NawafilItem?>(null) }
    var goalsReload by remember { mutableStateOf(0) }
    LaunchedEffect(user?.uid, goalsReload) {
        goals = if (user != null) account.loadGoals().orEmpty().filter { !it.isHidden && it.status == "active" && !it.expired(date) } else emptyList()
    }
    LaunchedEffect(user?.uid) {
        if (user != null) account.loadProfile()?.dailyRewards?.get(date)?.let { remote -> done = done + remote.filter { it.startsWith("nawafil_") } }
    }

    fun mark(item: NawafilItem, value: Boolean) {
        done = if (value) done + item.rewardId else done - item.rewardId
        failed = false
        scope.launch { failed = setNawafilDone(platform, date, item, value) is AccountResult.Failed }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = if (embedded) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!embedded) CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.nawafil_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.nawafil_intro), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TABS.forEach { (t, label) -> FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(stringResource(label)) }) }
                }
                if (failed) Text(stringResource(Res.string.nawafil_save_failed), color = MaterialTheme.colorScheme.error)
                if (user == null) Text(stringResource(Res.string.track_guest_note), style = MaterialTheme.typography.bodySmall)
                val c = content
                if (c == null) {
                    CircularProgressIndicator()
                } else {
                    val items = c.byType(tab)
                    if (items.isEmpty()) Text(stringResource(Res.string.nawafil_empty))
                    items.forEach { item ->
                        NawafilCard(
                            item, item.rewardId in done,
                            canAddGoal = user != null && goals.none { it.linksTo(item) },
                            isGoal = goals.any { it.linksTo(item) },
                            onAddGoal = { asGoal = item },
                            onUndo = { mark(item, false) },
                        ) { mark(item, true) }
                    }
                }
            }
        }
    }
    asGoal?.let { item ->
        NewGoalDialog(date, initialTitle = item.title, link = com.mahyay.core.domain.tracking.Goal.LINK_NAWAFIL_PREFIX + item.id, onDismiss = { asGoal = null }) { g ->
            asGoal = null
            scope.launch { account.createGoal(g); goalsReload++ }
        }
    }
}

@Composable
private fun NawafilCard(item: NawafilItem, isDone: Boolean, canAddGoal: Boolean = false, isGoal: Boolean = false, onAddGoal: () -> Unit = {}, onUndo: () -> Unit = {}, onDone: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            val small = MaterialTheme.typography.bodyMedium
            item.prayerTime?.takeIf { it.isNotBlank() }?.let { Text(stringResource(Res.string.nawafil_time_line, it), style = small) }
            item.timeDescription?.takeIf { it.isNotBlank() }?.let { Text(stringResource(Res.string.nawafil_time_line, it), style = small) }
            item.minimumCount?.let { Text(stringResource(Res.string.nawafil_min_line, rakaat(it)), style = small) }
            item.preferredCount?.let { Text(stringResource(Res.string.nawafil_preferred_line, rakaat(it)), style = small) }
            item.rakaaCount?.let { Text(stringResource(Res.string.nawafil_rakaa_line, arabicDigits(it)), style = small) }
            item.descriptionText?.takeIf { it.isNotBlank() }?.let { Text(it.trim(), style = small) }
            item.exampleText?.takeIf { it.isNotBlank() }?.let { Text("«${it.trim()}»", style = small) }
            item.repetitionCount?.let { Text(stringResource(Res.string.nawafil_count_line, arabicDigits(it)), style = small) }
            if (item.evidence.isNotBlank()) {
                Text(item.evidence.trim(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isDone) {
                    Text(stringResource(Res.string.nawafil_done), color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = onUndo) { Text(stringResource(Res.string.nawafil_undo)) }
                } else {
                    Button(onClick = onDone) { Text(stringResource(Res.string.nawafil_mark_done)) }
                }
                if (item.points > 0) Text(stringResource(Res.string.nawafil_points, arabicDigits(item.points)), style = MaterialTheme.typography.bodySmall)
            }
            if (canAddGoal) TextButton(onClick = onAddGoal) { Text(stringResource(Res.string.nawafil_add_goal)) }
            if (isGoal) Text(stringResource(Res.string.nawafil_is_goal), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
        }
    }
}
