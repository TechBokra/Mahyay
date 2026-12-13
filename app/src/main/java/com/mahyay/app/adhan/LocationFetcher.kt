package com.mahyay.app.adhan

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.mahyay.core.domain.Cities
import java.util.Locale
import java.util.concurrent.Executors

/**
 * الموقع مرة واحدة بالإذن التقريبي فقط (الدقة بالكيلومتر تكفي للمواقيت)، بخدمة المنصة
 * LocationManager لا خدمات Google، فيعمل على هواوي أيضاً.
 */
object LocationFetcher {
    private val executor = Executors.newSingleThreadExecutor()

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** يحفظ الموقع والدولة ويعيد الجدولة. [done] يُستدعى على خيط الخلفية بنتيجة النجاح. */
    @SuppressLint("MissingPermission") // الإذن يُفحص في hasPermission قبل أي طلب.
    fun fetchAndSave(context: Context, done: (Boolean) -> Unit) {
        val app = context.applicationContext
        if (!hasPermission(app)) return done(false)
        val lm = app.getSystemService(LocationManager::class.java) ?: return done(false)
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (provider == null) return done(false)
        try {
            LocationManagerCompat.getCurrentLocation(lm, provider, CancellationSignal(), executor) { loc: Location? ->
                val best = loc ?: runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
                if (best == null) {
                    done(false)
                } else {
                    save(app, best.latitude, best.longitude)
                    done(true)
                }
            }
        } catch (_: SecurityException) {
            done(false)
        }
    }

    private fun save(app: Context, lat: Double, lng: Double) {
        val store = AdhanStore(app)
        store.location = GeoPoint(lat, lng)
        store.locationCityId = null
        // الدولة من Geocoder إن توفر (يحتاج إنترنت غالباً)، وإلا تُستنتج من المنطقة الزمنية.
        val country = runCatching {
            @Suppress("DEPRECATION")
            Geocoder(app, Locale.ROOT).getFromLocation(lat, lng, 1)?.firstOrNull()?.countryCode
        }.getOrNull()
        store.countryCode = country
        AdhanScheduler.scheduleAll(app, "location-gps")
    }

    fun saveCity(context: Context, city: Cities.City) {
        val store = AdhanStore(context)
        store.location = GeoPoint(city.point.latitude, city.point.longitude)
        store.locationCityId = city.id
        store.countryCode = city.countryCode
        AdhanScheduler.scheduleAll(context, "location-city")
    }
}
