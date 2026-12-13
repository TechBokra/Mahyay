package com.mahyay.app.adhan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyMappingTest {

    @Test
    fun legacyIdsMapToPrayers() {
        assertEquals(AdhanPrayer.FAJR, AdhanPrayer.fromLegacyId(100))
        assertEquals(AdhanPrayer.FAJR, AdhanPrayer.fromLegacyId(129))
        assertEquals(AdhanPrayer.DHUHR, AdhanPrayer.fromLegacyId(213))
        assertEquals(AdhanPrayer.ASR, AdhanPrayer.fromLegacyId(300))
        assertEquals(AdhanPrayer.MAGHRIB, AdhanPrayer.fromLegacyId(429))
        assertEquals(AdhanPrayer.ISHA, AdhanPrayer.fromLegacyId(507))
        assertEquals(AdhanPrayer.FAJR, AdhanPrayer.fromLegacyId(1))
        assertEquals(AdhanPrayer.ISHA, AdhanPrayer.fromLegacyId(5))
        assertNull(AdhanPrayer.fromLegacyId(9999))
        assertNull(AdhanPrayer.fromLegacyId(130))
    }

    @Test
    fun arabicNamesFromLegacyExtras() {
        assertEquals(AdhanPrayer.MAGHRIB, AdhanPrayer.fromArabicName("المغرب"))
        assertNull(AdhanPrayer.fromArabicName("الصلاة"))
    }

    @Test
    fun legacyIdListCoversEverything1_3_1Schedules() {
        val ids = LegacyMigration.legacyIds.toSet()
        for (base in listOf(100, 200, 300, 400, 500)) for (d in 0..29) assertTrue(base + d in ids)
        for (i in 1..10) assertTrue(i in ids)
        assertTrue(9999 in ids)
        // لا تقاطع مع خانات 2.0
        for (p in AdhanPrayer.entries) assertTrue(p.slotRequestCode !in ids)
    }

    @Test
    fun decodesFlutterDoubles() {
        assertEquals(30.0444, LegacyMigration.decodeFlutterDouble(LegacyMigration.FLUTTER_DOUBLE_PREFIX + "30.0444")!!, 1e-9)
        assertEquals(31.2357, LegacyMigration.decodeFlutterDouble(java.lang.Double.doubleToRawLongBits(31.2357))!!, 1e-9)
        assertEquals(29.5, LegacyMigration.decodeFlutterDouble(29.5f)!!, 1e-6)
        assertNull(LegacyMigration.decodeFlutterDouble(null))
        assertNull(LegacyMigration.decodeFlutterDouble("not-a-number"))
    }
}
