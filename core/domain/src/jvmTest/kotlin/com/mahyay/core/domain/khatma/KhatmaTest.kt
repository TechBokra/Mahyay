package com.mahyay.core.domain.khatma

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KhatmaTest {
    private val start = LocalDate(2027, 2, 8)
    private val plan = KhatmaState(start, days = 30)

    @Test fun firstDayTargetIsCeilOfPagesOverDays() {
        val t = Khatma.today(plan, start)
        assertEquals(21, t.targetToday) // 604/30 → 20.13
        assertEquals((1..21).toList(), t.pages)
    }

    @Test fun lateReaderGetsRedistributedTarget() {
        val day11 = LocalDate(2027, 2, 18)
        val t = Khatma.today(plan, day11) // nothing read, 20 days left
        assertEquals(31, t.targetToday)
    }

    @Test fun readingTodayDoesNotShrinkTodaysTarget() {
        val s = Khatma.record(plan, start, 1..10)
        val t = Khatma.today(s, start)
        assertEquals(21, t.targetToday)
        assertEquals(11, t.leftToday)
        assertEquals((1..21).toList(), t.pages)
    }

    @Test fun duplicatesSameDayCountOnce() {
        val s = Khatma.record(Khatma.record(plan, start, 1..5), start, 3..7)
        assertEquals(7, Khatma.readTotal(s))
        assertEquals(8, Khatma.nextPage(s))
    }

    @Test fun twoKhatmasWrapAround() {
        val two = KhatmaState(start, days = 2, khatmas = 2)
        val s = Khatma.recordUpTo(two, start, 604)
        assertEquals(1, Khatma.nextPage(s))
        val t = Khatma.today(s, LocalDate(2027, 2, 9))
        assertEquals(604, t.targetToday)
        assertEquals(1, t.pages.first())
        val wrapped = Khatma.recordUpTo(s, LocalDate(2027, 2, 9), 3)
        assertEquals(607, Khatma.readTotal(wrapped))
    }

    @Test fun recordUpToWrapsPastEnd() {
        val s = Khatma.recordUpTo(Khatma.recordUpTo(KhatmaState(start, 30, 2), start, 600), LocalDate(2027, 2, 9), 2)
        assertEquals(606, Khatma.readTotal(s))
    }

    @Test fun finishedAfterAllPages() {
        val s = Khatma.recordUpTo(plan, start, 604)
        assertTrue(Khatma.today(s, start).finished)
        assertFalse(Khatma.today(plan, start).finished)
    }

    @Test fun beforeStartNoTarget() {
        assertEquals(0, Khatma.today(plan, LocalDate(2027, 2, 1)).targetToday)
    }

    @Test fun splitByPrayersCoversAllPages() {
        val parts = Khatma.splitByPrayers((1..21).toList())
        assertEquals(listOf(5, 4, 4, 4, 4), parts.map { it.size })
        assertEquals((1..21).toList(), parts.flatten())
    }

    @Test fun storeRoundTripAndCorruptInput() {
        val s = Khatma.record(plan, start, listOf(1, 2))
        assertEquals(s, KhatmaStore.decode(KhatmaStore.encode(s)))
        assertNull(KhatmaStore.decode("{oops"))
        assertNull(KhatmaStore.decode(null))
    }

    @Test fun ignoresOutOfRangePages() {
        assertEquals(plan, Khatma.record(plan, start, listOf(0, 605)))
    }

    @Test fun shamarlyPlanCounts521Pages() {
        val p = KhatmaState(start, days = 30, mushaf = MushafPages.SHAMARLY)
        val t = Khatma.today(p, start)
        assertEquals(18, t.targetToday) // 521/30 → 17.4
        assertEquals((1..18).toList(), t.pages)
        assertEquals(listOf(2, 19), listOf(t.pages.first(), t.pages.last()).map(p::label))
        val s = Khatma.recordUpTo(p, start, 521)
        assertTrue(Khatma.today(s, start).finished)
        assertEquals(p, Khatma.record(p, start, listOf(522)))
        assertEquals(s, KhatmaStore.decode(KhatmaStore.encode(s)))
    }

    /** التبديل في اليوم نفسه: الموضع يبقى، والصفحة المتشابهة الرقم في المصحفين لا تُهمل. */
    @Test fun movingToAnotherMushafKeepsPositionAndLog() {
        val read = Khatma.record(plan, start, 1..10)
        val s = Khatma.moveTo(read, MushafPages.SHAMARLY, 9)
        assertEquals(read.log, s.log)
        assertEquals(9, Khatma.readTotal(s))
        assertEquals(10, Khatma.nextPage(s))
        // الرجوع بلا قراءة: 10 لا 11 كما يقرّبها التحويل. وبعد قراءة صفحة: التحويل.
        assertEquals(10, Khatma.readTotal(Khatma.moveTo(s, MushafPages.MADANI, 11)))
        assertEquals(12, Khatma.readTotal(Khatma.moveTo(Khatma.record(s, start, listOf(10)), MushafPages.MADANI, 12)))
        val next = Khatma.record(s, start, listOf(10))
        assertEquals(10, Khatma.readTotal(next))
        assertEquals((1..10).toList() + 1010, next.log[start])
        val t = Khatma.today(s, start)
        val all = Khatma.recordToday(s, start)
        assertEquals(9 + t.leftToday, Khatma.readTotal(all))
        assertEquals(0, Khatma.today(all, start).leftToday)
    }

    @Test fun recordTodayIsTheRestOfTheWird() {
        val s = Khatma.recordToday(Khatma.record(plan, start, listOf(1, 2, 7)), start)
        assertEquals((1..21).toSet(), s.log[start].orEmpty().toSet())
    }

    /** خطة محفوظة من نسخة سابقة بلا مصحف: مصحف المدينة. */
    @Test fun oldPlansAreMadani() {
        val s = KhatmaStore.decode("""{"start":"2027-02-08","days":30,"khatmas":1,"log":{"2027-02-08":[1,2]}}""")!!
        assertEquals(604, s.totalPages)
        assertEquals(3, Khatma.nextPage(s))
    }
}
