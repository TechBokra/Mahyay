package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.kids.KidsState
import com.mahyay.core.domain.kids.KidsTask
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.shared.ui.res.*
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random
import kotlin.time.Clock

internal const val PREF_KIDS_PIN = "kids.pin"
internal const val PIN_LENGTH = 4

/** أرقام لاتينية في التخزين ولو كتبها المستخدم بلوحة عربية. */
private fun digits(s: String): String = s.mapNotNull { c ->
    when (c) { in '0'..'9' -> c; in '٠'..'٩' -> '0' + (c - '٠'); in '۰'..'۹' -> '0' + (c - '۰'); else -> null }
}.joinToString("")

@Composable
internal fun PinField(value: String, label: String, onChange: (String) -> Unit) = OutlinedTextField(
    value, { onChange(digits(it).take(PIN_LENGTH)) }, label = { Text(label) }, singleLine = true,
    visualTransformation = PasswordVisualTransformation(),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth(),
)

/**
 * باب الوالدين: رقم سري إن وُضع، وإلا سؤال ضرب للكبار. حاجز للطفل الصغير لا حماية لبيانات حساسة.
 * من نسي الرقم يجيب السؤال فيُمسح الرقم القديم.
 */
@Composable
internal fun ParentGate(platform: MahyayPlatform, onOpen: () -> Unit) {
    val pin = remember { platform.readPref(PREF_KIDS_PIN).orEmpty() }
    var math by remember { mutableStateOf(pin.length != PIN_LENGTH) }
    var round by remember { mutableIntStateOf(0) }
    val (a, b) = remember(round) { Random.nextInt(12, 20) to Random.nextInt(6, 10) }
    var text by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    PageColumn {
        HubTitle(stringResource(Res.string.kids_gate_title), stringResource(if (math) Res.string.kids_settings_body else Res.string.kids_gate_pin))
        SectionCard {
            if (math) {
                Text(stringResource(Res.string.kids_gate_math, a, b), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    text, { text = digits(it).take(4) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            } else PinField(text, stringResource(Res.string.kids_gate_pin)) { text = it }
            if (wrong) Text(stringResource(Res.string.kids_gate_wrong), color = MaterialTheme.colorScheme.error)
            Button(
                enabled = text.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(50.dp),
                onClick = {
                    val ok = if (math) text.toIntOrNull() == a * b else text == pin
                    if (ok) {
                        if (math && pin.isNotEmpty()) platform.writePref(PREF_KIDS_PIN, "")
                        onOpen()
                    } else { wrong = true; text = ""; round++ }
                },
            ) { Text(stringResource(Res.string.kids_gate_enter)) }
            if (!math) TextButton(onClick = { math = true; text = ""; wrong = false }) { Text(stringResource(Res.string.kids_gate_forgot)) }
        }
    }
}

/** تقرير الأسبوع، واتفاق الأسبوع، والرقم السري، وإعدادات التطبيق. */
@Composable
internal fun KidsParentScreen(platform: MahyayPlatform, onOpenSettings: () -> Unit) {
    val date = remember { Clock.System.now().toLocalDateTime(platform.displayZone()).date }
    var state by remember { mutableStateOf(KidsState.decode(platform.readPref(PREF_KIDS))) }
    val log = remember { LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG)) }
    val type = MaterialTheme.typography
    PageColumn {
        HubTitle(stringResource(Res.string.kids_gate_title), stringResource(Res.string.kids_agreement_body))
        SectionCard {
            CardTitle(stringResource(Res.string.kids_report))
            val week = KidsState.week(date).filter { it <= date }
            val prayers = week.map { kidPrayers(log, it) }
            Text(stringResource(Res.string.kids_report_fruit, week.count { kidPalm(platform, state, log, it).fruitful }), style = type.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(Res.string.kids_report_prayers, prayers.sumOf { it.first }, prayers.sumOf { it.second }))
            Text(stringResource(Res.string.kids_report_quran, week.count { KidsTask.QURAN in state.tasks(it) || quranPagesToday(platform, it).isNotEmpty() }))
            Text(stringResource(Res.string.kids_report_adhkar, week.count { KidsTask.ADHKAR in state.tasks(it) }))
            Text(stringResource(Res.string.kids_report_deeds, week.count { KidsTask.DEED in state.tasks(it) }))
            Text(stringResource(Res.string.kids_report_note), style = type.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionCard {
            CardTitle(stringResource(Res.string.kids_agreement))
            var nick by remember { mutableStateOf(state.nick) }
            var prayers by remember { mutableIntStateOf(state.prayersTarget) }
            var days by remember { mutableIntStateOf(state.daysTarget) }
            var promise by remember { mutableStateOf(state.promise) }
            var note by remember { mutableStateOf(state.note) }
            var saved by remember { mutableStateOf(false) }
            OutlinedTextField(nick, { nick = it.take(KidsState.NICK_MAX); saved = false }, label = { Text(stringResource(Res.string.kids_nick)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Choice(stringResource(Res.string.kids_agree_prayers), 1..5, prayers) { prayers = it; saved = false }
            Choice(stringResource(Res.string.kids_agree_days), 3..7, days) { days = it; saved = false }
            OutlinedTextField(promise, { promise = it.take(KidsState.PROMISE_MAX); saved = false }, label = { Text(stringResource(Res.string.kids_agree_promise)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it.take(KidsState.PROMISE_MAX); saved = false }, label = { Text(stringResource(Res.string.kids_agree_note)) }, modifier = Modifier.fillMaxWidth())
            Button(modifier = Modifier.fillMaxWidth().height(50.dp), onClick = {
                state = state.agree(prayers, days, promise).copy(nick = nick.trim(), note = note.trim())
                platform.writePref(PREF_KIDS, KidsState.encode(state))
                saved = true
            }) { Text(stringResource(if (saved) Res.string.kids_saved else Res.string.kids_save)) }
        }
        SectionCard {
            var pin by remember { mutableStateOf("") }
            var saved by remember { mutableStateOf(false) }
            CardTitle(stringResource(Res.string.kids_pin_change))
            PinField(pin, stringResource(Res.string.kids_pin_new)) { pin = it; saved = false }
            Button(enabled = pin.length == PIN_LENGTH, onClick = { platform.writePref(PREF_KIDS_PIN, pin); pin = ""; saved = true }) {
                Text(stringResource(if (saved) Res.string.kids_saved else Res.string.kids_save))
            }
        }
        MoreSection(stringResource(Res.string.more_section_settings)) {
            MoreRow(Res.drawable.ic_settings, stringResource(Res.string.kids_settings), stringResource(Res.string.kids_settings_body), gold = true, onClick = onOpenSettings)
        }
    }
}

@Composable
internal fun Choice(label: String, range: IntRange, value: Int, onPick: (Int) -> Unit) {
    Text(label, style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        range.forEach { n -> FilterChip(selected = n == value, onClick = { onPick(n) }, label = { Text(ar(n)) }) }
    }
}
