package com.mahyay.core.domain.tracking

import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrayerTrackingTest {
    private val d = LocalDate(2027, 2, 10)

    @Test fun firstRecordGivesLegacyPoints() {
        assertEquals(15, PrayerTracking.record(d, Prayer.FAJR, PrayerStatus.EARLY, emptyMap())!!.pointsToAdd)
        assertEquals(10, PrayerTracking.record(d, Prayer.FAJR, PrayerStatus.ON_TIME, emptyMap())!!.pointsToAdd)
        assertEquals(5, PrayerTracking.record(d, Prayer.FAJR, PrayerStatus.LATE, emptyMap())!!.pointsToAdd)
        assertEquals(0, PrayerTracking.record(d, Prayer.FAJR, PrayerStatus.MISSED, emptyMap())!!.pointsToAdd)
    }

    @Test fun changingStatusGivesNoPointsAndRecountsCompleted() {
        val r = PrayerTracking.record(d, Prayer.FAJR, PrayerStatus.MISSED, mapOf("fajr" to PrayerStatus.EARLY, "dhuhr" to PrayerStatus.LATE))!!
        assertEquals(0, r.pointsToAdd)
        assertEquals(1, r.completedToday)
    }

    @Test fun sameStatusIsNoOpAndSunriseIgnored() {
        assertNull(PrayerTracking.record(d, Prayer.FAJR, PrayerStatus.EARLY, mapOf("fajr" to PrayerStatus.EARLY)))
        assertNull(PrayerTracking.record(d, Prayer.SUNRISE, PrayerStatus.EARLY, emptyMap()))
    }

    @Test fun streakMatchesLegacyRules() {
        val days = setOf(LocalDate(2027, 2, 8), LocalDate(2027, 2, 9), LocalDate(2027, 2, 6))
        assertEquals(2, Streak.calculate(days, LocalDate(2027, 2, 10)))
        assertEquals(2, Streak.calculate(days, LocalDate(2027, 2, 9)))
        assertEquals(0, Streak.calculate(days, LocalDate(2027, 2, 11)))
        assertEquals(0, Streak.calculate(emptySet(), d))
    }

    @Test fun localLogRoundTrip() {
        val log = LocalPrayerLog().with(PrayerTracking.record(d, Prayer.ASR, PrayerStatus.ON_TIME, emptyMap())!!)
        assertEquals(mapOf("asr" to PrayerStatus.ON_TIME), LocalPrayerLog.decode(LocalPrayerLog.encode(log)).statuses(d))
        assertEquals(LocalPrayerLog(), LocalPrayerLog.decode("{bad"))
    }
}

class ActivityDaysTest {
    @Test fun extractsLegacyActivity() {
        val doc = kotlinx.serialization.json.Json.parseToJsonElement(
            """{"dailyQuran":{"2027-02-01":[1]},"dailyAzkar":{"2027-02-02":["x"]},
               "weeklyPrayers":{"2027-02-03":{"completed":2,"total":5},"2027-02-04":{"completed":0,"total":5}},
               "dailyRewards":{"2027-02-05":["y"]}}""",
        ) as kotlinx.serialization.json.JsonObject
        assertEquals(setOf(1, 2, 3, 5), ActivityDays.from(doc).map { it.day }.toSet())
        assertEquals("1448-09", hijriMonthKey(1448, 9))
    }
}
