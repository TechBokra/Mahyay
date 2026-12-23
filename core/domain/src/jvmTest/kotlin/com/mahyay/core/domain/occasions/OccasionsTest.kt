package com.mahyay.core.domain.occasions

import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.model.HijriDate
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OccasionsTest {
    // تقويم تجريبي: كل شهر 30 يوماً بدءاً من 2027-01-01 = 1/1/1449.
    private val epoch = LocalDate(2027, 1, 1)
    private val cal = HijriCalendar { d ->
        val n = (d.toEpochDays() - epoch.toEpochDays()).toInt().let { if (it < 0) it + 360 * 10 else it }
        HijriDate(1449 + n / 360, (n % 360) / 30 + 1, n % 30 + 1)
    }

    @Test fun restAndLocalRoundTrip() {
        val rest = """{"documents":[
          {"name":"p/occasions/a1","fields":{"name":{"stringValue":"عرفة"},"description":{"stringValue":"و"},"hijriDay":{"integerValue":"9"},"hijriMonth":{"integerValue":"12"}}},
          {"name":"p/occasions/b2","fields":{"name":{"stringValue":"شهر"},"description":{"stringValue":""},"hijriMonth":{"integerValue":"9"},"evidence":{"stringValue":"نص"},"evidenceSource":{"stringValue":"مسلم 1"}}},
          {"name":"p/occasions/c3","fields":{"name":{"stringValue":""},"hijriMonth":{"integerValue":"1"}}}
        ]}"""
        val list = Occasions.fromRest(rest)
        assertEquals(listOf("a1", "b2"), list.map { it.id })
        assertNull(list[1].hijriDay)
        assertEquals(list, Occasions.parse(Occasions.encode(list)))
    }

    @Test fun upcomingOrdersByDaysLeftAndWholeMonthStartsOnDayOne() {
        val a = Occasion("a", "تاسع", "", 9, 1)
        val b = Occasion("b", "شهر صفر", "", null, 2)
        val up = Occasions.upcoming(listOf(b, a), epoch, cal, 0)
        assertEquals(listOf("a", "b"), up.map { it.occasion.id })
        assertEquals(8, up[0].daysLeft)
        assertEquals(30, up[1].daysLeft)
        assertEquals(listOf(b), Occasions.on(listOf(a, b), 2, 1))
    }

    @Test fun seedCandidatesSkipExistingAndFlagSimilar() {
        val seed = listOf(
            Occasion("s1", "يوم عَرَفة", "", 9, 12),
            Occasion("s2", "عيد الفطر", "", 1, 10),
            Occasion("s3", "غزوة أحد", "", null, 10),
            Occasion("s4", "تاسوعاء", "", 9, 1),
        )
        val existing = listOf(
            Occasion("a", "يوم عرفة", "", 9, 12),
            Occasion("b", "عيد الفطر المبارك", "", 1, 10),
            Occasion("c", "صيام التاسع", "", 9, 1),
        )
        val c = Occasions.seedCandidates(seed, existing)
        assertEquals(listOf("s2", "s3", "s4"), c.map { it.occasion.id })
        assertEquals(listOf(true, false, true), c.map { it.likelyDuplicate })
    }
}

