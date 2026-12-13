package com.mahyay.core.domain

import com.mahyay.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class QiblaBearingTest {
    // Project the Kaaba's unit vector onto local east and north at the observer.
    private fun initialBearing(point: GeoPoint): Double {
        val lat = Math.toRadians(point.latitude)
        val kaaba = Math.toRadians(21.4225)
        val delta = Math.toRadians(39.8262 - point.longitude)
        val east = cos(kaaba) * sin(delta)
        val north = cos(lat) * sin(kaaba) - sin(lat) * cos(kaaba) * cos(delta)
        return Math.toDegrees(atan2(east, north))
    }

    @Test
    fun directionsMatchGreatCircleWithinHalfADegree() {
        for (id in listOf(
            "eg-cairo", "sa-riyadh", "ae-dubai", "jo-amman", "iq-baghdad",
            "ye-aden", "sd-khartoum", "ma-rabat", "dz-algiers", "om-muscat",
        )) {
            val point = requireNotNull(Cities.byId(id)).point
            val actual = QiblaCalculator.direction(point)
            val expected = initialBearing(point)
            assertTrue("$id: $actual", actual >= 0.0 && actual < 360.0)
            assertEquals("$id: expected $expected, got $actual", 0.0, Math.IEEEremainder(actual - expected, 360.0), 0.5)
        }
    }

    @Test
    fun relativeBearingWrapsToPositive180AtBothTies() {
        fun check(qibla: Double, heading: Double, expected: Double) {
            assertEquals("$qibla - $heading", expected, QiblaCalculator.relativeBearing(qibla, heading), 1e-9)
        }
        check(179.999, 0.0, 179.999)
        check(180.0, 0.0, 180.0)
        check(180.001, 0.0, -179.999)
        check(0.0, 179.999, -179.999)
        check(0.0, 180.0, 180.0)
        check(0.0, 180.001, 179.999)
    }
}
