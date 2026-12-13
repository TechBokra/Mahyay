package com.mahyay.core.domain

import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class DomainCoverageTest {
    @Test
    fun countryMethodsHaveUniqueCodes() {
        val codes = CountryMethodTable.entries.map { it.countryCode.uppercase() }
        assertEquals(codes.distinct(), codes)
    }

    @Test
    fun everyMappedCountryHasAPrimaryZoneThatMapsBack() {
        // Enumerate JVM zones through the public lookup, including countries without cities.
        val countries = ZoneId.getAvailableZoneIds().mapNotNull(TimeZoneCountry::countryFor).toSet()
        assertTrue(countries.containsAll(CountryMethodTable.entries.map { it.countryCode }))
        assertTrue("Missing Mauritania", "MR" in countries)
        for (country in countries) {
            val primary = requireNotNull(TimeZoneCountry.zoneFor(country)) { country }
            assertEquals(primary, country, TimeZoneCountry.countryFor(primary))
        }
    }

    @Test
    fun prayerTimesIncreaseStrictlyAcrossSeasonsAndMethods() {
        val dates = listOf(
            LocalDate(2026, 3, 20), LocalDate(2026, 6, 21),
            LocalDate(2026, 9, 23), LocalDate(2026, 12, 21),
        )
        val calculator = PrayerTimesCalculator()
        val pairs = Prayer.entries.zipWithNext()
        for (city in Cities.all) for (date in dates) for (method in CalcMethod.entries) {
            val settings = CalcSettings(countryCode = city.countryCode, method = method)
            val times = calculator.dayTimes(city.point, date, settings)
            for ((first, second) in pairs) {
                assertTrue(
                    "${city.id} $date $method: $first=${times[first]}, $second=${times[second]}",
                    times[first] < times[second],
                )
            }
        }
    }
}
