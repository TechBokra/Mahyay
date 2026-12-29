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
import com.mahyay.shared.ui.res.who_body_adults
import com.mahyay.shared.ui.res.who_child
import com.mahyay.shared.ui.res.who_man
import com.mahyay.shared.ui.res.who_qada_switch
import com.mahyay.shared.ui.res.who_title
import com.mahyay.shared.ui.res.who_woman
import org.jetbrains.compose.resources.stringResource

/** «رجل» أو «امرأة» أو «طفل»: على الجهاز وحده، لا يُرسل إلى الحساب ولا إلى الإحصاءات. فارغ = لم يُختر. */
private const val PREF_WHO = "profile.who"
private const val PREF_QADA_SHOW = "qada.show"

internal object Who {
    const val MAN = "man"
    const val WOMAN = "woman"
    const val CHILD = "child"

    /** null = لم يُقرأ بعد. حالة Compose ليتبدّل التطبيق كله لحظة الاختيار. */
    private var state by mutableStateOf<String?>(null)

    fun get(platform: MahyayPlatform): String = state ?: platform.readPref(PREF_WHO).orEmpty().also { state = it }
    fun set(platform: MahyayPlatform, who: String) { platform.writePref(PREF_WHO, who); state = who }
}

/**
 * «قضاء رمضان» يظهر للنساء (قرار صاحب المنتج 2026-12-29). ويظهر لغيرهن إن فعّله (سفر أو مرض)،
 * أو كانت له خطة قضاء محفوظة من قبل فلا تختفي عنه. ولا يظهر في وضع الطفل.
 */
internal fun qadaVisible(platform: MahyayPlatform): Boolean = when (Who.get(platform)) {
    Who.WOMAN -> true
    Who.CHILD.takeIf { platform.kidsMode } -> false
    else -> platform.readPref(PREF_QADA_SHOW) == "1" || !platform.readPref(PREF_QADA).isNullOrBlank()
}

/** اختيار «أنا» في الإعدادات، ومعه للرجل مفتاح القضاء. */
@Composable
internal fun WhoRow(platform: MahyayPlatform) {
    val who = Who.get(platform)
    var show by remember { mutableStateOf(platform.readPref(PREF_QADA_SHOW) == "1") }
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(Res.drawable.ic_person, false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.who_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(if (platform.kidsMode) Res.string.who_body else Res.string.who_body_adults), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOfNotNull(Who.MAN to Res.string.who_man, Who.WOMAN to Res.string.who_woman, (Who.CHILD to Res.string.who_child).takeIf { platform.kidsMode }).forEach { (v, label) ->
                    FilterChip(selected = who == v, onClick = { Who.set(platform, v) }, label = { Text(stringResource(label)) })
                }
            }
            if (who == Who.MAN) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.who_qada_switch), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = show, onCheckedChange = { show = it; platform.writePref(PREF_QADA_SHOW, if (it) "1" else "0") })
            }
        }
    }
}
