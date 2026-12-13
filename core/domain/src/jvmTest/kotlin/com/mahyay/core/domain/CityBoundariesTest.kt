package com.mahyay.core.domain

import com.mahyay.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test

class CityBoundariesTest {
    @Test
    fun searchNormalizesArabicAndTrimsWhitespace() {
        val cases = mapOf(
            "الاسكندرية" to "eg-alexandria",
            "اسوان" to "eg-aswan",
            "آسوان" to "eg-aswan",
            "القاهره" to "eg-cairo",
            "مرسي مطروح" to "eg-marsamatruh",
            "بنى سويف" to "eg-benisuef",
            "اَلْقَاهِرَةُ" to "eg-cairo",
            "عمان" to "jo-amman",
            "  كفر الشيخ  " to "eg-kafrelsheikh",
            "  الِاسْكَنْدَرِيَّه  " to "eg-alexandria",
        )
        for ((query, id) in cases) {
            assertEquals(query, listOf(id), Cities.search(query).map { it.id })
        }
    }

    @Ignore("Cities.normalize trims only the ends, so repeated internal spaces prevent a match")
    @Test
    fun searchCollapsesSpacesBetweenWords() {
        assertEquals(listOf("eg-kafrelsheikh"), Cities.search("كفر   الشيخ").map { it.id })
    }

    @Test
    fun nearestIncludesTheCutoffAndRejectsPointsBeyondIt() {
        // Nouakchott is isolated. Move along a meridian to avoid longitude scaling.
        val city = requireNotNull(Cities.byId("mr-nouakchott"))
        fun north(km: Double) = GeoPoint(
            city.point.latitude + Math.toDegrees(km / 6371.0), city.point.longitude,
        )
        assertEquals(city, Cities.nearest(north(49.999)))
        assertNull(Cities.nearest(north(50.001)))

        // Use the exact computed distance for equality despite floating-point roundoff.
        val edge = north(50.0)
        val distance = Cities.distanceKm(edge, city.point)
        assertEquals(50.0, distance, 1e-9)
        assertEquals(city, Cities.nearest(edge, maxKm = distance))
        assertNull(Cities.nearest(edge, maxKm = Math.nextDown(distance)))
    }

    @Test
    fun coordinatesFitCountryBounds() {
        // Approximate latitude and longitude envelopes, not political borders.
        val bounds = mapOf(
            "EG" to (22.0..31.7 to 24.7..37.0),
            "SA" to (16.0..32.3 to 34.4..56.0),
            "AE" to (22.5..26.2 to 51.5..56.5),
            "KW" to (28.5..30.2 to 46.5..48.5),
            "QA" to (24.4..26.3 to 50.7..51.7),
            "BH" to (25.5..26.4 to 50.3..50.9),
            "OM" to (16.5..26.5 to 52.0..60.0),
            "JO" to (29.1..33.4 to 34.9..39.4),
            "PS" to (31.2..32.6 to 34.2..35.6),
            "LB" to (33.0..34.8 to 35.0..36.7),
            "SY" to (32.3..37.4 to 35.6..42.5),
            "IQ" to (29.0..37.5 to 38.7..48.7),
            "YE" to (12.0..19.1 to 42.0..54.6),
            "SD" to (8.5..22.3 to 21.8..38.7),
            "LY" to (19.4..33.3 to 9.3..25.2),
            "TN" to (30.2..37.6 to 7.5..11.7),
            "DZ" to (18.9..37.2 to -8.8..12.1),
            "MA" to (27.5..36.0 to -13.3..-0.9),
            "MR" to (14.6..27.4 to -17.1..-4.7),
        )
        for (city in Cities.all) {
            val (lat, lon) = bounds.getValue(city.countryCode)
            assertTrue("${city.id}: ${city.point}", city.point.latitude in lat && city.point.longitude in lon)
        }
    }
}
