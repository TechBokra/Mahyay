package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.MadaniLayout
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.domain.hifz.MadinahIndex
import com.mahyay.core.domain.hifz.PageRange
import com.mahyay.core.domain.khatma.MushafPages
import com.mahyay.core.domain.hifz.AyahRef as HifzRef
import com.mahyay.core.domain.hifz.QuranIndex as HifzIndex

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
 * صفحات الطبعة المعروضة. موضع القراءة وعلامة الوقوف يُحفظان ويُزامنان بصفحات مصحف المدينة دائماً،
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
    /** فهرس الحفظ: أوجه المصحف نفسه. */
    abstract val hifz: HifzIndex
    abstract fun juzPage(juz: Int): Int

    object Madani : MushafBook(QuranIndex.pageCount) {
        override fun first(page: Int) = QuranIndex.pageRange(page).first
        override fun last(page: Int) = QuranIndex.pageRange(page).last
        override fun pageOf(ref: AyahRef) = QuranIndex.page(ref)
        override fun toMadani(page: Int) = page
        override fun fromMadani(page: Int) = page
        override val hifz: HifzIndex get() = MadinahIndex
        override fun juzPage(juz: Int) = juzStartPage(juz)
    }

    class Shamarly(val layout: MadaniLayout) : MushafBook(layout.pageCount) {
        override fun label(page: Int) = MushafPages.label(MushafPages.SHAMARLY, page)
        override fun first(page: Int) = layout.first(page)
        override fun last(page: Int) = layout.last(page)
        override fun pageOf(ref: AyahRef) = layout.pageOf(ref)
        override fun toMadani(page: Int) = QuranIndex.page(first(page))
        override fun fromMadani(page: Int) = pageOf(QuranIndex.pageRange(page).first)
        override val hifz: HifzIndex = object : HifzIndex by MadinahIndex {
            // صفحة كل آية مرة واحدة: المحرك يسأل عنها لكل آيات النطاق.
            private val pages by lazy {
                val out = HashMap<HifzRef, Int>()
                for (s in 1..QuranIndex.surahCount) for (a in 1..QuranIndex.ayahCount(s)) out[HifzRef(s, a)] = layout.pageOf(AyahRef(s, a))
                out
            }
            override fun page(of: HifzRef): Int = pages.getValue(of)
            override fun pageRange(page: Int) = PageRange(layout.first(page).let { HifzRef(it.surah, it.ayah) }, layout.last(page).let { HifzRef(it.surah, it.ayah) })
        }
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

/** عدد صفحات المصحف المختار، وهو ما تُحسب به الخطة والسجل. */
internal fun mushafPages(platform: MahyayPlatform): Int =
    if (loadEdition(platform) == MushafEdition.SHAMARLY) MushafPages.SHAMARLY else MushafPages.MADANI

/** يجهّز فتح المصحف على صفحة بعينها من [book]. */
internal fun openMushafPage(platform: MahyayPlatform, book: MushafBook, page: Int) {
    val madani = book.toMadani(page)
    platform.writePref(PREF_LAST_PAGE, madani.toString())
    if (book is MushafBook.Shamarly) ExactPage(platform, PREF_SHAMARLY_PAGE).write(madani, page)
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
