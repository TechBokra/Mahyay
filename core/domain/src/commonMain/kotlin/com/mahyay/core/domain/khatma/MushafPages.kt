package com.mahyay.core.domain.khatma

/**
 * صفحات المصحفين. الصفحة في السجلات (اليوم، والخطة، والحساب) رقم واحد يدل على مصحفها أيضاً:
 * المدينة 1..604 كما كانت، والشمرلي 1001..1521، فلا تختلط صفحة 20 هنا بصفحة 20 هناك عند الجمع.
 */
object MushafPages {
    const val MADANI = 604
    const val SHAMARLY = 521
    private const val SHAMARLY_BASE = 1000

    fun id(mushaf: Int, page: Int): Int = if (mushaf == SHAMARLY) SHAMARLY_BASE + page else page
    fun valid(id: Int): Boolean = id in 1..MADANI || id in SHAMARLY_BASE + 1..SHAMARLY_BASE + SHAMARLY

    /** الرقم المطبوع: الفاتحة في الشمرلي صفحة 2، وآخره 522. */
    fun label(mushaf: Int, page: Int): Int = if (mushaf == SHAMARLY) page + 1 else page
    fun ofLabel(mushaf: Int, label: Int): Int? = (if (mushaf == SHAMARLY) label - 1 else label).takeIf { it in 1..mushaf }
}
