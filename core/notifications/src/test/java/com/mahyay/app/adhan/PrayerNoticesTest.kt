package com.mahyay.app.adhan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant

class PrayerNoticesTest {
    /** كل صلاة لها نص بتخريجه في الملف المضمّن. */
    @Test fun every_prayer_has_a_sourced_text() {
        val raw = File("../../shared/ui/src/commonMain/composeResources/files/prayers/sunan.json").readText()
        for (p in AdhanPrayer.entries) {
            val text = PrayerEntryText.pick(raw, p)!!
            assertTrue("$p", "رواه" in text && "رقم" in text)
        }
    }

    @Test fun broken_or_empty_content_gives_nothing() {
        assertNull(PrayerEntryText.pick(null, AdhanPrayer.ASR))
        assertNull(PrayerEntryText.pick("{", AdhanPrayer.ASR))
        assertNull(PrayerEntryText.pick("""{"sunan":{},"fadl":{"asr":" "}}""", AdhanPrayer.ASR))
    }

    private val day = Instant.parse("2026-12-31T00:00:00Z")
    private val hours = mapOf(AdhanPrayer.FAJR to 5L, AdhanPrayer.DHUHR to 12L, AdhanPrayer.ASR to 15L, AdhanPrayer.MAGHRIB to 17L, AdhanPrayer.ISHA to 18L)
    private fun adhan(p: AdhanPrayer, after: Instant): Instant =
        generateSequence(day.minusSeconds(86400)) { it.plusSeconds(86400) }.map { it.plusSeconds(hours.getValue(p) * 3600) }.first { it.isAfter(after) }
    private fun next(t: String) = AfterPrayerReminder.next(Instant.parse(t), 25, ::adhan)

    @Test fun reminder_follows_the_prayer_even_when_scheduled_after_the_adhan() {
        assertEquals(AdhanPrayer.ASR to Instant.parse("2026-12-31T15:25:00Z"), next("2026-12-31T14:00:00Z"))
        assertEquals(AdhanPrayer.ASR to Instant.parse("2026-12-31T15:25:00Z"), next("2026-12-31T15:10:00Z"))
        assertEquals(AdhanPrayer.MAGHRIB to Instant.parse("2026-12-31T17:25:00Z"), next("2026-12-31T15:25:01Z"))
        assertEquals(AdhanPrayer.FAJR to Instant.parse("2027-01-01T05:25:00Z"), next("2026-12-31T20:00:00Z"))
    }

    @Test fun minutes_fall_back_to_the_default() {
        assertEquals(15L, AfterPrayerReminder.minutes("15"))
        for (bad in listOf(null, "", "x", "0", "500")) assertEquals(25L, AfterPrayerReminder.minutes(bad))
    }
}
