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
}
