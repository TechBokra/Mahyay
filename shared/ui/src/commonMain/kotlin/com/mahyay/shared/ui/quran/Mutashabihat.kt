package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.Mutashabihat
import com.mahyay.core.content.QuranText
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.muta_more
import com.mahyay.shared.ui.res.muta_repeats
import com.mahyay.shared.ui.res.muta_show_all
import com.mahyay.shared.ui.res.muta_source
import com.mahyay.shared.ui.res.muta_title
import com.mahyay.shared.ui.res.similar_title

private const val SHOWN = 6
private const val SIMILAR_MIN_SCORE = 70

/** متشابهات الآية: العبارات المتكررة ومواضعها، ثم الآيات القريبة اللفظ (الألفاظ المشتركة ملوّنة). لا شيء إن لم يوجد. */
@Composable
internal fun MutashabihatSection(text: QuranText, ref: AyahRef, names: List<String>, font: FontFamily, compact: Boolean = false) {
    val allPhrases = QuranData.phrases.loaded() ?: return
    val allSimilar = QuranData.similar.loaded() ?: return
    val phrases = allPhrases.of(ref).take(if (compact) 2 else 4)
    val similar = allSimilar.of(ref).filter { it.score >= SIMILAR_MIN_SCORE && it.ref != ref }.take(if (compact) 1 else 3)
    if (phrases.isEmpty() && similar.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    val quran = TextStyle(fontFamily = font, fontSize = 20.sp, lineHeight = 36.sp)
    fun label(r: AyahRef) = names.getOrElse(r.surah - 1) { "" } + " " + arabicDigits(r.ayah)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(Res.string.muta_title), style = MaterialTheme.typography.titleSmall, color = accent)
        phrases.forEach { p ->
            val own = p.occurrences[ref]?.firstOrNull() ?: p.range
            Text(buildAnnotatedString { withStyle(SpanStyle(color = accent)) { append(Mutashabihat.words(text, ref, own)) } }, style = quran)
            var all by remember(p.id) { mutableStateOf(false) }
            val others = p.occurrences.keys.filter { it != ref }.sortedWith(compareBy({ it.surah }, { it.ayah }))
            Text(stringResource(Res.string.muta_repeats, p.occurrences.size), style = MaterialTheme.typography.bodySmall)
            val shown = if (all) others else others.take(SHOWN)
            Text(shown.joinToString("، ") { label(it) } + if (!all && others.size > SHOWN) "، " + stringResource(Res.string.muta_more, others.size - SHOWN) else "", style = MaterialTheme.typography.bodyMedium)
            if (!all && others.size > SHOWN && !compact) TextButton(onClick = { all = true }) { Text(stringResource(Res.string.muta_show_all)) }
        }
        if (similar.isNotEmpty()) {
            Text(stringResource(Res.string.similar_title), style = MaterialTheme.typography.titleSmall, color = accent)
            similar.forEach { m ->
                val words = text.ayah(m.ref).text.split(' ')
                val inMatch = { i: Int -> m.words.any { (i + 1) in it } }
                Text(label(m.ref), style = MaterialTheme.typography.labelLarge)
                Text(
                    buildAnnotatedString {
                        words.forEachIndexed { i, w ->
                            if (i > 0) append(' ')
                            if (inMatch(i)) withStyle(SpanStyle(color = accent)) { append(w) } else append(w)
                        }
                    },
                    style = quran,
                )
            }
        }
        if (!compact) Text(stringResource(Res.string.muta_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
