package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.MadaniLayout
import com.mahyay.core.content.QuranIndex

/** كيف يُعرض المصحف. الاختيار على هذا الجهاز وحده. */
internal enum class MushafEdition { MADANI, SHAMARLY, FLOW }

/** النص المتصل أو الصفحة، من إصدارات سابقة: "0" = متصل. */
private const val PREF_MADANI = "mushaf.madani"
private const val PREF_EDITION = "mushaf.edition"

// لا تُكتب `when` بفرعين يقارنان نصين من مفتاحين: مترجم Kotlin/Wasm 2.2.20 يقرأ الأول وحده فيضيع الثاني على الويب.
internal fun loadEdition(platform: MahyayPlatform): MushafEdition {
    if (platform.readPref(PREF_MADANI) == "0") return MushafEdition.FLOW
    val shamarly = platform.readPref(PREF_EDITION) == "shamarly"
    return if (shamarly) MushafEdition.SHAMARLY else MushafEdition.MADANI
}

internal fun saveEdition(platform: MahyayPlatform, edition: MushafEdition) {
    platform.writePref(PREF_MADANI, if (edition == MushafEdition.FLOW) "0" else "1")
    if (edition != MushafEdition.FLOW) platform.writePref(PREF_EDITION, if (edition == MushafEdition.SHAMARLY) "shamarly" else "")
}

/**
 * صفحات الطبعة المعروضة. ما يُحفظ ويُزامن (آخر صفحة، علامة الوقوف، الورد) يبقى بصفحات مصحف المدينة دائماً،
 * فلا يتغير شيء إن بدّل القارئ الطبعة أو فتح من جهاز آخر.
 */
internal abstract class MushafBook(val count: Int) {
    /** الرقم المعروض للصفحة. */
    open fun label(page: Int): Int = page
    fun pageOfLabel(label: Int): Int? = (1..count).firstOrNull { label(it) == label }
    abstract fun first(page: Int): AyahRef
    abstract fun last(page: Int): AyahRef
    abstract fun pageOf(ref: AyahRef): Int
    abstract fun toMadani(page: Int): Int
    abstract fun fromMadani(page: Int): Int
    /** صفحات مصحف المدينة التي تكتمل قراءتها بقراءة هذه الصفحة. */
    abstract fun completes(page: Int): List<Int>
    abstract fun juzPage(juz: Int): Int

    object Madani : MushafBook(QuranIndex.pageCount) {
        override fun first(page: Int) = QuranIndex.pageRange(page).first
        override fun last(page: Int) = QuranIndex.pageRange(page).last
        override fun pageOf(ref: AyahRef) = QuranIndex.page(ref)
        override fun toMadani(page: Int) = page
        override fun fromMadani(page: Int) = page
        override fun completes(page: Int) = listOf(page)
        override fun juzPage(juz: Int) = juzStartPage(juz)
    }

    class Shamarly(val layout: MadaniLayout) : MushafBook(layout.pageCount) {
        private val done = (1..QuranIndex.pageCount).groupBy { layout.pageOfEnd(QuranIndex.pageRange(it).last) }
        // الفاتحة في المطبوع المتداول صفحة 2، وآخره 522.
        override fun label(page: Int) = page + 1
        override fun first(page: Int) = layout.first(page)
        override fun last(page: Int) = layout.last(page)
        override fun pageOf(ref: AyahRef) = layout.pageOf(ref)
        override fun toMadani(page: Int) = QuranIndex.page(first(page))
        override fun fromMadani(page: Int) = pageOf(QuranIndex.pageRange(page).first)
        override fun completes(page: Int) = done[page].orEmpty()
        override fun juzPage(juz: Int) = pageOf(QuranIndex.juzStart(juz))
    }
}

/** طبعة القارئ، لأرقام الصفحات في الفهرس والبحث. حتى تُحمَّل الشمرلي: مصحف المدينة. [tick] يعيد القراءة بعد الرجوع. */
@Composable
internal fun readerBook(platform: MahyayPlatform, tick: Any? = Unit): MushafBook {
    val edition = remember(tick) { loadEdition(platform) }
    val layout = if (edition == MushafEdition.SHAMARLY) QuranData.shamarly.loaded() else null
    return remember(layout) { layout?.let { MushafBook.Shamarly(it) } ?: MushafBook.Madani }
}

/** يجهّز فتح المصحف على صفحة هذه الآية في أي طبعة. */
internal fun openMushafAt(platform: MahyayPlatform, ref: AyahRef) {
    platform.writePref(PREF_LAST_PAGE, QuranIndex.page(ref).toString())
    platform.writePref(PREF_TARGET, "${ref.surah}:${ref.ayah}")
    platform.writePref(PREF_MUSHAF_DIRECT, "1")
}

/** الصفحة بالضبط في الطبعة المعروضة، مقرونة بصفحة المدينة التي حُفظت معها: إن تغيّرت تلك من مكان آخر سقطت هذه. */
internal class ExactPage(private val platform: MahyayPlatform, private val key: String) {
    fun write(madani: Int?, page: Int?) = platform.writePref(key, if (madani == null || page == null) "" else "$madani:$page")
    fun read(madani: Int, book: MushafBook): Int =
        platform.readPref(key)?.split(':')?.takeIf { it.size == 2 && it[0].toIntOrNull() == madani }?.get(1)?.toIntOrNull()
            ?.takeIf { it in 1..book.count } ?: book.fromMadani(madani)
}

internal const val PREF_SHAMARLY_PAGE = "mushaf.shamarly.page"
internal const val PREF_SHAMARLY_BOOKMARK = "mushaf.shamarly.bookmark"
