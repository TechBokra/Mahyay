package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.core.content.HadithCollection
import com.mahyay.core.content.HadithCollection.Origin
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.hadith_all
import com.mahyay.shared.ui.res.hadith_count
import com.mahyay.shared.ui.res.hadith_intro
import com.mahyay.shared.ui.res.hadith_origin_adhkar
import com.mahyay.shared.ui.res.hadith_origin_fadl
import com.mahyay.shared.ui.res.hadith_origin_nawafil
import com.mahyay.shared.ui.res.hadith_origin_occasions
import com.mahyay.shared.ui.res.hadith_origin_sunan
import com.mahyay.shared.ui.res.hadith_search
import com.mahyay.shared.ui.res.hadith_title
import com.mahyay.shared.ui.res.prayer_asr
import com.mahyay.shared.ui.res.prayer_dhuhr
import com.mahyay.shared.ui.res.prayer_fajr
import com.mahyay.shared.ui.res.prayer_isha
import com.mahyay.shared.ui.res.prayer_maghrib
import com.mahyay.shared.ui.res.sunnah_post
import com.mahyay.shared.ui.res.sunnah_pre
import org.jetbrains.compose.resources.StringResource

/** «الأحاديث الواردة في التطبيق»: نصوص التطبيق نفسها مجمّعة كما هي، مع موضع كل نص وبحث فيها. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithCollectionScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var items by remember { mutableStateOf<List<HadithCollection.Item>>(emptyList()) }
    LaunchedEffect(Unit) {
        suspend fun f(p: String) = runCatching { Res.readBytes("files/$p").decodeToString() }.getOrNull()
        items = HadithCollection.collect(f("prayers/sunan-1.3.1.json"), f("nawafil/nawafil-1.3.1.json"), f(APPROVED_OCCASIONS.removePrefix("files/")), f("adhkar/adhkar.json"))
    }
    var query by remember { mutableStateOf("") }
    var origin by remember { mutableStateOf<Origin?>(null) }
    val shown = remember(items, query, origin) { HadithCollection.filter(items, query).filter { origin == null || it.origin == origin } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(Res.string.hadith_title)) }, navigationIcon = { BackPill(onClick = onBack) }) },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Text(stringResource(Res.string.hadith_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth())
            }
            item {
                OutlinedTextField(query, { query = it }, singleLine = true, label = { Text(stringResource(Res.string.hadith_search)) }, modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth())
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                    item { FilterChip(origin == null, { origin = null }, label = { Text(stringResource(Res.string.hadith_all)) }) }
                    items(Origin.entries) { o -> FilterChip(origin == o, { origin = if (origin == o) null else o }, label = { Text(stringResource(originLabel(o))) }) }
                }
            }
            item {
                Text(stringResource(Res.string.hadith_count, ar(shown.size)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth())
            }
            items(shown) { h ->
                val place = stringResource(originLabel(h.origin)) + " — " + contextLabel(h)
                SectionCard(Modifier.widthIn(max = 640.dp)) {
                    Text(place, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                    Text(h.text, style = MaterialTheme.typography.bodyLarge, lineHeight = 30.sp)
                    h.source?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

private fun originLabel(o: Origin): StringResource = when (o) {
    Origin.PRAYER_FADL -> Res.string.hadith_origin_fadl
    Origin.SUNAN -> Res.string.hadith_origin_sunan
    Origin.NAWAFIL -> Res.string.hadith_origin_nawafil
    Origin.OCCASIONS -> Res.string.hadith_origin_occasions
    Origin.ADHKAR -> Res.string.hadith_origin_adhkar
}

@Composable
private fun contextLabel(h: HadithCollection.Item): String {
    fun prayer(k: String) = when (k) {
        "fajr" -> Res.string.prayer_fajr; "dhuhr" -> Res.string.prayer_dhuhr; "asr" -> Res.string.prayer_asr
        "maghrib" -> Res.string.prayer_maghrib; else -> Res.string.prayer_isha
    }
    return when (h.origin) {
        Origin.PRAYER_FADL -> stringResource(prayer(h.context))
        Origin.SUNAN -> {
            val (p, t) = h.context.split(':').let { it[0] to it.getOrElse(1) { "pre" } }
            stringResource(if (t == "post") Res.string.sunnah_post else Res.string.sunnah_pre, stringResource(prayer(p)))
        }
        else -> h.context
    }
}

/** قائمة المناسبات المعتمدة بأدلتها، مصدر أحاديث المناسبات في هذه الصفحة. */
private const val APPROVED_OCCASIONS = "files/occasions/occasions-approved.json"
