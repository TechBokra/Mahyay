package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mahyay.core.content.MadaniLayout
import com.mahyay.core.content.MushafMarks
import com.mahyay.core.content.Mutashabihat
import com.mahyay.core.content.QuranSearch
import com.mahyay.core.content.QuranTafsir
import com.mahyay.core.content.QuranText
import com.mahyay.core.content.SimilarAyah
import com.mahyay.core.content.SurahInfo
import com.mahyay.shared.ui.res.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** آخر صفحة مفتوحة في المصحف. */
internal const val PREF_LAST_PAGE = "mushaf.page"
/** آية يفتح المصحف صفحتها "سورة:آية"، لمن يعرفها (الفهرس والبحث). تُستهلك عند الفتح. */
internal const val PREF_TARGET = "mushaf.target"
/** علامة الوقوف: صفحة يضعها القارئ بنفسه، مستقلة عن آخر صفحة فُتحت. */
internal const val PREF_BOOKMARK_PAGE = "mushaf.bookmark"

/** ملف مضمّن يُحلَّل مرة واحدة في الجلسة، خارج خيط الواجهة، مهما كثرت الشاشات التي تطلبه معاً. */
internal class Bundled<T : Any>(private val path: String, private val parse: (String) -> T) {
    private val lock = Mutex()

    /** null حتى يُحمَّل. حالة Compose، فتُعاد قراءتها وحدها حين يصل. */
    var value: T? by mutableStateOf(null)
        private set

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): T = value ?: lock.withLock {
        value ?: withContext(Dispatchers.Default) { parse(Res.readBytes("files/$path").decodeToString()) }.also { value = it }
    }

    /** للشاشات: يبدأ التحميل إن لم يبدأ، ويعيد القيمة حين تتوفر. */
    @Composable
    fun loaded(): T? {
        LaunchedEffect(this) { load() }
        return value
    }
}

/** بيانات المصحف كلها في موضع واحد. */
internal object QuranData {
    val text = Bundled("quran/quran-uthmani.txt", QuranText::parse)
    val madani = Bundled("quran/madani-lines.tsv", MadaniLayout::parse)
    val shamarly = Bundled("quran/shamarly-lines.tsv") { MadaniLayout.parse(it, MadaniLayout.SHAMARLY_PAGES) }
    val marks = Bundled("quran/quran-marks.tsv", MushafMarks::parse)
    val surahInfo = Bundled("quran/surah-info.jsonl", SurahInfo::parse)
    val search = Bundled("quran/quran-simple-clean.txt", QuranSearch::parse)
    val mukhtasar = Bundled("tafsir/mukhtasar-ar.jsonl") { QuranTafsir.parse(it) }
    val wajiz = Bundled("tafsir/wajiz-ar.jsonl") { QuranTafsir.parse(it, QuranTafsir.WAJIZ_SOURCE_ID) }
    val phrases = Bundled("quran/mutashabihat.json", Mutashabihat::parse)
    val similar = Bundled("quran/similar-ayah.json", SimilarAyah::parse)

    /** التفسير المختار في الجلسة: المختصر (الافتراضي) أو الوجيز. */
    var useWajiz by mutableStateOf(false)
}
