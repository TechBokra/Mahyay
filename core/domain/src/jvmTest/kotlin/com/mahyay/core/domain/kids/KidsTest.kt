package com.mahyay.core.domain.kids

import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.core.model.Prayer
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class KidsTest {
    private val day = LocalDate(2026, 12, 29) // ثلاثاء

    @Test
    fun aFullDayIsEightFrondsAndFruitful() {
        val s = KidsTask.ALL.fold(KidsState()) { a, t -> a.toggle(day, t) }
        assertEquals(Palm(day, Palm.FRONDS, true), s.palm(day, 5, false))
        assertEquals(0, KidsState().palm(day, 0, false).fronds)
    }

    @Test
    fun theAgreedPrayerTargetAllowsGradualStart() {
        val s = KidsState().agree(prayers = 2, daysPerWeek = 9, promise = "  نزهة ").toggle(day, KidsTask.DEED)
        assertTrue(s.palm(day, 2, false).fruitful)
        assertFalse(s.palm(day, 1, false).fruitful)
        assertFalse(KidsState().palm(day, 5, false).fruitful) // الصلوات ومعها عمل واحد على الأقل
        assertEquals(7, s.daysTarget)
        assertEquals("نزهة", s.promise)
    }

    @Test
    fun readingCountsOnceAndTogglesUndo() {
        val s = KidsState().toggle(day, KidsTask.QURAN)
        assertEquals(1, s.palm(day, 0, true).fronds)
        assertEquals(emptySet<String>(), s.toggle(day, KidsTask.QURAN).tasks(day))
    }

    @Test
    fun weekRunsSaturdayToFriday() {
        val w = KidsState.week(day)
        assertEquals(DayOfWeek.SATURDAY, w.first().dayOfWeek)
        assertTrue(day in w)
        assertEquals(LocalDate(2026, 12, 26), KidsState.week(LocalDate(2026, 12, 26)).first())
        assertEquals(LocalDate(2026, 12, 26), KidsState.week(LocalDate(2027, 1, 1)).first())
    }

    @Test
    fun oldDaysAreDroppedAndTheStateSurvivesStorage() {
        val s = KidsState(nick = "نور").toggle(LocalDate(2026, 1, 1), KidsTask.DEED).toggle(day, KidsTask.DEED)
        assertEquals(setOf(day), s.days.keys)
        assertEquals(s, KidsState.decode(KidsState.encode(s)))
        assertEquals(KidsState(), KidsState.decode("{bad"))
    }

    @Test
    fun aTapIsOnTimeUntilTheNextTimeBegins() {
        val at = { p: Prayer -> Instant.fromEpochSeconds(p.ordinal * 1000L) }
        fun t(p: Prayer, s: Long) = kidPrayerStatus(p, Instant.fromEpochSeconds(s), at)
        assertEquals(PrayerStatus.ON_TIME, t(Prayer.FAJR, 999))
        assertEquals(PrayerStatus.LATE, t(Prayer.FAJR, 1000)) // الشروق
        assertEquals(null, t(Prayer.ASR, 2999))
        assertEquals(PrayerStatus.ON_TIME, t(Prayer.ISHA, 90_000))
    }
}
