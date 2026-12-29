package com.mahyay.shared.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.report_body
import com.mahyay.shared.ui.res.report_correction
import com.mahyay.shared.ui.res.report_email_note
import com.mahyay.shared.ui.res.report_email_send
import com.mahyay.shared.ui.res.report_failed
import com.mahyay.shared.ui.res.report_image_add
import com.mahyay.shared.ui.res.report_image_change
import com.mahyay.shared.ui.res.report_image_description
import com.mahyay.shared.ui.res.report_image_failed
import com.mahyay.shared.ui.res.report_image_remove
import com.mahyay.shared.ui.res.report_intro
import com.mahyay.shared.ui.res.report_place
import com.mahyay.shared.ui.res.report_problem
import com.mahyay.shared.ui.res.report_privacy
import com.mahyay.shared.ui.res.report_send
import com.mahyay.shared.ui.res.report_sending
import com.mahyay.shared.ui.res.report_sent
import com.mahyay.shared.ui.res.report_subject
import com.mahyay.shared.ui.res.report_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.io.encoding.Base64

/** البريد الرسمي للمشروع لبلاغات الأخطاء. */
private const val REPORT_EMAIL = "mahyay@tech-bokra.com"

/** ترميز نسبة مئوية لـ UTF-8 (لرابط mailto) بلا مكتبات منصّة. */
internal fun percentEncode(s: String): String = buildString {
    s.encodeToByteArray().forEach { b ->
        val c = b.toInt() and 0xFF
        if (c in 0x30..0x39 || c in 0x41..0x5A || c in 0x61..0x7A || c == 0x2D || c == 0x2E || c == 0x5F || c == 0x7E) append(c.toChar())
        else append('%').append("0123456789ABCDEF"[c shr 4]).append("0123456789ABCDEF"[c and 15])
    }
}

/**
 * الموضع الوحيد للإبلاغ عن خطأ في التطبيق (قرار صاحب المنتج 2026-12-26): أين الخطأ، وما هو، والتصحيح، وصورة.
 * المسجّل يرسل من داخل التطبيق إلى لوحة الإدارة. وبلا حساب (والويب) يُفتح بريد جاهز، لأن القواعد لا تقبل بلاغاً بلا حساب.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val user by platform.account.user.collectAsState()
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var place by rememberSaveable { mutableStateOf("") }
    var problem by rememberSaveable { mutableStateOf("") }
    var correction by rememberSaveable { mutableStateOf("") }
    var image by remember { mutableStateOf<String?>(null) }
    var imageFailed by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var sent by rememberSaveable { mutableStateOf(false) }
    val pick = platform.rememberImagePicker { image = it ?: image; imageFailed = it == null }
    val inApp = user != null
    val subject = stringResource(Res.string.report_subject, place.trim())
    val body = stringResource(Res.string.report_body, place.trim(), problem.trim(), correction.trim())

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.report_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (sent) {
                    Text(stringResource(Res.string.report_sent), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Button(onClick = onBack) { Text(stringResource(Res.string.back)) }
                    return@Column
                }
                Text(stringResource(Res.string.report_intro), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(place, { place = it.take(200) }, label = { Text(stringResource(Res.string.report_place)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(problem, { problem = it.take(2000) }, label = { Text(stringResource(Res.string.report_problem)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(correction, { correction = it.take(2000) }, label = { Text(stringResource(Res.string.report_correction)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                if (inApp && pick != null) {
                    val bitmap = remember(image) {
                        image?.let { url -> runCatching { Base64.decode(url.substringAfter(',')).decodeToImageBitmap() }.getOrNull() }
                    }
                    if (bitmap != null) Image(bitmap, stringResource(Res.string.report_image_description), modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { imageFailed = false; pick() }) {
                            Text(stringResource(if (image == null) Res.string.report_image_add else Res.string.report_image_change))
                        }
                        if (image != null) TextButton(onClick = { image = null }) { Text(stringResource(Res.string.report_image_remove)) }
                    }
                    if (imageFailed) Text(stringResource(Res.string.report_image_failed), color = MaterialTheme.colorScheme.error)
                }
                Text(
                    stringResource(if (inApp) Res.string.report_privacy else Res.string.report_email_note),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (failed) Text(stringResource(Res.string.report_failed), color = MaterialTheme.colorScheme.error)
                Button(
                    enabled = problem.isNotBlank() && !sending,
                    onClick = {
                        if (inApp) {
                            sending = true; failed = false
                            scope.launch {
                                val r = platform.account.sendReport(ErrorReport(place.trim(), problem.trim(), correction.trim(), image, platform.appVersion))
                                sending = false
                                if (r is AccountResult.Ok) sent = true else failed = true
                            }
                        } else {
                            runCatching { uri.openUri("mailto:$REPORT_EMAIL?subject=${percentEncode(subject)}&body=${percentEncode(body)}") }
                        }
                    },
                ) {
                    Text(stringResource(if (sending) Res.string.report_sending else if (inApp) Res.string.report_send else Res.string.report_email_send))
                }
            }
        }
    }
}
