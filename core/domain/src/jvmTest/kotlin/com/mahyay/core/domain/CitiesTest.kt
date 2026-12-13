package com.mahyay.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CitiesTest {
    @Test
    fun idsAreUnique() {
        val ids = Cities.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun allEgyptianGovernorateCapitalsArePresent() {
        assertEquals(27, Cities.all.count { it.countryCode == "EG" })
    }

    @Test
    fun coordinatesFallInsideTheirRegion() {
        // صندوق تقريبي يحيط بالوطن العربي: يلتقط خطأ قلب خط الطول والعرض أو الإشارة.
        Cities.all.forEach {
            assertTrue(it.id, it.point.latitude in 10.0..38.0)
            assertTrue(it.id, it.point.longitude in -18.0..60.0)
        }
        // مصر داخل حدودها التقريبية
        Cities.all.filter { it.countryCode == "EG" }.forEach {
            assertTrue(it.id, it.point.latitude in 22.0..31.7 && it.point.longitude in 24.7..35.0)
        }
    }

    @Test
    fun searchIgnoresHamzaAndTaaMarbuta() {
        assertEquals("eg-alexandria", Cities.search("الاسكندريه").single().id)
        assertEquals("jo-amman", Cities.search("عمان").first { it.countryCode == "JO" }.id)
        assertEquals(Cities.all.size, Cities.search("  ").size)
    }

    @Test
    fun everyCityCountryResolvesAMethod() {
        Cities.all.forEach { CountryMethodTable.methodFor(it.countryCode) }
    }

    @Test
    fun nearestCity() {
        // شرق القاهرة (نحو 29 كم من مركزها): أقرب مدينة القاهرة
        assertEquals("eg-cairo", Cities.nearest(com.mahyay.core.model.GeoPoint(30.054, 31.537))?.id)
        // وسط الصحراء الغربية: لا مدينة على بعد 50 كم
        assertEquals(null, Cities.nearest(com.mahyay.core.model.GeoPoint(26.0, 27.5)))
        val d = Cities.distanceKm(com.mahyay.core.model.GeoPoint(30.0444, 31.2357), com.mahyay.core.model.GeoPoint(31.2001, 29.9187))
        assertTrue("cairo-alex=$d", d in 175.0..185.0)
    }
}

class CityZoneTest {
    @org.junit.Test
    fun everyCityHasItsCountryZone() {
        Cities.all.forEach { c ->
            org.junit.Assert.assertNotNull("no zone for ${c.id}", TimeZoneCountry.zoneFor(c.countryCode))
        }
        org.junit.Assert.assertEquals("Asia/Riyadh", TimeZoneCountry.zoneFor("SA"))
        org.junit.Assert.assertEquals("Africa/Cairo", TimeZoneCountry.zoneFor("eg"))
    }
}
