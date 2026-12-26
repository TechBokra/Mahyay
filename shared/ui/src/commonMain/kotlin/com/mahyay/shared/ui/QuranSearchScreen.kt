package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.QuranSearch
import com.mahyay.core.content.QuranText
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.quran_search_hint
import com.mahyay.shared.ui.res.mushaf_page_word
import com.mahyay.shared.ui.res.quran_search_more
import com.mahyay.shared.ui.res.quran_search_none
import com.mahyay.shared.ui.res.quran_search_result
import com.mahyay.shared.ui.res.quran_search_surahs
import com.mahyay.shared.ui.res.quran_search_title
import com.mahyay.shared.ui.res.surah_names
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringArrayResource

private object QuranSearchCache {
    var search: QuranSearch? = null
    var text: QuranText? = null
}

/**
 * البحث في المصحف بالكلمة (على نص Tanzil الإملائي، فتُكتب الكلمة كما يكتبها الناس) وباسم السورة.
 * النتيجة تُعرض بالنص العثماني، ولمستها تفتح صفحتها في المصحف.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranSearchScreen(platform: MahyayPlatform, onBack: () -> Unit, onOpenMushaf: () -> Unit, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    var ready by remember { mutableStateOf(QuranSearchCache.search != null) }
    LaunchedEffect(Unit) {
        if (QuranSearchCache.search == null) {
            withContext(Dispatchers.Default) {
                QuranSearchCache.search = QuranSearch.parse(Res.readBytes("files/quran/quran-simple-clean.txt").decodeToString())
                QuranSearchCache.text = QuranText.parse(Res.readBytes("files/quran/quran-uthmani.txt").decodeToString())
            }
            ready = true
        }
    }
    val names = stringArrayResource(Res.array.surah_names)
    // تأخير قصير بعد آخر حرف حتى لا يُبحث مع كل ضغطة.
    var settled by remember { mutableStateOf("") }
    LaunchedEffect(query) { delay(250); settled = query }
    val result = remember(settled, ready) { if (ready) QuranSearchCache.search!!.search(settled) else null }
    val surahHits = remember(settled) {
        val q = QuranSearch.normalize(settled).trim()
        if (q.length < 2) emptyList() else names.withIndex().filter { QuranSearch.normalize(it.value).contains(q) }.map { it.index + 1 }
    }
    fun openPage(page: Int) {
        platform.writePref(PREF_LAST_PAGE, page.toString())
        platform.writePref(PREF_MUSHAF_DIRECT, "1")
        onOpenMushaf()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(Res.string.quran_search_title)) }, navigationIcon = { BackPill(onClick = onBack) }) },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val w = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            item {
                OutlinedTextField(query, { query = it }, modifier = w, singleLine = true, placeholder = { Text(stringResource(Res.string.quran_search_hint)) })
            }
            if (!ready) item { CircularProgressIndicator() }
            if (surahHits.isNotEmpty()) {
                item { Text(stringResource(Res.string.quran_search_surahs), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = w) }
                items(surahHits) { s ->
                    Card(onClick = { openPage(QuranIndex.page(AyahRef(s, 1))) }, modifier = w) {
                        Text(names[s - 1], style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(14.dp))
                    }
                }
            }
            val r = result
            if (r != null && QuranSearch.normalize(settled).trim().length >= 2) {
                item {
                    Text(
                        if (r.total == 0) stringResource(Res.string.quran_search_none) else stringResource(Res.string.quran_search_result, r.total),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = w,
                    )
                }
                items(r.refs) { ref ->
                    val page = remember(ref) { QuranIndex.page(ref) }
                    Card(modifier = w.clickable { openPage(page) }) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                names.getOrElse(ref.surah - 1) { "" } + " — " + arabicDigits(ref.ayah) + " — " + stringResource(Res.string.mushaf_page_word) + " " + arabicDigits(page),
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                            )
                            QuranSearchCache.text?.let { Text(it.ayah(ref).text, style = MaterialTheme.typography.bodyLarge) }
                        }
                    }
                }
                if (r.total > r.refs.size) item { Text(stringResource(Res.string.quran_search_more, r.refs.size), style = MaterialTheme.typography.bodySmall, modifier = w) }
            }
        }
    }
}
