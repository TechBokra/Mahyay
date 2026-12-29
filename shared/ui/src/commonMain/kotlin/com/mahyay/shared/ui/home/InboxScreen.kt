package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.inbox.Inbox
import com.mahyay.core.domain.inbox.Inbox.pruned
import com.mahyay.core.domain.inbox.InboxItem
import com.mahyay.core.domain.inbox.InboxState
import com.mahyay.core.domain.tracking.FirestoreRest
import com.mahyay.shared.ui.res.*
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.time.Clock
import kotlin.time.Instant

private const val PREF_INBOX_NEWS = "content.inbox"
private const val PREF_INBOX_STATE = "inbox.state"
/** يكتبها DailyReminders في أندرويد. */
private const val PREF_INBOX_LOCAL = "inbox.local"
/** يصفّره AnnouncementsService عند وصول إعلان، فيُجلب فوراً. */
private const val PREF_INBOX_CHECKED_AT = "content.inbox.checkedAt"
/** أول مرة عرف فيها هذا الجهاز الصندوق. */
private const val PREF_INBOX_SINCE = "inbox.since"
private const val CHECK_SECONDS = 15 * 60L

internal object InboxStore {
    /** يزيد مع كل تغيير، فيتحدّث الجرس حيث كان. */
    var version by mutableIntStateOf(0)

    fun state(p: MahyayPlatform): InboxState = Inbox.state(p.readPref(PREF_INBOX_STATE)) ?: InboxState()
    fun save(p: MahyayPlatform, s: InboxState) { p.writePref(PREF_INBOX_STATE, Inbox.encode(s)); version++ }
    fun items(p: MahyayPlatform): List<InboxItem> =
        Inbox.visible(Inbox.decode(p.readPref(PREF_INBOX_NEWS)), Inbox.decode(p.readPref(PREF_INBOX_LOCAL)), state(p), Clock.System.now().toEpochMilliseconds())
    fun unread(p: MahyayPlatform): Int = state(p).read.let { r -> items(p).count { it.id !in r } }
}

/** إعلانات الإدارة المرسلة: قراءة عامة لمستند واحد كل ربع ساعة على الأكثر. */
internal suspend fun refreshInbox(platform: MahyayPlatform, force: Boolean = false) {
    val now = Clock.System.now().epochSeconds
    val last = platform.readPref(PREF_INBOX_CHECKED_AT)?.toLongOrNull() ?: 0L
    val since = platform.readPref(PREF_INBOX_SINCE)?.toLongOrNull() ?: (now * 1000).also { platform.writePref(PREF_INBOX_SINCE, it.toString()) }
    if (!force && now - last in 0 until CHECK_SECONDS) return
    platform.writePref(PREF_INBOX_CHECKED_AT, now.toString())
    val raw = runCatching { platform.fetchText(FirestoreRest.INBOX_URL) }.getOrNull()?.let(FirestoreRest::adhkarCatalog) ?: return
    val news = Inbox.decode(raw)
    platform.writePref(PREF_INBOX_NEWS, Inbox.encode(news))
    val ids = news.map { it.id }.toSet()
    val state = InboxStore.state(platform).pruned(ids + Inbox.decode(platform.readPref(PREF_INBOX_LOCAL)).map { it.id })
    // من ثبّت التطبيق اليوم لا يُعدّ له ما أُرسل قبله جديداً.
    InboxStore.save(platform, state.copy(read = state.read + news.filter { it.at < since }.map { it.id }))
}

/** جرس الرئيسية بعدّاد غير المقروء. */
@Composable
internal fun InboxBell(platform: MahyayPlatform, tick: Int, onOpen: () -> Unit) {
    val unread = remember(tick, InboxStore.version) { InboxStore.unread(platform) }
    val scheme = MaterialTheme.colorScheme
    val desc = if (unread > 0) stringResource(Res.string.inbox_unread, unread) else stringResource(Res.string.inbox_title)
    IconButton(onClick = onOpen, modifier = Modifier.size(42.dp).semantics { contentDescription = desc }) {
        Box {
            Icon(painterResource(Res.drawable.ic_bell), null, tint = if (unread > 0) scheme.primary else scheme.onSurfaceVariant)
            if (unread > 0) Box(
                Modifier.align(Alignment.TopStart).offset(x = (-7).dp, y = (-6).dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(0xFFB3261E)).padding(horizontal = 5.dp),
            ) { Text(if (unread > 9) "+" + ar(9) else ar(unread), style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color.White) }
        }
    }
}

/** صندوق الإشعارات: كل إعلان وتذكير وصل خلال ٣٠ يوماً، مع حذف واحد أو الكل. الحذف على هذا الجهاز وحده. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InboxScreen(platform: MahyayPlatform, onBack: () -> Unit, onOpenSettings: () -> Unit, onOpen: (String) -> Unit) {
    val tick = platform.rememberResumeTick()
    LaunchedEffect(tick) { refreshInbox(platform, force = true) }
    val items = remember(tick, InboxStore.version) { InboxStore.items(platform) }
    // ما كان جديداً عند فتح الصفحة تبقى علامته ما دامت مفتوحة، ثم يُعدّ مقروءاً.
    var fresh by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(items) {
        val state = InboxStore.state(platform)
        val new = items.map { it.id }.filter { it !in state.read }
        if (new.isNotEmpty()) { fresh = fresh + new; InboxStore.save(platform, state.copy(read = state.read + new)) }
    }
    var confirm by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedOne = stringResource(Res.string.inbox_deleted)
    val undo = stringResource(Res.string.inbox_undo)
    fun delete(ids: Set<String>) {
        val before = InboxStore.state(platform)
        InboxStore.save(platform, before.copy(deleted = before.deleted + ids))
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(deletedOne, undo, duration = androidx.compose.material3.SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                val now = InboxStore.state(platform)
                InboxStore.save(platform, now.copy(deleted = now.deleted - ids))
            }
        }
    }
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.inbox_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
                actions = {
                    IconButton(onClick = onOpenSettings) { Icon(painterResource(Res.drawable.ic_settings), stringResource(Res.string.notif_title), tint = scheme.onSurfaceVariant) }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Box(Modifier.padding(inner)) {
            PageColumnNoInsets {
                if (items.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(top = 72.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconTile(Res.drawable.ic_bell, true, 72.dp)
                        Text(stringResource(Res.string.inbox_empty), style = type.titleMedium)
                        Text(stringResource(if (platform.isWeb) Res.string.inbox_empty_web else Res.string.inbox_empty_body), style = type.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        TextButton(onClick = onOpenSettings) { Text(stringResource(Res.string.notif_title)) }
                    }
                    return@PageColumnNoInsets
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.inbox_note), style = type.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { confirm = true }) { Text(stringResource(Res.string.inbox_delete_all), color = scheme.error) }
                }
                items.forEach { item ->
                    SectionCard(onClick = item.open?.let { target -> { onOpen(target) } }) {
                        Row {
                            IconTile(if (item.kind == InboxItem.REMINDER) Res.drawable.ic_clock else Res.drawable.ic_bell, item.kind != InboxItem.REMINDER)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item.id in fresh) {
                                        Box(Modifier.size(9.dp).clip(CircleShape).background(scheme.tertiary))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(item.title, style = type.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                if (item.body.isNotBlank()) Text(item.body, style = type.bodyMedium)
                                Text(inboxTime(platform, item.at), style = type.bodySmall, color = scheme.onSurfaceVariant)
                            }
                            val label = stringResource(Res.string.inbox_delete_one, item.title)
                            IconButton(onClick = { delete(setOf(item.id)) }) { Icon(painterResource(Res.drawable.ic_trash), label, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(Res.string.inbox_delete_all_title)) },
        text = { Text(stringResource(Res.string.inbox_delete_all_body)) },
        confirmButton = { TextButton(onClick = { confirm = false; delete(items.map { it.id }.toSet()) }) { Text(stringResource(Res.string.inbox_delete_all), color = scheme.error) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(Res.string.goals_cancel)) } },
    )
}

@Composable
private fun inboxTime(platform: MahyayPlatform, at: Long): String {
    val zone = platform.displayZone()
    val t = Instant.fromEpochMilliseconds(at)
    val d = t.toLocalDateTime(zone).date
    val months = stringArrayResource(Res.array.gregorian_months)
    val day = if (d == Clock.System.now().toLocalDateTime(zone).date) stringResource(Res.string.inbox_today) else ar(d.day) + " " + months.getOrElse(d.month.ordinal) { "" }
    return day + "، " + formatTime(t, zone)
}
