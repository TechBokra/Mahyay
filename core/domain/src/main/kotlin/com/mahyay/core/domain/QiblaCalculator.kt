package com.mahyay.core.domain

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Qibla
import com.mahyay.core.model.GeoPoint

object QiblaCalculator {
    /** اتجاه القبلة بالدرجات من الشمال الحقيقي، باتجاه عقارب الساعة (0..360). */
    fun direction(location: GeoPoint): Double =
        Qibla(Coordinates(location.latitude, location.longitude)).direction

    /**
     * الزاوية التي يُدار بها السهم على الشاشة: القبلة ناقص اتجاه الجهاز (من الشمال الحقيقي)،
     * مطبّعة إلى (−180, 180].
     */
    fun relativeBearing(qibla: Double, deviceHeadingTrue: Double): Double {
        var d = (qibla - deviceHeadingTrue) % 360.0
        if (d <= -180.0) d += 360.0
        if (d > 180.0) d -= 360.0
        return d
    }
}
