package com.mahyay.core.domain.fasting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QadaPlanTest {
    private fun scheduler(days: Set<kotlinx.datetime.DayOfWeek>) = FastingScheduler(fixtureCalendar, settings = FastingSettings(automaticDays = days))

    @Test fun remainingDropsAsDaysAreFasted() {
        val plan = QadaPlan(total = 3).markDone(dateAt(-5))
        assertEquals(2, plan.remaining)
        assertEquals(scheduler(setOf(kotlinx.datetime.DayOfWeek.MONDAY, kotlinx.datetime.DayOfWeek.THURSDAY)).makeup(dateAt(0), MakeupDays.Count(2)).dates,
            plan.schedule(::scheduler, dateAt(0)).dates)
        assertEquals(3, plan.unmark(dateAt(-5)).remaining)
    }

    @Test fun roundTripsAndIgnoresBadInput() {
        val plan = QadaPlan(total = 5, weekdays = setOf(1, 4)).markDone(dateAt(1))
        assertEquals(plan, QadaPlan.decode(QadaPlan.encode(plan)))
        assertNull(QadaPlan.decode("{"))
        assertNull(QadaPlan.decode(null))
    }
}
