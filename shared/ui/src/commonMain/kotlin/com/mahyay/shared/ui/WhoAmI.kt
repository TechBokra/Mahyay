package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.ic_person
import com.mahyay.shared.ui.res.who_body
import com.mahyay.shared.ui.res.who_man
import com.mahyay.shared.ui.res.who_qada_switch
import com.mahyay.shared.ui.res.who_title
import com.mahyay.shared.ui.res.who_woman
import org.jetbrains.compose.resources.stringResource

/** «رجل» أو «امرأة»: على الجهاز وحده، لا يُرسل إلى الحساب ولا إلى الإحصاءات. فارغ = لم يُختر. */
internal const val PREF_WHO = "profile.who"
private const val PREF_QADA_SHOW = "qada.show"
private const val WOMAN = "woman"
private const val MAN = "man"

internal fun whoChosen(platform: MahyayPlatform): Boolean = !platform.readPref(PREF_WHO).isNullOrBlank()

/**
 * «قضاء رمضان» يظهر للنساء (قرار صاحب المنتج 2026-12-29). ويظهر لغيرهن إن فعّله (سفر أو مرض)،
 * أو كانت له خطة قضاء محفوظة من قبل فلا تختفي عنه.
 */
internal fun qadaVisible(platform: MahyayPlatform): Boolean =
    platform.readPref(PREF_WHO) == WOMAN || platform.readPref(PREF_QADA_SHOW) == "1" || !platform.readPref(PREF_QADA).isNullOrBlank()

/** اختيار «أنا»، ومعه للرجل مفتاح القضاء. [onChanged] ليعيد من حوله قراءة ما يظهر. */
@Composable
internal fun WhoRow(platform: MahyayPlatform, onChanged: () -> Unit = {}) {
    var who by remember { mutableStateOf(platform.readPref(PREF_WHO).orEmpty()) }
    var show by remember { mutableStateOf(platform.readPref(PREF_QADA_SHOW) == "1") }
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(Res.drawable.ic_person, false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.who_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(Res.string.who_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(MAN to Res.string.who_man, WOMAN to Res.string.who_woman).forEach { (v, label) ->
                    FilterChip(selected = who == v, onClick = { who = v; platform.writePref(PREF_WHO, v); onChanged() }, label = { Text(stringResource(label)) })
                }
            }
            if (who == MAN) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.who_qada_switch), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = show, onCheckedChange = { show = it; platform.writePref(PREF_QADA_SHOW, if (it) "1" else "0"); onChanged() })
            }
        }
    }
}
