package com.mahyay.core.domain

import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.HijriDate
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HijriAndQiblaEdgeTest {
    @Test
    fun offsetsAtBothSidesOfShortAndLongMonths() {
        // تقويم اختبار اصطناعي يعزل الإزاحة عن تقويم المنصة.
        for (last in listOf(29, 30)) {
            val dates = listOf(
                LocalDate(2025, 12, 30), LocalDate(2025, 12, 31),
                LocalDate(2026, 1, 1), LocalDate(2026, 1, 2),
            )
            val expected = listOf(
                HijriDate(1447, 12, last - 1), HijriDate(1447, 12, last),
                HijriDate(1448, 1, 1), HijriDate(1448, 1, 2),
            )
            val mapping = dates.zip(expected).toMap()
            val calendar = HijriCalendar { mapping.getValue(it) }
            for (index in 1..2) {
                for (offset in -1..1) {
                    assertEquals("last=$last date=${dates[index]} offset=$offset",
                        expected[index + offset], Hijri.forDate(calendar, dates[index], offset))
                }
            }
        }
    }

    private fun direction(latitude: Double, longitude: Double): Double {
        val value = QiblaCalculator.direction(GeoPoint(latitude, longitude))
        assertTrue("($latitude, $longitude) = $value", value >= 0.0 && value < 360.0)
        return value
    }

    @Test
    fun meccaAndKaaba() {
        // عند نقطة الهدف نفسها لا يوجد اتجاه وحيد، فنفحص المجال فقط.
        val latitude = 21.4225241
        val longitude = 39.8261818
        direction(latitude, longitude)
        assertEquals(180.0, direction(latitude + 0.001, longitude), 0.001)
        assertEquals(0.0, direction(latitude - 0.001, longitude), 0.001)
    }

    @Test
    fun polesAndTheirApproachAlongKaabaMeridian() {
        for (pole in listOf(-90.0, 90.0)) direction(pole, 0.0)
        assertEquals(180.0, direction(89.999, 39.8261818), 0.001)
        assertEquals(0.0, direction(-89.999, 39.8261818), 0.001)
    }

    @Test
    fun dateLineIsContinuous() {
        val west = direction(0.0, -180.0)
        val east = direction(0.0, 180.0)
        assertTrue("bearing=$east", east in 270.0..360.0)
        assertEquals(west, east, 1e-9)
        assertEquals(direction(0.0, -179.999), direction(0.0, 179.999), 0.01)
    }
}
