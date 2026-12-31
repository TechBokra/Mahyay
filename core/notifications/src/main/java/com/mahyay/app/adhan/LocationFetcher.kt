package com.mahyay.app.adhan

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.mahyay.core.domain.Cities
import com.mahyay.core.domain.CountryGuess
import com.mahyay.core.model.GeoPoint as DomainPoint
import java.time.ZoneId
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
        // الشبكة أسرع وتكفي، ثم المدمج (أندرويد 12)، ثم GPS: ما لم يردّ يُجرَّب الذي بعده.
        val providers = listOf(LocationManager.NETWORK_PROVIDER, "fused", LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        tryNext(app, lm, providers, done)
    }

    @SuppressLint("MissingPermission")
    private fun tryNext(app: Context, lm: LocationManager, providers: List<String>, done: (Boolean) -> Unit) {
        val provider = providers.firstOrNull() ?: return done(false)
        val rest = providers.drop(1)
        try {
            LocationManagerCompat.getCurrentLocation(lm, provider, CancellationSignal(), executor) { loc: Location? ->
                val best = loc ?: runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
                if (best == null) {
                    tryNext(app, lm, rest, done)
                } else {
                    save(app, best.latitude, best.longitude)
                    done(true)
                }
            }
        } catch (_: SecurityException) {
            // قبل أندرويد 12 لا يُقرأ GPS بالإذن التقريبي.
            tryNext(app, lm, rest, done)
        }
    }

    private fun save(app: Context, lat: Double, lng: Double) {
        val store = AdhanStore(app)
        store.location = GeoPoint(lat, lng)
        store.locationCityId = null
        // الموقع لا يغادر الجهاز: لا Geocoder (قد يرسل الإحداثيات إلى خادم). الدولة من المنطقة الزمنية،
        // وكل دول جدول الطرق فيها. وإن لم تُعرف فمن أقرب مدينة في القائمة المضمّنة.
        store.countryCode = CountryGuess.fallback(ZoneId.systemDefault().id, DomainPoint(lat, lng))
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
