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
}
