package com.mahyay.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.kids.KidsState
import com.mahyay.shared.ui.res.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private const val PREF_ONBOARDED = "onboard.done"

internal fun onboarded(platform: MahyayPlatform): Boolean = platform.readPref(PREF_ONBOARDED) == "1"

/**
 * أول فتح: من أنت؟ ثم الحساب (بفائدته) أو المتابعة ضيفاً. الطفل بلا حساب: كنية ورقم للوالد فقط.
 * كل ما هنا يُعدَّل من الإعدادات.
 */
@Composable
internal fun Onboarding(platform: MahyayPlatform, onDone: () -> Unit) {
    var step by rememberSaveable { mutableStateOf("who") }
    var chosen by rememberSaveable { mutableStateOf("") }
    val user by platform.account.user.collectAsState()
    fun finish() { platform.writePref(PREF_ONBOARDED, "1"); Who.set(platform, chosen); onDone() }
    // دخل بحسابه في هذه الخطوة: لا سؤال بعده.
    LaunchedEffect(user?.uid, step) { if ((step == "account" || step == "form") && user != null) finish() }
    platform.BackHandler(step != "who") { step = if (step == "form") "account" else "who" }

    Surface(color = MaterialTheme.colorScheme.background) {
        PageColumn {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.height(12.dp))
                MahyayLogo(if (step == "who") 120.dp else 72.dp)
            }
            when (step) {
                "who" -> {
                    Title(stringResource(Res.string.onb_who_title), stringResource(Res.string.onb_who_body))
                    WhoCard(Res.drawable.ic_person, stringResource(Res.string.who_man), stringResource(Res.string.onb_man_body), false) { chosen = Who.MAN; step = "account" }
                    WhoCard(Res.drawable.ic_heart, stringResource(Res.string.who_woman), stringResource(Res.string.onb_woman_body), false) { chosen = Who.WOMAN; step = "account" }
                    if (platform.kidsMode) WhoCard(Res.drawable.ic_palm, stringResource(Res.string.who_child), stringResource(Res.string.onb_child_body), true) { chosen = Who.CHILD; step = "child" }
                }
                "account" -> {
                    Title(stringResource(Res.string.onb_account_title), null)
                    SectionCard {
                        Benefit(Res.drawable.ic_check, stringResource(Res.string.onb_benefit_keep))
                        Benefit(Res.drawable.ic_target, stringResource(Res.string.onb_benefit_goals))
                        Benefit(Res.drawable.ic_clock, stringResource(Res.string.onb_benefit_old))
                        Benefit(Res.drawable.ic_info, stringResource(Res.string.onb_benefit_private))
                    }
                    if (platform.account.available) {
                        Button(onClick = { step = "form" }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(Res.string.onb_sign_in)) }
                    } else {
                        Text(stringResource(Res.string.account_unavailable), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = ::finish, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(Res.string.onb_guest)) }
                    Text(
                        stringResource(Res.string.onb_guest_note), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = { step = "who" }) { Text(stringResource(Res.string.back)) }
                }
                "form" -> {
                    // النموذج نفسه الذي في «حسابي»؛ نجاحه يُنهي البداية.
                    SignInForm(platform.account, intro = false)
                    TextButton(onClick = ::finish) { Text(stringResource(Res.string.onb_guest)) }
                }
                "child" -> {
                    var nick by rememberSaveable { mutableStateOf("") }
                    var pin by rememberSaveable { mutableStateOf("") }
                    Title(stringResource(Res.string.onb_child_title), stringResource(Res.string.onb_child_intro))
                    OutlinedTextField(nick, { nick = it.take(KidsState.NICK_MAX) }, label = { Text(stringResource(Res.string.kids_nick)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    PinField(pin, stringResource(Res.string.kids_pin_new)) { pin = it }
                    Text(stringResource(Res.string.onb_child_private), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        enabled = pin.isEmpty() || pin.length == PIN_LENGTH,
                        onClick = {
                            val kids = kidsPlatform(platform)
                            kids.writePref(PREF_KIDS, KidsState.encode(KidsState.decode(kids.readPref(PREF_KIDS)).copy(nick = nick.trim())))
                            if (pin.length == PIN_LENGTH) platform.writePref(PREF_KIDS_PIN, pin)
                            finish()
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text(stringResource(Res.string.onb_start)) }
                    TextButton(onClick = { step = "who" }) { Text(stringResource(Res.string.back)) }
                }
            }
        }
    }
}

@Composable
private fun Title(title: String, body: String?) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun WhoCard(icon: DrawableResource, title: String, body: String, gold: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(if (gold) 2.dp else 1.dp, if (gold) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, gold, 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Benefit(icon: DrawableResource, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
