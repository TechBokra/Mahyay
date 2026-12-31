package com.mahyay.core.domain

import com.mahyay.core.model.AdhanMode
import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.HijriDate
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class NextAdhanPlannerTest {
    private val zone = TimeZone.of("Africa/Cairo")
    private val cairo = GeoPoint(30.0444, 31.2357)
    private val settings = CalcSettings(countryCode = "EG")
    private val calc = PrayerTimesCalculator()
    private val timesFor = { d: LocalDate -> calc.dayTimes(cairo, d, settings) }
    private val today = LocalDate(2026, 12, 12)

    @Test
    fun sameDayWhenBeforeTheTime() {
        val isha = timesFor(today)[Prayer.ISHA]
        assertEquals(isha, NextAdhanPlanner.nextOccurrence(Prayer.ISHA, isha - 60.seconds, zone, timesFor))
    }

    @Test
    fun rollsToTomorrowAtOrAfterTheTime() {
        val isha = timesFor(today)[Prayer.ISHA]
        val atIsha = NextAdhanPlanner.nextOccurrence(Prayer.ISHA, isha, zone, timesFor)
        assertEquals(LocalDate(2026, 12, 13), atIsha.toLocalDateTime(zone).date)
        val after = NextAdhanPlanner.nextOccurrence(Prayer.ISHA, isha + 30.seconds, zone, timesFor)
        assertEquals(atIsha, after)
    }

    @Test
    fun planSkipsOffPrayersAndIsIdempotent() {
        val now = timesFor(today)[Prayer.DHUHR] + 5.minutes
        val modes = mapOf(Prayer.ASR to AdhanMode.OFF, Prayer.FAJR to AdhanMode.SILENT)
        val a = NextAdhanPlanner.plan(modes, now, zone, timesFor)
        val b = NextAdhanPlanner.plan(modes, now, zone, timesFor)
        assertEquals(a, b)
        assertEquals(setOf(Prayer.FAJR, Prayer.DHUHR, Prayer.MAGHRIB, Prayer.ISHA), a.keys)
        assertTrue(a.values.all { it > now })
        // الظهر فات قبل 5 دقائق، فخانته لغد
        assertEquals(LocalDate(2026, 12, 13), a.getValue(Prayer.DHUHR).toLocalDateTime(zone).date)
    }

    @Test(expected = IllegalArgumentException::class)
    fun sunriseHasNoAdhan() {
        NextAdhanPlanner.nextOccurrence(Prayer.SUNRISE, timesFor(today)[Prayer.FAJR], zone, timesFor)
    }

    /** نفس اللحظة في منطقة أخرى تعطي يوماً محلياً آخر؛ المخطِّط يعتمد المنطقة المعطاة. */
    @Test
    fun timeZoneChangeIsHandledByRecomputing() {
        val now = timesFor(today)[Prayer.ISHA] - 1.minutes
        val inCairo = NextAdhanPlanner.nextOccurrence(Prayer.ISHA, now, zone, timesFor)
        val inRiyadh = NextAdhanPlanner.nextOccurrence(Prayer.ISHA, now, TimeZone.of("Asia/Riyadh"), timesFor)
        assertTrue(inCairo > now)
        assertTrue(inRiyadh > now)
    }
}

class CountryTablesTest {
    @Test
    fun knownCountries() {
        assertEquals(CalcMethod.EGYPTIAN, CountryMethodTable.methodFor("EG"))
        assertEquals(CalcMethod.EGYPTIAN, CountryMethodTable.methodFor("eg"))
        assertEquals(CalcMethod.UMM_AL_QURA, CountryMethodTable.methodFor("SA"))
        assertEquals(CalcMethod.JORDAN, CountryMethodTable.methodFor("JO"))
    }

    @Test
    fun unknownFallsBackToMuslimWorldLeague() {
        assertEquals(CalcMethod.MUSLIM_WORLD_LEAGUE, CountryMethodTable.methodFor(null))
        assertEquals(CalcMethod.MUSLIM_WORLD_LEAGUE, CountryMethodTable.methodFor("FR"))
    }

    @Test
    fun countriesAreUniqueAndVerifiedSetIsExplicit() {
        val codes = CountryMethodTable.entries.map { it.countryCode }
        assertEquals(codes.size, codes.toSet().size)
        assertEquals(listOf("EG", "SA", "AE", "QA", "BH", "OM", "JO", "DZ", "PS"), CountryMethodTable.entries.filter { it.verified }.map { it.countryCode })
    }

    @Test
    fun timeZoneToCountry() {
        assertEquals("EG", TimeZoneCountry.countryFor("Africa/Cairo"))
        assertEquals("MA", TimeZoneCountry.countryFor("Africa/Casablanca"))
        assertNull(TimeZoneCountry.countryFor("Europe/Paris"))
        assertNull(TimeZoneCountry.countryFor(null))
    }

    /** لا Geocoder: كل دولة لها طريقة خاصة تُعرف من منطقتها الزمنية. */
    @Test
    fun everyTableCountryIsKnownFromItsTimeZone() {
        CountryMethodTable.entries.forEach { e ->
            assertEquals(e.countryCode, TimeZoneCountry.countryFor(TimeZoneCountry.zoneFor(e.countryCode)))
        }
    }

    @Test
    fun countryWithoutAnyRequest() {
        val cairo = com.mahyay.core.model.GeoPoint(30.05, 31.24)
        assertNull(CountryGuess.fallback("Africa/Cairo", cairo))
        assertEquals("EG", CountryGuess.fallback("Etc/UTC", cairo))
        assertNull(CountryGuess.fallback("Europe/Paris", com.mahyay.core.model.GeoPoint(48.85, 2.35)))
    }

    @Test
    fun everyTimeZoneCountryHasATableEntry() {
        val zones = listOf("Africa/Cairo", "Asia/Riyadh", "Asia/Dubai", "Asia/Amman", "Africa/Algiers", "Africa/Tunis")
        zones.forEach { assertTrue(it, CountryMethodTable.entryFor(TimeZoneCountry.countryFor(it)) != null) }
    }
}

class HijriTest {
    private val fake = HijriCalendar { d -> HijriDate(1448, 6, d.day.coerceIn(1, 30)) }

    @Test
    fun offsetShiftsByOneDay() {
        val d = LocalDate(2026, 12, 12)
        assertEquals(12, Hijri.forDate(fake, d, 0).day)
        assertEquals(13, Hijri.forDate(fake, d, 1).day)
        assertEquals(11, Hijri.forDate(fake, d, -1).day)
    }

    @Test(expected = IllegalArgumentException::class)
    fun offsetOutOfRangeIsRejected() {
        Hijri.forDate(fake, LocalDate(2026, 12, 12), 2)
    }

    @Test
    fun legacyMigrationFromFlutter() {
        assertEquals(LegacyHijriSetting.Migrated("EG", 0), LegacyHijriSetting.migrate("egypt"))
        assertEquals(LegacyHijriSetting.Migrated("MA", -1), LegacyHijriSetting.migrate("morocco"))
        assertEquals(LegacyHijriSetting.Migrated(null, 0), LegacyHijriSetting.migrate("world"))
        assertNull(LegacyHijriSetting.migrate(null))
        assertNull(LegacyHijriSetting.migrate("atlantis"))
    }

    @Test
    fun ramadanFlag() {
        assertTrue(HijriDate(1448, 9, 1).isRamadan)
        assertFalse(HijriDate(1448, 8, 30).isRamadan)
    }
}

class QiblaTest {
    @Test
    fun cairoFacesSouthEast() {
        val d = QiblaCalculator.direction(GeoPoint(30.0444, 31.2357))
        assertTrue("qibla=$d", abs(d - 136.0) < 2.0)
    }

    @Test
    fun relativeBearingIsNormalised() {
        assertEquals(0.0, QiblaCalculator.relativeBearing(136.0, 136.0), 1e-9)
        assertEquals(-170.0, QiblaCalculator.relativeBearing(10.0, 180.0), 1e-9)
        assertEquals(180.0, QiblaCalculator.relativeBearing(180.0, 0.0), 1e-9)
        assertEquals(-20.0, QiblaCalculator.relativeBearing(350.0, 10.0), 1e-9)
    }
}
