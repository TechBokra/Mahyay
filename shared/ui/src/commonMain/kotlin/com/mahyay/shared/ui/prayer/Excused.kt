package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.tracking.ExcusedDays
import com.mahyay.shared.ui.res.*
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** على الجهاز وحده: لا يدخل أي مزامنة ولا يُرفع إلى الحساب. */
internal const val PREF_EXCUSED = "women.excused"
private const val PAST_DAYS = 14

/** أيام العذر، لمن اختارت «امرأة» وحدها. */
internal fun excusedDays(platform: MahyayPlatform): Set<LocalDate> =
    if (Who.get(platform) == Who.WOMAN) ExcusedDays.decode(platform.readPref(PREF_EXCUSED)) else emptySet()

/** مفتاح «يوم عذر» في سجل الصلاة، ومعه أيام الأسبوعين الماضيين لمن نسيت. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExcusedRow(platform: MahyayPlatform, today: LocalDate, days: Set<LocalDate>, onChange: (Set<LocalDate>) -> Unit) {
    var past by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    fun toggle(d: LocalDate) = ExcusedDays.toggle(days, d).also { platform.writePref(PREF_EXCUSED, ExcusedDays.encode(it)); onChange(it) }
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(scheme.surfaceContainerHigh).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val label = stringResource(Res.string.excused_today)
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Switch(checked = today in days, onCheckedChange = { toggle(today) }, modifier = Modifier.semantics { contentDescription = label })
        }
        if (today in days || past) Text(stringResource(Res.string.excused_body), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        if (past) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..PAST_DAYS).map { today.minus(it, DateTimeUnit.DAY) }.forEach { d ->
                FilterChip(selected = d in days, onClick = { toggle(d) }, label = { Text(ar(d.day) + "/" + ar(d.month.ordinal + 1)) })
            }
        }
        TextButton(onClick = { past = !past }) { Text(stringResource(if (past) Res.string.excused_hide else Res.string.excused_past)) }
    }
}
